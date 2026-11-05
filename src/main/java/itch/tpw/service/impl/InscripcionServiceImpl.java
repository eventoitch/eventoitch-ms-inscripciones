package itch.tpw.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import itch.tpw.client.EventoClient;
import itch.tpw.client.UsuarioClient;
import itch.tpw.dto.EventoDto;
import itch.tpw.dto.InscripcionDto;
import itch.tpw.dto.UsuarioDto;
import itch.tpw.entity.EstadoInscripcion;
import itch.tpw.entity.Inscripcion;
import itch.tpw.mapper.InscripcionMapper;
import itch.tpw.repository.InscripcionRepository;
import itch.tpw.service.InscripcionService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class InscripcionServiceImpl implements InscripcionService {

    private InscripcionRepository inscripcionRepository;
    private EventoClient eventoClient;
    private UsuarioClient usuarioClient;

    @Override
    @Transactional
    public InscripcionDto createInscripcion(InscripcionDto inscripcionDto) {
        //validar con los otros microservicios que el evento y el estudiante existan
        EventoDto evento = eventoClient.obtenerEvento(inscripcionDto.getEventoId());
        usuarioClient.obtenerUsuario(inscripcionDto.getEstudianteId());

        if ("CANCELADO".equals(evento.getEstado()) || "FINALIZADO".equals(evento.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No se puede inscribir a un evento " + evento.getEstado());
        }

        Optional<Inscripcion> existente = inscripcionRepository
                .findByEventoIdAndEstudianteId(inscripcionDto.getEventoId(), inscripcionDto.getEstudianteId());

        if (existente.isPresent()) {
            Inscripcion inscripcion = existente.get();

            //si esta activa (inscrito o en espera) no se puede repetir
            if (inscripcion.getEstado() != EstadoInscripcion.CANCELADO) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El estudiante " + inscripcionDto.getEstudianteId()
                        + " ya esta registrado en el evento " + inscripcionDto.getEventoId()
                        + " con estado " + inscripcion.getEstado());
            }

            //si estaba cancelada se reactiva se forma al final 
            inscripcion.setFechaInscripcion(LocalDateTime.now());
            inscripcion.setEstado(calcularEstado(evento));
            return InscripcionMapper.maptoInscripcionDto(inscripcionRepository.save(inscripcion));
        }

        //nueva inscripcion
        Inscripcion inscripcion = InscripcionMapper.maptoInscripcion(inscripcionDto);
        inscripcion.setId(null);
        inscripcion.setFechaInscripcion(LocalDateTime.now());
        inscripcion.setEstado(calcularEstado(evento));
        return InscripcionMapper.maptoInscripcionDto(inscripcionRepository.save(inscripcion));
    }

    @Override
    public InscripcionDto getInscripcionById(Long inscripcionId) {
        Inscripcion inscripcion = buscarActiva(inscripcionId);
        return InscripcionMapper.maptoInscripcionDto(inscripcion);
    }

    @Override
    public List<InscripcionDto> getAllInscripciones() {
        return inscripcionRepository.findAll().stream()
                .filter(i -> i.getEstado() != EstadoInscripcion.CANCELADO)
                .map(InscripcionMapper::maptoInscripcionDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<InscripcionDto> getInscripcionesByEvento(Long eventoId) {
        return inscripcionRepository.findByEventoIdOrderByFechaInscripcionAsc(eventoId).stream()
                .map(InscripcionMapper::maptoInscripcionDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<InscripcionDto> getInscripcionesByEstudiante(Long estudianteId) {
        return inscripcionRepository.findByEstudianteIdOrderByFechaInscripcionDesc(estudianteId).stream()
                .map(InscripcionMapper::maptoInscripcionDto)
                .collect(Collectors.toList());
    }

    @Override
    public InscripcionDto updateInscripcion(Long inscripcionId, InscripcionDto inscripcionDto) {
        Inscripcion inscripcion = buscarActiva(inscripcionId);

        //solo se permite cambiar entre INSCRITO y EN_LISTA_ESPERA
        if (inscripcionDto.getEstado() == null || inscripcionDto.getEstado() == EstadoInscripcion.CANCELADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El estado debe ser INSCRITO o EN_LISTA_ESPERA. Para cancelar usa DELETE");
        }

      //no permitir pasar a INSCRITO si el evento ya esta lleno
        if (inscripcionDto.getEstado() == EstadoInscripcion.INSCRITO
                && inscripcion.getEstado() == EstadoInscripcion.EN_LISTA_ESPERA) {
            EventoDto evento = eventoClient.obtenerEvento(inscripcion.getEventoId());
            if (calcularEstado(evento) == EstadoInscripcion.EN_LISTA_ESPERA) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El evento ya no tiene cupo disponible");
            }
        }
        
        inscripcion.setEstado(inscripcionDto.getEstado());
        Inscripcion updatedInscripcion = inscripcionRepository.save(inscripcion);
        return InscripcionMapper.maptoInscripcionDto(updatedInscripcion);
    }

    @Override
    @Transactional
    public void deleteInscripcion(Long inscripcionId) {
        Inscripcion inscripcion = buscarActiva(inscripcionId);
        boolean liberaLugar = inscripcion.getEstado() == EstadoInscripcion.INSCRITO;

        //borrado logico
        inscripcion.setEstado(EstadoInscripcion.CANCELADO);
        inscripcionRepository.save(inscripcion);

        //si se libero un lugar, se le asigna al primero de la lista de espera 
        if (liberaLugar) {
            inscripcionRepository
                    .findFirstByEventoIdAndEstadoOrderByFechaInscripcionAsc(
                            inscripcion.getEventoId(), EstadoInscripcion.EN_LISTA_ESPERA)
                    .ifPresent(siguiente -> {
                        siguiente.setEstado(EstadoInscripcion.INSCRITO);
                        inscripcionRepository.save(siguiente);
                    });
        }
    }

    //busca la inscripcion y valida que no este cancelada
    private Inscripcion buscarActiva(Long inscripcionId) {
        Inscripcion inscripcion = inscripcionRepository.findById(inscripcionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "La inscripcion no existe con el ID: " + inscripcionId));

        if (inscripcion.getEstado() == EstadoInscripcion.CANCELADO) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "La inscripcion no existe con el ID: " + inscripcionId);
        }
        return inscripcion;
    }
    
  //INSCRITO si hay lugar, EN_LISTA_ESPERA si ya esta lleno
    private EstadoInscripcion calcularEstado(EventoDto evento) {
        long inscritos = inscripcionRepository.countByEventoIdAndEstado(evento.getId(), EstadoInscripcion.INSCRITO);
        return inscritos < evento.getCupoMaximo() ? EstadoInscripcion.INSCRITO : EstadoInscripcion.EN_LISTA_ESPERA;
    }
    
    @Override
    public List<InscripcionDto> buscarPorNombreEstudiante(String nombre) {
        List<Long> ids = usuarioClient.buscarPorNombre(nombre).stream()
                .map(UsuarioDto::getId)
                .collect(Collectors.toList());

        if (ids.isEmpty()) {
            return List.of();
        }

        return inscripcionRepository.findByEstudianteIdInOrderByFechaInscripcionAsc(ids).stream()
                .map(InscripcionMapper::maptoInscripcionDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<InscripcionDto> buscarPorNombreEvento(String titulo) {
        List<Long> ids = eventoClient.buscarPorTitulo(titulo).stream()
                .map(EventoDto::getId)
                .collect(Collectors.toList());

        if (ids.isEmpty()) {
            return List.of();
        }

        return inscripcionRepository.findByEventoIdInOrderByFechaInscripcionAsc(ids).stream()
                .map(InscripcionMapper::maptoInscripcionDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<InscripcionDto> buscarPorEstado(String estado) {
        EstadoInscripcion estadoInscripcion;
        try {
            estadoInscripcion = EstadoInscripcion.valueOf(estado.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Estado invalido: " + estado + ". Usa INSCRITO, EN_LISTA_ESPERA o CANCELADO");
        }

        return inscripcionRepository.findByEstadoOrderByFechaInscripcionAsc(estadoInscripcion).stream()
                .map(InscripcionMapper::maptoInscripcionDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<InscripcionDto> buscarPorEstadoEvento(String estado) {
        //1. preguntar a eventos que eventos tienen ese estado
        List<Long> ids = eventoClient.buscarPorEstado(estado).stream()
                .map(EventoDto::getId)
                .collect(Collectors.toList());

        if (ids.isEmpty()) {
            return List.of();
        }

        //2. traer las inscripciones de esos eventos
        return inscripcionRepository.findByEventoIdInOrderByFechaInscripcionAsc(ids).stream()
                .map(InscripcionMapper::maptoInscripcionDto)
                .collect(Collectors.toList());
    }
}