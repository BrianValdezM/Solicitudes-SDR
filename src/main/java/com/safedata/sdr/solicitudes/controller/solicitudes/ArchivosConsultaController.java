package com.safedata.sdr.solicitudes.controller.solicitudes;

import com.safedata.sdr.solicitudes.model.CestaClave;
import com.safedata.sdr.solicitudes.model.Usuario;
import com.safedata.sdr.solicitudes.repository.UsuarioRepository;
import com.safedata.sdr.solicitudes.service.CestaClaveService;
import com.safedata.sdr.solicitudes.service.solicitudes.ArchivoConsultaService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Set;

@Controller
public class ArchivosConsultaController {

    private final UsuarioRepository usuarioRepository;
    private final ArchivoConsultaService service;
    private final CestaClaveService cestaService;

    public ArchivosConsultaController(UsuarioRepository usuarioRepository,
                                      ArchivoConsultaService service,
                                      CestaClaveService cestaService) {
        this.usuarioRepository = usuarioRepository;
        this.service = service;
        this.cestaService = cestaService;
    }

    private Usuario usuarioActivo(HttpSession session) {
        Integer usuarioId = (Integer) session.getAttribute("usuarioId");
        if (usuarioId == null) return null;
        Usuario u = usuarioRepository.findById(usuarioId).orElse(null);
        if (u == null || !u.isActivo()) {
            session.invalidate();
            return null;
        }
        return u;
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

        Usuario usuario = usuarioActivo(session);
        if (usuario == null) return "redirect:/login";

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
        model.addAttribute("despues", despues);
        model.addAttribute("antes", antes);

        boolean hayFiltros = !clave.isBlank() || !q.isBlank()
                || !centro.isBlank() || !area.isBlank()
                || !tipo.isBlank() || !empresa.isBlank();
        model.addAttribute("hayFiltros", hayFiltros);

        String idCliente = usuario.getIdCliente();
        if (idCliente == null || idCliente.isBlank()) {
            model.addAttribute("mensajeError",
                    "Tu usuario no tiene un cliente asignado. Contacta al administrador.");
            model.addAttribute("enCesta", Set.of());
            model.addAttribute("cestaCount", 0);
        } else {
            String idc = idCliente.trim();
            model.addAttribute("opciones", service.opciones(idc));
            model.addAttribute("resultado",
                    service.buscar(idc, clave, q, centro, area, tipo, empresa, despues, antes));

            Set<String> enCesta = cestaService.clavesEnCesta(usuario.getId(), idc);
            model.addAttribute("enCesta", enCesta);
            model.addAttribute("cestaCount", enCesta.size());
        }
        return "solicitudes/archivos";
    }

    @PostMapping("/solicitudes/archivos/cesta/agregar")
    public String agregarCesta(@RequestParam String claveArchivo,
                               @RequestParam(defaultValue = "") String clave,
                               @RequestParam(defaultValue = "") String q,
                               @RequestParam(defaultValue = "") String centro,
                               @RequestParam(defaultValue = "") String area,
                               @RequestParam(defaultValue = "") String tipo,
                               @RequestParam(defaultValue = "") String empresa,
                               @RequestParam(defaultValue = "") String despues,
                               @RequestParam(defaultValue = "") String antes,
                               HttpSession session, RedirectAttributes ra) {

        Usuario usuario = usuarioActivo(session);
        if (usuario == null) return "redirect:/login";

        String idCliente = usuario.getIdCliente();
        if (idCliente != null && !idCliente.isBlank()) {
            cestaService.agregar(usuario.getId(), idCliente.trim(), claveArchivo);
            ra.addFlashAttribute("mensajeExito", "Clave agregada a la cesta (vigencia 2 días).");
        }
        agregarParametrosRetorno(ra, clave, q, centro, area, tipo, empresa, despues, antes);
        return "redirect:/solicitudes/archivos";
    }

    @PostMapping("/solicitudes/archivos/cesta/quitar")
    public String quitarCesta(@RequestParam String claveArchivo,
                              @RequestParam(defaultValue = "") String clave,
                              @RequestParam(defaultValue = "") String q,
                              @RequestParam(defaultValue = "") String centro,
                              @RequestParam(defaultValue = "") String area,
                              @RequestParam(defaultValue = "") String tipo,
                              @RequestParam(defaultValue = "") String empresa,
                              @RequestParam(defaultValue = "") String despues,
                              @RequestParam(defaultValue = "") String antes,
                              HttpSession session, RedirectAttributes ra) {

        Usuario usuario = usuarioActivo(session);
        if (usuario == null) return "redirect:/login";

        String idCliente = usuario.getIdCliente();
        if (idCliente != null && !idCliente.isBlank()) {
            cestaService.quitar(usuario.getId(), idCliente.trim(), claveArchivo);
            ra.addFlashAttribute("mensajeExito", "Clave quitada de la cesta.");
        }
        agregarParametrosRetorno(ra, clave, q, centro, area, tipo, empresa, despues, antes);
        return "redirect:/solicitudes/archivos";
    }

    @GetMapping("/solicitudes/archivos/cesta")
    public String verCesta(HttpSession session, Model model) {
        Usuario usuario = usuarioActivo(session);
        if (usuario == null) return "redirect:/login";

        String idCliente = usuario.getIdCliente();
        if (idCliente == null || idCliente.isBlank()) {
            model.addAttribute("mensajeError", "Tu usuario no tiene un cliente asignado.");
            model.addAttribute("items", List.of());
        } else {
            model.addAttribute("items",
                    cestaService.listarVigentes(usuario.getId(), idCliente.trim()));
        }
        return "solicitudes/cesta";
    }

    @PostMapping("/solicitudes/archivos/cesta/quitar-todo")
    public String quitarCestaTodo(HttpSession session, RedirectAttributes ra) {
        Usuario usuario = usuarioActivo(session);
        if (usuario == null) return "redirect:/login";

        String idCliente = usuario.getIdCliente();
        if (idCliente != null && !idCliente.isBlank()) {
            List<CestaClave> items =
                    cestaService.listarVigentes(usuario.getId(), idCliente.trim());
            for (CestaClave c : items) {
                cestaService.quitar(usuario.getId(), idCliente.trim(), c.getClaveArchivo());
            }
            ra.addFlashAttribute("mensajeExito", "Cesta vaciada.");
        }
        return "redirect:/solicitudes/archivos/cesta";
    }

    private void agregarParametrosRetorno(RedirectAttributes ra, String clave, String q,
                                          String centro, String area, String tipo,
                                          String empresa, String despues, String antes) {
        if (clave != null && !clave.isBlank()) ra.addAttribute("clave", clave);
        if (q != null && !q.isBlank()) ra.addAttribute("q", q);
        if (centro != null && !centro.isBlank()) ra.addAttribute("centro", centro);
        if (area != null && !area.isBlank()) ra.addAttribute("area", area);
        if (tipo != null && !tipo.isBlank()) ra.addAttribute("tipo", tipo);
        if (empresa != null && !empresa.isBlank()) ra.addAttribute("empresa", empresa);
        if (despues != null && !despues.isBlank()) ra.addAttribute("despues", despues);
        if (antes != null && !antes.isBlank()) ra.addAttribute("antes", antes);
    }
}