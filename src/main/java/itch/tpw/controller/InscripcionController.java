package itch.tpw.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import itch.tpw.dto.InscripcionDto;
import itch.tpw.security.JwtUtils;
import itch.tpw.service.InscripcionService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;

/*
 * Permisos (pizarrón):
 * - Estudiante: se inscribe directo (el id sale del token), ve y cancela SOLO lo suyo.
 * - Docente e invitado: SOLICITAN la inscripción (queda PENDIENTE hasta que el organizador la autorice).
 * - Organizador y administrador: CRUD completo, ver inscritos por evento y autorizar/rechazar solicitudes.
 */
@CrossOrigin("*")
@AllArgsConstructor
@RestController
@RequestMapping("/api/inscripciones")
public class InscripcionController {

    private InscripcionService inscripcionService;

    //construir el REST API para registrar una inscripcion
    @PostMapping
    public ResponseEntity<InscripcionDto> createInscripcion(@Valid @RequestBody InscripcionDto inscripcionDto,
                                                            @AuthenticationPrincipal Jwt jwt) {
        // quien no es staff solo puede inscribirse a sí mismo: se ignora el id que mande el cliente
        if (!JwtUtils.esStaff(jwt)) {
            inscripcionDto.setEstudianteId(JwtUtils.usuarioId(jwt));
        }
        // docentes e invitados solicitan: necesitan la autorizacion del organizador
        String rol = JwtUtils.rol(jwt);
        boolean requiereAutorizacion = "DOCENTE".equals(rol) || "INVITADO".equals(rol);

        InscripcionDto savedInscripcion = inscripcionService.createInscripcion(inscripcionDto, requiereAutorizacion);
        return new ResponseEntity<>(savedInscripcion, HttpStatus.CREATED);
    }

    //construir el REST API para obtener una inscripcion por id
    @GetMapping("{id}")
    public ResponseEntity<InscripcionDto> getInscripcionById(@PathVariable("id") Long inscripcionId,
                                                             @AuthenticationPrincipal Jwt jwt) {
        InscripcionDto inscripcionDto = inscripcionService.getInscripcionById(inscripcionId);
        JwtUtils.exigirPropietario(jwt, inscripcionDto.getEstudianteId());
        return ResponseEntity.ok(inscripcionDto);
    }

    //construir el REST API para obtener todas las inscripciones activas
    @GetMapping
    @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMINISTRADOR')")
    public ResponseEntity<List<InscripcionDto>> getAllInscripciones() {
        List<InscripcionDto> inscripciones = inscripcionService.getAllInscripciones();
        return ResponseEntity.ok(inscripciones);
    }

    //construir el REST API para obtener las inscripciones de un evento
    @GetMapping("evento/{eventoId}")
    @PreAuthorize("hasAnyRole('DOCENTE','ORGANIZADOR','ADMINISTRADOR')")
    public ResponseEntity<List<InscripcionDto>> getInscripcionesByEvento(@PathVariable("eventoId") Long eventoId) {
        List<InscripcionDto> inscripciones = inscripcionService.getInscripcionesByEvento(eventoId);
        return ResponseEntity.ok(inscripciones);
    }

    //construir el REST API para obtener las inscripciones de un estudiante
    @GetMapping("estudiante/{estudianteId}")
    public ResponseEntity<List<InscripcionDto>> getInscripcionesByEstudiante(@PathVariable("estudianteId") Long estudianteId,
                                                                             @AuthenticationPrincipal Jwt jwt) {
        // el docente consulta la asistencia de los alumnos, que sale de sus inscripciones
        if (!"DOCENTE".equals(JwtUtils.rol(jwt))) {
            JwtUtils.exigirPropietario(jwt, estudianteId);
        }
        List<InscripcionDto> inscripciones = inscripcionService.getInscripcionesByEstudiante(estudianteId);
        return ResponseEntity.ok(inscripciones);
    }

    //construir el REST API para cambiar el estado de una inscripcion (INSCRITO <-> EN_LISTA_ESPERA)
    @PutMapping("{id}")
    @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMINISTRADOR')")
    public ResponseEntity<InscripcionDto> updateInscripcion(@PathVariable("id") Long inscripcionId,
                                                            @RequestBody InscripcionDto updatedInscripcion) {
        InscripcionDto inscripcionDto = inscripcionService.updateInscripcion(inscripcionId, updatedInscripcion);
        return ResponseEntity.ok(inscripcionDto);
    }

    //el organizador autoriza la solicitud de un docente/invitado
    @PutMapping("{id}/autorizar")
    @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMINISTRADOR')")
    public ResponseEntity<InscripcionDto> autorizarInscripcion(@PathVariable("id") Long inscripcionId) {
        return ResponseEntity.ok(inscripcionService.autorizarInscripcion(inscripcionId));
    }

    //el organizador rechaza la solicitud de un docente/invitado
    @PutMapping("{id}/rechazar")
    @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMINISTRADOR')")
    public ResponseEntity<InscripcionDto> rechazarInscripcion(@PathVariable("id") Long inscripcionId) {
        return ResponseEntity.ok(inscripcionService.rechazarInscripcion(inscripcionId));
    }

    //construir el REST API para cancelar una inscripcion (borrado logico)
    @DeleteMapping("{id}")
    public ResponseEntity<String> deleteInscripcion(@PathVariable("id") Long inscripcionId,
                                                    @AuthenticationPrincipal Jwt jwt) {
        InscripcionDto inscripcion = inscripcionService.getInscripcionById(inscripcionId);
        JwtUtils.exigirPropietario(jwt, inscripcion.getEstudianteId());
        inscripcionService.deleteInscripcion(inscripcionId);
        return ResponseEntity.ok("Inscripcion cancelada correctamente con el ID: " + inscripcionId);
    }
    
    //construir el REST API para buscar inscripciones por nombre del estudiante
    @GetMapping("buscar/estudiante/{nombre}")
    @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMINISTRADOR')")
    public ResponseEntity<List<InscripcionDto>> buscarPorNombreEstudiante(@PathVariable("nombre") String nombre) {
        return ResponseEntity.ok(inscripcionService.buscarPorNombreEstudiante(nombre));
    }

    //construir el REST API para buscar inscripciones por titulo del evento
    @GetMapping("buscar/evento/{titulo}")
    @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMINISTRADOR')")
    public ResponseEntity<List<InscripcionDto>> buscarPorNombreEvento(@PathVariable("titulo") String titulo) {
        return ResponseEntity.ok(inscripcionService.buscarPorNombreEvento(titulo));
    }

    //construir el REST API para buscar inscripciones por estado
    @GetMapping("buscar/estado/{estado}")
    @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMINISTRADOR')")
    public ResponseEntity<List<InscripcionDto>> buscarPorEstado(@PathVariable("estado") String estado) {
        return ResponseEntity.ok(inscripcionService.buscarPorEstado(estado));
    }
    
    //construir el REST API para buscar inscripciones por estado del evento
    @GetMapping("buscar/estado-evento/{estado}")
    @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMINISTRADOR')")
    public ResponseEntity<List<InscripcionDto>> buscarPorEstadoEvento(@PathVariable("estado") String estado) {
        return ResponseEntity.ok(inscripcionService.buscarPorEstadoEvento(estado));
    }
}
