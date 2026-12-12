package com.guardia.backend.service;

import com.guardia.backend.entity.Grupo;
import com.guardia.backend.repository.GrupoRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GrupoService {

    private final GrupoRepository grupoRepository;

    public GrupoService(GrupoRepository grupoRepository) {
        this.grupoRepository = grupoRepository;
    }

    public List<Grupo> listar() {
        return grupoRepository.findAllByOrderByNombreAsc();
    }

    public List<Grupo> listarActivos() {
        return grupoRepository.findByActivoTrue();
    }

    public Grupo buscarPorId(Long id) {
        return grupoRepository.findById(id).orElse(null);
    }

    public Grupo crear(String nombre, String etapa) {

        if (grupoRepository.existsByNombre(nombre)) {
            throw new IllegalArgumentException("El grupo ya existe");
        }

        Grupo grupo = new Grupo();

        grupo.setNombre(nombre);
        grupo.setEtapa(etapa);
        grupo.setActivo(true);

        return grupoRepository.save(grupo);
    }

    public void modificar(Long id, String nombre, String etapa) {

        Grupo grupo = buscarPorId(id);

        if (grupo == null) {
            throw new IllegalArgumentException("Grupo no encontrado");
        }

        if (!grupo.getNombre().equalsIgnoreCase(nombre)
                && grupoRepository.existsByNombre(nombre)) {

            throw new IllegalArgumentException("El grupo ya existe");
        }

        grupo.setNombre(nombre);
        grupo.setEtapa(etapa);

        grupoRepository.save(grupo);
    }

    public void activar(Long id) {

        Grupo grupo = buscarPorId(id);

        if (grupo != null) {
            grupo.setActivo(true);
            grupoRepository.save(grupo);
        }
    }

    public void desactivar(Long id) {

        Grupo grupo = buscarPorId(id);

        if (grupo != null) {
            grupo.setActivo(false);
            grupoRepository.save(grupo);
        }
    }
}