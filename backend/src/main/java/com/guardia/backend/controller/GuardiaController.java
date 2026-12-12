package com.guardia.backend.controller;

import com.guardia.backend.entity.Cobertura;
import com.guardia.backend.entity.Guardia;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.service.CoberturaService;
import com.guardia.backend.service.GuardiaService;
import com.guardia.backend.service.ProfesorService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Controller
public class GuardiaController {

    private final GuardiaService guardiaService;
    private final CoberturaService coberturaService;
    private final ProfesorService profesorService;

    public GuardiaController(
            GuardiaService guardiaService,
            CoberturaService coberturaService,
            ProfesorService profesorService) {

        this.guardiaService = guardiaService;
        this.coberturaService = coberturaService;
        this.profesorService = profesorService;
    }

    @GetMapping("/admin/guardias")
    public String listar(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha,
            Model model) {

        if (fecha == null) {
            fecha = LocalDate.now();
        }

        model.addAttribute("fecha", fecha);

        model.addAttribute(
                "coberturas",
                coberturaService.listarPendientesPorFecha(fecha));

        model.addAttribute(
                "guardias",
                guardiaService.listarPorFecha(fecha));

        return "admin/guardias";
    }

    @GetMapping("/admin/guardias/asignar/{coberturaId}")
    public String formularioAsignar(
            @PathVariable Long coberturaId,
            Model model) {

        Cobertura cobertura =
                coberturaService.buscarPorId(coberturaId);

        if (cobertura == null
                || !cobertura.getEstado().equals("PENDIENTE")) {

            return "redirect:/admin/guardias";
        }

        model.addAttribute("cobertura", cobertura);

        model.addAttribute(
                "candidatos",
                guardiaService.buscarCandidatos(coberturaId));

        return "admin/guardia-form";
    }

    @PostMapping("/admin/guardias/asignar")
    public String asignar(
            @RequestParam Long coberturaId,
            @RequestParam Long profesorId,
            RedirectAttributes redirect) {

        try {

            Guardia guardia =
                    guardiaService.asignar(coberturaId, profesorId);

            redirect.addFlashAttribute(
                    "mensaje", "Guardia asignada correctamente");

            redirect.addAttribute(
                    "fecha",
                    guardia.getCobertura().getAusencia().getFecha());

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());

            return "redirect:/admin/guardias/asignar/" + coberturaId;
        }

        return "redirect:/admin/guardias";
    }

    @GetMapping("/admin/guardias/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {

        Guardia guardia = guardiaService.buscarPorId(id);

        if (guardia == null
                || !guardia.getEstado().equals("ASIGNADA")) {

            return "redirect:/admin/guardias";
        }

        List<Profesor> candidatos = new ArrayList<>();

        List<Profesor> profesores =
                profesorService.listarActivos();

        for (Profesor profesor : profesores) {

            if (guardiaService.puedeRealizarGuardia(
                    profesor, guardia.getCobertura(), id)) {

                candidatos.add(profesor);
            }
        }

        model.addAttribute("guardia", guardia);
        model.addAttribute("cobertura", guardia.getCobertura());
        model.addAttribute("candidatos", candidatos);

        return "admin/guardia-form";
    }

    @PostMapping("/admin/guardias/modificar")
    public String modificar(
            @RequestParam Long guardiaId,
            @RequestParam Long profesorId,
            RedirectAttributes redirect) {

        try {

            guardiaService.modificar(guardiaId, profesorId);

            Guardia guardia =
                    guardiaService.buscarPorId(guardiaId);

            redirect.addFlashAttribute(
                    "mensaje", "Guardia modificada correctamente");

            redirect.addAttribute(
                    "fecha",
                    guardia.getCobertura().getAusencia().getFecha());

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());

            return "redirect:/admin/guardias/editar/" + guardiaId;
        }

        return "redirect:/admin/guardias";
    }

    @PostMapping("/admin/guardias/cancelar/{id}")
    public String cancelar(
            @PathVariable Long id,
            RedirectAttributes redirect) {

        Guardia guardia = guardiaService.buscarPorId(id);

        if (guardia != null) {

            redirect.addAttribute(
                    "fecha",
                    guardia.getCobertura().getAusencia().getFecha());
        }

        try {

            guardiaService.cancelar(id);

            redirect.addFlashAttribute(
                    "mensaje", "Guardia cancelada correctamente");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/admin/guardias";
    }

    @GetMapping("/profesor/mis-guardias")
    public String misGuardias(Principal principal, Model model) {

        Profesor profesor =
                profesorService.buscarPorEmail(principal.getName());

        if (profesor == null) {
            return "redirect:/profesor/inicio";
        }

        model.addAttribute(
                "guardias",
                guardiaService.listarPorProfesor(profesor.getId()));

        return "profesor/mis-guardias";
    }
}