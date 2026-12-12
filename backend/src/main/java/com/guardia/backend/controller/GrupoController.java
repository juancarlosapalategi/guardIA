package com.guardia.backend.controller;

import com.guardia.backend.entity.Grupo;
import com.guardia.backend.service.GrupoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/grupos")
public class GrupoController {

    private final GrupoService grupoService;

    public GrupoController(GrupoService grupoService) {
        this.grupoService = grupoService;
    }

    @GetMapping
    public String listar(Model model) {

        model.addAttribute("grupos", grupoService.listar());

        return "admin/grupos";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {

        model.addAttribute("grupo", new Grupo());

        return "admin/grupo-form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {

        Grupo grupo = grupoService.buscarPorId(id);

        if (grupo == null) {
            return "redirect:/admin/grupos";
        }

        model.addAttribute("grupo", grupo);

        return "admin/grupo-form";
    }

    @PostMapping("/guardar")
    public String guardar(
            @RequestParam(required = false) Long id,
            @RequestParam String nombre,
            @RequestParam String etapa,
            RedirectAttributes redirect) {

        try {

            if (id == null) {
                grupoService.crear(nombre, etapa);
            } else {
                grupoService.modificar(id, nombre, etapa);
            }

            redirect.addFlashAttribute(
                    "mensaje", "Grupo guardado correctamente");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());

            if (id == null) {
                return "redirect:/admin/grupos/nuevo";
            }

            return "redirect:/admin/grupos/editar/" + id;
        }

        return "redirect:/admin/grupos";
    }

    @PostMapping("/activar/{id}")
    public String activar(@PathVariable Long id) {

        grupoService.activar(id);

        return "redirect:/admin/grupos";
    }

    @PostMapping("/desactivar/{id}")
    public String desactivar(@PathVariable Long id) {

        grupoService.desactivar(id);

        return "redirect:/admin/grupos";
    }
}