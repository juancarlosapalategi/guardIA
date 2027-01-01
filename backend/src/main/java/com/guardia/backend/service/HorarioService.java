package com.guardia.backend.service;

import com.guardia.backend.entity.Horario;
import com.guardia.backend.exception.NoEncontradoException;
import com.guardia.backend.repository.HorarioRepository;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class HorarioService {

    private final HorarioRepository horarioRepository;
    private final ProfesorService profesorService;
    private final GrupoService grupoService;

    public HorarioService(HorarioRepository horarioRepository,
                          ProfesorService profesorService,
                          GrupoService grupoService) {

        this.horarioRepository = horarioRepository;
        this.profesorService = profesorService;
        this.grupoService = grupoService;
    }

    public List<Horario> listar() {
        return horarioRepository
                .findAllByOrderByDiaSemanaAscHoraInicioAsc();
    }

    // Si no existe, NoEncontradoException (404)
    public Horario buscarPorId(Long id) {
        return horarioRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Horario no encontrado"));
    }

    public List<Horario> listarPorProfesor(Long profesorId) {

        return horarioRepository
                .findByProfesorIdOrderByDiaSemanaAscHoraInicioAsc(profesorId);
    }

    public List<Horario> listarPorGrupo(Long grupoId) {
        return horarioRepository.findByGrupoId(grupoId);
    }

    public List<Horario> listarPorProfesorYDia(Long profesorId,
                                               int diaSemana) {

        return horarioRepository
                .findByProfesorIdAndDiaSemana(profesorId, diaSemana);
    }

    // Profesor o grupo inexistentes → NoEncontradoException (404)
    public Horario crear(Long profesorId, Long grupoId, int diaSemana,
                         LocalTime horaInicio, LocalTime horaFin,
                         String materia) {

        return guardar(rellenar(new Horario(), profesorId, grupoId,
                diaSemana, horaInicio, horaFin, materia));
    }

    // Horario, profesor o grupo inexistentes → NoEncontradoException (404)
    public Horario modificar(Long id, Long profesorId, Long grupoId,
                             int diaSemana, LocalTime horaInicio,
                             LocalTime horaFin, String materia) {

        Horario horario = buscarPorId(id);

        return guardar(rellenar(horario, profesorId, grupoId,
                diaSemana, horaInicio, horaFin, materia));
    }

    // Busca el profesor y el grupo y monta la entidad; aún no la valida ni la guarda
    private Horario rellenar(Horario horario, Long profesorId, Long grupoId,
                             int diaSemana, LocalTime horaInicio,
                             LocalTime horaFin, String materia) {

        horario.setProfesor(profesorService.buscarPorId(profesorId));
        horario.setGrupo(grupoService.buscarPorId(grupoId));
        horario.setDiaSemana(diaSemana);
        horario.setHoraInicio(sinSegundos(horaInicio));
        horario.setHoraFin(sinSegundos(horaFin));
        horario.setMateria(materia.strip());

        return horario;
    }

    private Horario guardar(Horario horario) {

        if (horario.getDiaSemana() < 1 || horario.getDiaSemana() > 5) {
            throw new IllegalArgumentException("El día no es válido");
        }

        if (horario.getHoraInicio() == null
                || horario.getHoraFin() == null
                || !horario.getHoraInicio().isBefore(horario.getHoraFin())) {

            throw new IllegalArgumentException("Las horas no son válidas");
        }

        if (profesorOcupado(horario)) {
            throw new IllegalArgumentException(
                    "El profesor ya tiene una clase en ese horario");
        }

        if (grupoOcupado(horario)) {
            throw new IllegalArgumentException(
                    "El grupo ya tiene una clase en ese horario");
        }

        return horarioRepository.save(horario);
    }

    // Si no existe, NoEncontradoException (404). Las coberturas ya generadas
    // guardan su propia copia de grupo, horas y materia, así que no se tocan.
    public void eliminar(Long id) {
        horarioRepository.delete(buscarPorId(id));
    }

    private boolean profesorOcupado(Horario horario) {

        List<Horario> horarios = horarioRepository
                .findByProfesorIdAndDiaSemana(
                        horario.getProfesor().getId(),
                        horario.getDiaSemana());

        for (Horario existente : horarios) {

            if (existente.getId().equals(horario.getId())) {
                continue;
            }

            if (coincidenHoras(
                    horario.getHoraInicio(),
                    horario.getHoraFin(),
                    existente.getHoraInicio(),
                    existente.getHoraFin())) {

                return true;
            }
        }

        return false;
    }

    private boolean grupoOcupado(Horario horario) {

        List<Horario> horarios = horarioRepository
                .findByGrupoIdAndDiaSemana(
                        horario.getGrupo().getId(),
                        horario.getDiaSemana());

        for (Horario existente : horarios) {

            if (existente.getId().equals(horario.getId())) {
                continue;
            }

            if (coincidenHoras(
                    horario.getHoraInicio(),
                    horario.getHoraFin(),
                    existente.getHoraInicio(),
                    existente.getHoraFin())) {

                return true;
            }
        }

        return false;
    }

    // La BD guarda las horas con minutos (y redondea los segundos): se quitan
    // antes de validar para que lo que se valida y se devuelve sea lo que se guarda.
    // Estático para poder usarlo también donde HorarioService es un mock en los tests.
    public static LocalTime sinSegundos(LocalTime hora) {
        return hora == null ? null : hora.truncatedTo(ChronoUnit.MINUTES);
    }

    public boolean coincidenHoras(LocalTime inicio1, LocalTime fin1,
                                  LocalTime inicio2, LocalTime fin2) {

        return inicio1.isBefore(fin2) && fin1.isAfter(inicio2);
    }
}