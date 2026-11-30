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

    //inscripcion directa (estudiantes, o el organizador inscribiendo a alguien)
    @Override
    @Transactional
    public InscripcionDto createInscripcion(InscripcionDto inscripcionDto) {
        return createInscripcion(inscripcionDto, false);
    }

    //requiereAutorizacion = true para docentes e invitados: queda PENDIENTE hasta que el organizador autorice
    @Override
    @Transactional
    public InscripcionDto createInscripcion(InscripcionDto inscripcionDto, boolean requiereAutorizacion) {
        //validar con los otros microservicios que el evento y el estudiante existan
        EventoDto evento = eventoClient.obtenerEvento(inscripcionDto.getEventoId());
        usuarioClient.obtenerUsuario(inscripcionDto.getEstudianteId());

        validarEventoAbierto(evento);

        Optional<Inscripcion> existente = inscripcionRepository
                .findByEventoIdAndEstudianteId(inscripcionDto.getEventoId(), inscripcionDto.getEstudianteId());

        if (existente.isPresent()) {
            Inscripcion inscripcion = existente.get();

            //si esta activa (inscrito, en espera, pendiente o rechazada) no se puede repetir
            if (inscripcion.getEstado() != EstadoInscripcion.CANCELADO) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El estudiante " + inscripcionDto.getEstudianteId()
                        + " ya esta registrado en el evento " + inscripcionDto.getEventoId()
                        + " con estado " + inscripcion.getEstado());
            }

            //si estaba cancelada se reactiva se forma al final 
            inscripcion.setFechaInscripcion(LocalDateTime.now());
            inscripcion.setEstado(estadoInicial(evento, requiereAutorizacion));
            return InscripcionMapper.maptoInscripcionDto(inscripcionRepository.save(inscripcion));
        }

        //nueva inscripcion
        Inscripcion inscripcion = InscripcionMapper.maptoInscripcion(inscripcionDto);
        inscripcion.setId(null);
        inscripcion.setFechaInscripcion(LocalDateTime.now());
        inscripcion.setEstado(estadoInicial(evento, requiereAutorizacion));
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

        //las solicitudes de docentes/invitados se resuelven con autorizar o rechazar
        if (inscripcion.getEstado() == EstadoInscripcion.PENDIENTE
                || inscripcion.getEstado() == EstadoInscripcion.RECHAZADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La inscripcion esta " + inscripcion.getEstado()
                    + ". Usa /autorizar o /rechazar para resolverla");
        }

        //solo se permite cambiar entre INSCRITO y EN_LISTA_ESPERA
        EstadoInscripcion nuevo = inscripcionDto.getEstado();
        if (nuevo != EstadoInscripcion.INSCRITO && nuevo != EstadoInscripcion.EN_LISTA_ESPERA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El estado debe ser INSCRITO o EN_LISTA_ESPERA. Para cancelar usa DELETE");
        }

      //no permitir pasar a INSCRITO si el evento ya esta lleno
        if (nuevo == EstadoInscripcion.INSCRITO
                && inscripcion.getEstado() == EstadoInscripcion.EN_LISTA_ESPERA) {
            EventoDto evento = eventoClient.obtenerEvento(inscripcion.getEventoId());
            if (calcularEstado(evento) == EstadoInscripcion.EN_LISTA_ESPERA) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El evento ya no tiene cupo disponible");
            }
        }
        
        inscripcion.setEstado(nuevo);
        Inscripcion updatedInscripcion = inscripcionRepository.save(inscripcion);
        return InscripcionMapper.maptoInscripcionDto(updatedInscripcion);
    }

    //el organizador autoriza la solicitud de un docente/invitado: pasa a INSCRITO (o a lista de espera si no hay cupo)
    @Override
    @Transactional
    public InscripcionDto autorizarInscripcion(Long inscripcionId) {
        Inscripcion inscripcion = buscarActiva(inscripcionId);

        if (inscripcion.getEstado() != EstadoInscripcion.PENDIENTE
                && inscripcion.getEstado() != EstadoInscripcion.RECHAZADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Solo se pueden autorizar inscripciones PENDIENTES o RECHAZADAS. Estado actual: "
                    + inscripcion.getEstado());
        }

        EventoDto evento = eventoClient.obtenerEvento(inscripcion.getEventoId());
        validarEventoAbierto(evento);

        inscripcion.setEstado(calcularEstado(evento));
        return InscripcionMapper.maptoInscripcionDto(inscripcionRepository.save(inscripcion));
    }

    //el organizador rechaza la solicitud de un docente/invitado
    @Override
    @Transactional
    public InscripcionDto rechazarInscripcion(Long inscripcionId) {
        Inscripcion inscripcion = buscarActiva(inscripcionId);

        if (inscripcion.getEstado() != EstadoInscripcion.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Solo se pueden rechazar inscripciones PENDIENTES. Estado actual: " + inscripcion.getEstado());
        }

        inscripcion.setEstado(EstadoInscripcion.RECHAZADO);
        return InscripcionMapper.maptoInscripcionDto(inscripcionRepository.save(inscripcion));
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

    //el evento debe aceptar inscripciones
    private void validarEventoAbierto(EventoDto evento) {
        if ("CANCELADO".equals(evento.getEstado()) || "FINALIZADO".equals(evento.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No se puede inscribir a un evento " + evento.getEstado());
        }
        // TODO paso 6 del pizarron: validar fecha y hora (que el evento no haya iniciado).
        // La fecha/hora vive en ms-agenda; falta consultarla desde aqui.
    }

    //PENDIENTE si requiere autorizacion; si no, INSCRITO si hay lugar o EN_LISTA_ESPERA si ya esta lleno
    private EstadoInscripcion estadoInicial(EventoDto evento, boolean requiereAutorizacion) {
        return requiereAutorizacion ? EstadoInscripcion.PENDIENTE : calcularEstado(evento);
    }
    
  //INSCRITO si hay lugar, EN_LISTA_ESPERA si ya esta lleno (las PENDIENTES no ocupan cupo)
    private EstadoInscripcion calcularEstado(EventoDto evento) {
        long inscritos = inscripcionRepository.countByEventoIdAndEstado(evento.getIdEvento(), EstadoInscripcion.INSCRITO);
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
                .map(EventoDto::getIdEvento)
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
                    "Estado invalido: " + estado
                    + ". Usa INSCRITO, EN_LISTA_ESPERA, PENDIENTE, RECHAZADO o CANCELADO");
        }

        return inscripcionRepository.findByEstadoOrderByFechaInscripcionAsc(estadoInscripcion).stream()
                .map(InscripcionMapper::maptoInscripcionDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<InscripcionDto> buscarPorEstadoEvento(String estado) {
        //1. preguntar a eventos que eventos tienen ese estado
        List<Long> ids = eventoClient.buscarPorEstado(estado).stream()
                .map(EventoDto::getIdEvento)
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
