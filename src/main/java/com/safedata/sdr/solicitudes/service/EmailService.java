package com.safedata.sdr.solicitudes.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.File;
import java.io.UnsupportedEncodingException;
import java.util.List;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String TEMPLATE_NOTIFICACION = "email/notificacion";

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${app.mail.from}")      private String remitente;
    @Value("${app.mail.from-name}") private String nombreRemitente;
    @Value("${app.2fa.issuer}")     private String nombrePortal;

    public EmailService(JavaMailSender mailSender, TemplateEngine templateEngine) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
    }

    /** DTO para las filas del bloque de datos de la plantilla. */
    public static class Detalle {
        private final String etiqueta;
        private final String valor;

        public Detalle(String etiqueta, String valor) {
            this.etiqueta = etiqueta;
            this.valor = valor;
        }
        public String getEtiqueta() { return etiqueta; }
        public String getValor() { return valor; }
    }

    // =====================================================================
    // Envío genérico
    // =====================================================================

    public boolean enviarHtml(String destinatario, String asunto, String htmlBody) {
        return enviarHtml(destinatario, null, null, asunto, htmlBody, null);
    }

    public boolean enviarHtml(String destinatario, String conCopia, String copiaOculta,
                              String asunto, String htmlBody, List<File> adjuntos) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(new InternetAddress(remitente, nombreRemitente));
            helper.setTo(parseDirecciones(destinatario));
            if (conCopia != null && !conCopia.isBlank()) {
                helper.setCc(parseDirecciones(conCopia));
            }
            if (copiaOculta != null && !copiaOculta.isBlank()) {
                helper.setBcc(parseDirecciones(copiaOculta));
            }

            helper.setSubject(asunto);
            helper.setText(htmlBody, true); // true = HTML

            // Solo se adjunta el logo blanco (el que usa la plantilla nueva).
            // Si en algún momento pones el logo por URL pública en el HTML,
            // comenta esta línea para que desaparezca el "adjunto inline".
            adjuntarLogoInline(helper, "logoBlanco", "static/img/LogoSDR_2025.png");

            if (adjuntos != null) {
                for (File f : adjuntos) {
                    helper.addAttachment(f.getName(), new FileSystemResource(f));
                }
            }

            mailSender.send(message);
            log.info("Correo enviado a {} (asunto: {})", destinatario, asunto);
            return true;
        } catch (MessagingException | UnsupportedEncodingException e) {
            log.error("Error enviando correo a {}: {}", destinatario, e.getMessage(), e);
            return false;
        }
    }

    private void adjuntarLogoInline(MimeMessageHelper helper, String cid, String rutaClasspath) throws MessagingException {
        ClassPathResource res = new ClassPathResource(rutaClasspath);
        if (res.exists()) {
            helper.addInline(cid, res);
        } else {
            log.warn("No se encontró el logo para correo en classpath: {}", rutaClasspath);
        }
    }

    /** Quita "SDR Safe Data - " del encabezado/asunto y deja solo "Portal de Solicitudes". */
    private String limpiarEncabezado(String texto) {
        if (texto == null || texto.isBlank()) return "Portal de Solicitudes";
        return texto.replace("SDR Safe Data - ", "")
                    .replace("SDR Safe Data -", "")
                    .trim();
    }

    // =====================================================================
    // Renderizado de la plantilla general notificacion.html
    // =====================================================================

    private String renderizarNotificacion(String encabezado,
                                          String introduccion,
                                          List<Detalle> detalles,
                                          String mensaje,
                                          String urlAccion,
                                          String textoBoton,
                                          String notaAutomatica) {
        Context ctx = new Context();

        String titulo = (encabezado == null || encabezado.isBlank())
                ? limpiarEncabezado(nombrePortal)
                : limpiarEncabezado(encabezado);

        ctx.setVariable("encabezado", titulo);
        ctx.setVariable("introduccion", introduccion);
        ctx.setVariable("detalles", detalles);
        ctx.setVariable("mensaje", mensaje);
        ctx.setVariable("urlAccion", urlAccion);
        ctx.setVariable("textoBoton", textoBoton);
        ctx.setVariable("notaAutomatica", notaAutomatica);
        return templateEngine.process(TEMPLATE_NOTIFICACION, ctx);
    }

    // =====================================================================
    // Correos específicos
    // =====================================================================

    /** Contraseña temporal (alta de usuario). */
    public void enviarContrasenaTemporal(String destino, String nombreCompleto, String passwordTemporal) {
        String html = renderizarNotificacion(
                nombrePortal,
                "Hola " + nombreCompleto + ", se creó una cuenta para ti. Estos son tus accesos temporales:",
                List.of(
                        new Detalle("Usuario", destino),
                        new Detalle("Contraseña temporal", passwordTemporal)
                ),
                "Por seguridad, al iniciar sesión el sistema te pedirá cambiar la contraseña.",
                null,
                null,
                "Si no esperabas este correo, ignóralo."
        );

        enviarHtml(destino, null, null,
                limpiarEncabezado(nombrePortal) + " - Tu acceso temporal", html, null);
    }

    /** Contraseña restablecida por un administrador. */
    public void enviarContrasenaRestablecida(String destino, String nombreCompleto, String passwordTemporal) {
        String html = renderizarNotificacion(
                nombrePortal,
                "Hola " + nombreCompleto + ", un administrador restableció la contraseña de tu cuenta. Estos son tus nuevos accesos temporales:",
                List.of(
                        new Detalle("Usuario", destino),
                        new Detalle("Contraseña temporal", passwordTemporal)
                ),
                "Por seguridad, al iniciar sesión el sistema te pedirá cambiar la contraseña.",
                null,
                null,
                "Si no esperabas este correo, contacta al administrador del portal."
        );

        enviarHtml(destino, null, null,
                limpiarEncabezado(nombrePortal) + " - Contraseña restablecida", html, null);
    }

    /** Recuperación de contraseña olvidada. */
    public void enviarRecuperacionContrasena(String destino, String nombreCompleto, String enlace) {
        String html = renderizarNotificacion(
                nombrePortal,
                "Hola " + nombreCompleto + ", recibimos una solicitud para restablecer tu contraseña.",
                null,
                "El enlace expira en 30 minutos. Si no solicitaste esto, ignora este correo.\n\nSi el botón no funciona, copia este enlace en tu navegador:\n" + enlace,
                enlace,
                "Restablecer contraseña",
                null
        );

        enviarHtml(destino, null, null,
                limpiarEncabezado(nombrePortal) + " - Restablecer contraseña", html, null);
    }

    /** Notificación general (tipo incidencia, aviso, etc.). */
    public boolean enviarNotificacion(String destino, String asunto, String encabezado,
                                      String introduccion, List<Detalle> detalles,
                                      String mensaje, String urlAccion, String textoBoton) {
        String html = renderizarNotificacion(
                encabezado, introduccion, detalles, mensaje, urlAccion, textoBoton, null
        );
        return enviarHtml(destino, null, null, asunto, html, null);
    }

    /** Convierte "a@x.com;b@y.com" en array de InternetAddress. */
    private InternetAddress[] parseDirecciones(String raw) throws MessagingException {
        String[] partes = raw.split(";");
        InternetAddress[] dirs = new InternetAddress[partes.length];
        for (int i = 0; i < partes.length; i++) {
            dirs[i] = new InternetAddress(partes[i].trim());
        }
        return dirs;
    }
}