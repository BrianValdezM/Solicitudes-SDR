package com.safedata.sdr.solicitudes.controller.solicitudes;

import com.safedata.sdr.solicitudes.model.Usuario;
import com.safedata.sdr.solicitudes.repository.UsuarioRepository;
import com.safedata.sdr.solicitudes.service.solicitudes.ArchivoConsultaService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ArchivosConsultaController {

    private final UsuarioRepository usuarioRepository;
    private final ArchivoConsultaService service;

    public ArchivosConsultaController(UsuarioRepository usuarioRepository,
                                      ArchivoConsultaService service) {
        this.usuarioRepository = usuarioRepository;
        this.service = service;
    }

    @GetMapping("/solicitudes/archivos")
    public String consultar(@RequestParam(defaultValue = "") String clave,
                            @RequestParam(defaultValue = "") String q,
                            @RequestParam(defaultValue = "") String centro,
                            @RequestParam(defaultValue = "") String area,
                            @RequestParam(defaultValue = "") String tipo,
                            @RequestParam(defaultValue = "") String empresa,
                            @RequestParam(defaultValue = "") String despues,
                            @RequestParam(defaultValue = "") String antes,
                            HttpSession session, Model model) {

        Integer usuarioId = (Integer) session.getAttribute("usuarioId");
        if (usuarioId == null) return "redirect:/login";

        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null || !usuario.isActivo()) {
            session.invalidate();
            return "redirect:/login";
        }

        clave = clave.trim();
        if (clave.length() > 50) clave = clave.substring(0, 50);
        q = q.trim();
        if (q.length() > 160) q = q.substring(0, 160);

        model.addAttribute("clave", clave);
        model.addAttribute("q", q);
        model.addAttribute("centro", centro);
        model.addAttribute("area", area);
        model.addAttribute("tipo", tipo);
        model.addAttribute("empresa", empresa);

        boolean hayFiltros = !clave.isBlank() || !q.isBlank()
                || !centro.isBlank() || !area.isBlank()
                || !tipo.isBlank() || !empresa.isBlank();
        model.addAttribute("hayFiltros", hayFiltros);

        String idCliente = usuario.getIdCliente();
        if (idCliente == null || idCliente.isBlank()) {
            model.addAttribute("mensajeError",
                    "Tu usuario no tiene un cliente asignado. Contacta al administrador.");
        } else {
            String idc = idCliente.trim();
            model.addAttribute("opciones", service.opciones(idc));
            model.addAttribute("resultado",
                    service.buscar(idc, clave, q, centro, area, tipo, empresa, despues, antes));
        }
        return "solicitudes/archivos";
    }
}