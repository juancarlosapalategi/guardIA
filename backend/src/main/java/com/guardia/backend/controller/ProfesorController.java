package com.guardia.backend.controller;

import com.guardia.backend.entity.Profesor;
import com.guardia.backend.service.ProfesorService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/profesores")
public class ProfesorController {

    private final ProfesorService profesorService;

    public ProfesorController(ProfesorService profesorService) {
        this.profesorService = profesorService;
    }

    @GetMapping
    public String listar(Model model) {

        model.addAttribute("profesores", profesorService.listar());

        return "admin/profesores";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {

        model.addAttribute("profesor", new Profesor());

        return "admin/profesor-form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {

        Profesor profesor = profesorService.buscarPorId(id);

        if (profesor == null) {
            return "redirect:/admin/profesores";
        }

        model.addAttribute("profesor", profesor);

        return "admin/profesor-form";
    }

    @PostMapping("/guardar")
    public String guardar(
            @RequestParam(required = false) Long id,
            @RequestParam String nombre,
            @RequestParam String apellidos,
            @RequestParam String email,
            @RequestParam(required = false) String password,
            RedirectAttributes redirect) {

        try {

            if (id == null) {
                profesorService.crear(
                        nombre, apellidos, email, password);
            } else {
                profesorService.modificar(
                        id, nombre, apellidos, email, password);
            }

            redirect.addFlashAttribute(
                    "mensaje", "Profesor guardado correctamente");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());

            if (id == null) {
                return "redirect:/admin/profesores/nuevo";
            }

            return "redirect:/admin/profesores/editar/" + id;
        }

        return "redirect:/admin/profesores";
    }

    @PostMapping("/activar/{id}")
    public String activar(@PathVariable Long id) {

        profesorService.activar(id);

        return "redirect:/admin/profesores";
    }

    @PostMapping("/desactivar/{id}")
    public String desactivar(@PathVariable Long id) {

        profesorService.desactivar(id);

        return "redirect:/admin/profesores";
    }
}