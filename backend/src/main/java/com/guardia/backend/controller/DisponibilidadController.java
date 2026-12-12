package com.guardia.backend.controller;

import com.guardia.backend.entity.Disponibilidad;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.service.DisponibilidadService;
import com.guardia.backend.service.ProfesorService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalTime;

@Controller
@RequestMapping("/admin/disponibilidades")
public class DisponibilidadController {

    private final DisponibilidadService disponibilidadService;
    private final ProfesorService profesorService;

    public DisponibilidadController(
            DisponibilidadService disponibilidadService,
            ProfesorService profesorService) {

        this.disponibilidadService = disponibilidadService;
        this.profesorService = profesorService;
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false) Long profesorId,
            Model model) {

        if (profesorId == null) {

            model.addAttribute(
                    "disponibilidades",
                    disponibilidadService.listar());

        } else {

            model.addAttribute(
                    "disponibilidades",
                    disponibilidadService.listarPorProfesor(profesorId));
        }

        model.addAttribute("profesores", profesorService.listar());
        model.addAttribute("profesorId", profesorId);

        return "admin/disponibilidades";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {

        model.addAttribute(
                "disponibilidad", new Disponibilidad());

        model.addAttribute(
                "profesores", profesorService.listarActivos());

        return "admin/disponibilidad-form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {

        Disponibilidad disponibilidad =
                disponibilidadService.buscarPorId(id);

        if (disponibilidad == null) {
            return "redirect:/admin/disponibilidades";
        }

        model.addAttribute("disponibilidad", disponibilidad);
        model.addAttribute("profesores", profesorService.listar());

        return "admin/disponibilidad-form";
    }

    @PostMapping("/guardar")
    public String guardar(
            @RequestParam(required = false) Long id,
            @RequestParam Long profesorId,
            @RequestParam int diaSemana,
            @RequestParam
            @DateTimeFormat(pattern = "HH:mm") LocalTime horaInicio,
            @RequestParam
            @DateTimeFormat(pattern = "HH:mm") LocalTime horaFin,
            @RequestParam String tipo,
            RedirectAttributes redirect) {

        try {

            Profesor profesor =
                    profesorService.buscarPorId(profesorId);

            if (profesor == null) {
                throw new IllegalArgumentException(
                        "Profesor no encontrado");
            }

            Disponibilidad disponibilidad;

            if (id == null) {

                disponibilidad = new Disponibilidad();

            } else {

                disponibilidad =
                        disponibilidadService.buscarPorId(id);

                if (disponibilidad == null) {
                    throw new IllegalArgumentException(
                            "Disponibilidad no encontrada");
                }
            }

            disponibilidad.setProfesor(profesor);
            disponibilidad.setDiaSemana(diaSemana);
            disponibilidad.setHoraInicio(horaInicio);
            disponibilidad.setHoraFin(horaFin);
            disponibilidad.setTipo(tipo);

            disponibilidadService.guardar(disponibilidad);

            redirect.addFlashAttribute(
                    "mensaje", "Disponibilidad guardada correctamente");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());

            if (id == null) {
                return "redirect:/admin/disponibilidades/nuevo";
            }

            return "redirect:/admin/disponibilidades/editar/" + id;
        }

        return "redirect:/admin/disponibilidades";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id) {

        disponibilidadService.eliminar(id);

        return "redirect:/admin/disponibilidades";
    }
}