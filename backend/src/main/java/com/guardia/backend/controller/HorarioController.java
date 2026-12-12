package com.guardia.backend.controller;

import com.guardia.backend.entity.Grupo;
import com.guardia.backend.entity.Horario;
import com.guardia.backend.entity.Profesor;
import com.guardia.backend.service.GrupoService;
import com.guardia.backend.service.HorarioService;
import com.guardia.backend.service.ProfesorService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalTime;

@Controller
public class HorarioController {

    private final HorarioService horarioService;
    private final ProfesorService profesorService;
    private final GrupoService grupoService;

    public HorarioController(
            HorarioService horarioService,
            ProfesorService profesorService,
            GrupoService grupoService) {

        this.horarioService = horarioService;
        this.profesorService = profesorService;
        this.grupoService = grupoService;
    }

    @GetMapping("/admin/horarios")
    public String listar(
            @RequestParam(required = false) Long profesorId,
            Model model) {

        if (profesorId == null) {
            model.addAttribute(
                    "horarios", horarioService.listar());
        } else {
            model.addAttribute(
                    "horarios",
                    horarioService.listarPorProfesor(profesorId));
        }

        model.addAttribute("profesores", profesorService.listar());
        model.addAttribute("profesorId", profesorId);

        return "admin/horarios";
    }

    @GetMapping("/admin/horarios/nuevo")
    public String nuevo(Model model) {

        model.addAttribute("horario", new Horario());
        model.addAttribute("profesores", profesorService.listarActivos());
        model.addAttribute("grupos", grupoService.listarActivos());

        return "admin/horario-form";
    }

    @GetMapping("/admin/horarios/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {

        Horario horario = horarioService.buscarPorId(id);

        if (horario == null) {
            return "redirect:/admin/horarios";
        }

        model.addAttribute("horario", horario);
        model.addAttribute("profesores", profesorService.listar());
        model.addAttribute("grupos", grupoService.listar());

        return "admin/horario-form";
    }

    @PostMapping("/admin/horarios/guardar")
    public String guardar(
            @RequestParam(required = false) Long id,
            @RequestParam Long profesorId,
            @RequestParam Long grupoId,
            @RequestParam int diaSemana,
            @RequestParam
            @DateTimeFormat(pattern = "HH:mm") LocalTime horaInicio,
            @RequestParam
            @DateTimeFormat(pattern = "HH:mm") LocalTime horaFin,
            @RequestParam String materia,
            RedirectAttributes redirect) {

        try {

            Profesor profesor = profesorService.buscarPorId(profesorId);
            Grupo grupo = grupoService.buscarPorId(grupoId);

            if (profesor == null || grupo == null) {
                throw new IllegalArgumentException(
                        "Profesor o grupo no encontrado");
            }

            Horario horario;

            if (id == null) {
                horario = new Horario();
            } else {
                horario = horarioService.buscarPorId(id);

                if (horario == null) {
                    throw new IllegalArgumentException(
                            "Horario no encontrado");
                }
            }

            horario.setProfesor(profesor);
            horario.setGrupo(grupo);
            horario.setDiaSemana(diaSemana);
            horario.setHoraInicio(horaInicio);
            horario.setHoraFin(horaFin);
            horario.setMateria(materia);

            horarioService.guardar(horario);

            redirect.addFlashAttribute(
                    "mensaje", "Horario guardado correctamente");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());

            if (id == null) {
                return "redirect:/admin/horarios/nuevo";
            }

            return "redirect:/admin/horarios/editar/" + id;
        }

        return "redirect:/admin/horarios";
    }

    @PostMapping("/admin/horarios/eliminar/{id}")
    public String eliminar(@PathVariable Long id) {

        horarioService.eliminar(id);

        return "redirect:/admin/horarios";
    }

    @GetMapping("/profesor/mi-horario")
    public String miHorario(Principal principal, Model model) {

        Profesor profesor =
                profesorService.buscarPorEmail(principal.getName());

        if (profesor == null) {
            return "redirect:/profesor/inicio";
        }

        model.addAttribute(
                "horarios",
                horarioService.listarPorProfesor(profesor.getId()));

        return "profesor/mi-horario";
    }
}