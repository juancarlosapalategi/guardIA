package com.guardia.backend.controller;

import com.guardia.backend.entity.Ausencia;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.service.AusenciaService;
import com.guardia.backend.service.ProfesorService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalTime;

@Controller
public class AusenciaController {

    private final AusenciaService ausenciaService;
    private final ProfesorService profesorService;

    public AusenciaController(
            AusenciaService ausenciaService,
            ProfesorService profesorService) {

        this.ausenciaService = ausenciaService;
        this.profesorService = profesorService;
    }

    @GetMapping("/admin/ausencias")
    public String listar(Model model) {

        model.addAttribute("ausencias", ausenciaService.listar());

        return "admin/ausencias";
    }

    @GetMapping("/admin/ausencias/nueva")
    public String nuevaAdmin(Model model) {

        model.addAttribute("ausencia", new Ausencia());
        model.addAttribute("profesores", profesorService.listarActivos());

        return "admin/ausencia-form";
    }

    @PostMapping("/admin/ausencias/guardar")
    public String guardarAdmin(
            @RequestParam Long profesorId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam
            @DateTimeFormat(pattern = "HH:mm") LocalTime horaInicio,
            @RequestParam
            @DateTimeFormat(pattern = "HH:mm") LocalTime horaFin,
            @RequestParam(required = false) String observaciones,
            RedirectAttributes redirect) {

        try {

            Profesor profesor =
                    profesorService.buscarPorId(profesorId);

            if (profesor == null || !profesor.getUsuario().isActivo()) {
                throw new IllegalArgumentException(
                        "Profesor no disponible");
            }

            Ausencia ausencia = new Ausencia();

            ausencia.setProfesor(profesor);
            ausencia.setFecha(fecha);
            ausencia.setHoraInicio(horaInicio);
            ausencia.setHoraFin(horaFin);
            ausencia.setObservaciones(observaciones);

            ausenciaService.registrar(ausencia);

            redirect.addFlashAttribute(
                    "mensaje", "Ausencia registrada correctamente");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());

            return "redirect:/admin/ausencias/nueva";
        }

        return "redirect:/admin/ausencias";
    }

    @PostMapping("/admin/ausencias/aceptar/{id}")
    public String aceptar(
            @PathVariable Long id,
            RedirectAttributes redirect) {

        try {

            ausenciaService.aceptar(id);

            redirect.addFlashAttribute(
                    "mensaje", "Ausencia aceptada correctamente");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/admin/ausencias";
    }

    @PostMapping("/admin/ausencias/rechazar/{id}")
    public String rechazar(
            @PathVariable Long id,
            RedirectAttributes redirect) {

        try {

            ausenciaService.rechazar(id);

            redirect.addFlashAttribute(
                    "mensaje", "Ausencia rechazada");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/admin/ausencias";
    }

    @GetMapping("/profesor/mis-ausencias")
    public String misAusencias(Principal principal, Model model) {

        Profesor profesor =
                profesorService.buscarPorEmail(principal.getName());

        if (profesor == null) {
            return "redirect:/profesor/inicio";
        }

        model.addAttribute(
                "ausencias",
                ausenciaService.listarPorProfesor(profesor.getId()));

        return "profesor/mis-ausencias";
    }

    @GetMapping("/profesor/ausencias/nueva")
    public String nuevaProfesor(Model model) {

        model.addAttribute("ausencia", new Ausencia());

        return "profesor/ausencia-form";
    }

    @PostMapping("/profesor/ausencias/guardar")
    public String guardarProfesor(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam
            @DateTimeFormat(pattern = "HH:mm") LocalTime horaInicio,
            @RequestParam
            @DateTimeFormat(pattern = "HH:mm") LocalTime horaFin,
            @RequestParam(required = false) String observaciones,
            Principal principal,
            RedirectAttributes redirect) {

        Profesor profesor =
                profesorService.buscarPorEmail(principal.getName());

        if (profesor == null || !profesor.getUsuario().isActivo()) {
            return "redirect:/profesor/inicio";
        }

        try {

            Ausencia ausencia = new Ausencia();

            ausencia.setProfesor(profesor);
            ausencia.setFecha(fecha);
            ausencia.setHoraInicio(horaInicio);
            ausencia.setHoraFin(horaFin);
            ausencia.setObservaciones(observaciones);

            ausenciaService.registrar(ausencia);

            redirect.addFlashAttribute(
                    "mensaje", "Ausencia comunicada correctamente");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());

            return "redirect:/profesor/ausencias/nueva";
        }

        return "redirect:/profesor/mis-ausencias";
    }
}