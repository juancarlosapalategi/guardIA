package com.guardia.backend.service;

import com.guardia.backend.entity.Grupo;
import com.guardia.backend.exception.NoEncontradoException;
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

    // Si no existe, NoEncontradoException (404)
    public Grupo buscarPorId(Long id) {
        return grupoRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Grupo no encontrado"));
    }

    public Grupo crear(String nombre, String etapa) {

        nombre = nombre.strip();

        if (grupoRepository.existsByNombre(nombre)) {
            throw new IllegalArgumentException("El grupo ya existe");
        }

        Grupo grupo = new Grupo();

        grupo.setNombre(nombre);
        grupo.setEtapa(etapa.strip());
        grupo.setActivo(true);

        return grupoRepository.save(grupo);
    }

    public Grupo modificar(Long id, String nombre, String etapa) {

        Grupo grupo = buscarPorId(id);

        nombre = nombre.strip();

        // La BD compara sin distinguir mayúsculas ni tildes: si el que ya
        // tiene ese nombre es este mismo grupo, no es un repetido.
        boolean loTieneOtro = grupoRepository.findByNombre(nombre)
                .filter(otro -> !otro.getId().equals(grupo.getId()))
                .isPresent();

        if (loTieneOtro) {
            throw new IllegalArgumentException("El grupo ya existe");
        }

        grupo.setNombre(nombre);
        grupo.setEtapa(etapa.strip());

        return grupoRepository.save(grupo);
    }

    public void activar(Long id) {
        cambiarEstado(id, true);
    }

    public void desactivar(Long id) {
        cambiarEstado(id, false);
    }

    private void cambiarEstado(Long id, boolean activo) {

        Grupo grupo = buscarPorId(id);

        grupo.setActivo(activo);
        grupoRepository.save(grupo);
    }
}
