package com.guardia.backend.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class InicioController {

    @GetMapping("/")
    public String inicio(HttpServletRequest request) {

        if (request.isUserInRole("ADMIN")) {
            return "redirect:/admin/inicio";
        }

        if (request.isUserInRole("PROFESOR")) {
            return "redirect:/profesor/inicio";
        }

        return "redirect:/login";
    }

    @GetMapping("/admin/inicio")
    public String inicioAdmin() {
        return "admin/inicio";
    }

    @GetMapping("/profesor/inicio")
    public String inicioProfesor() {
        return "profesor/inicio";
    }
}