package itch.tpw.service;

import java.util.List;

import itch.tpw.dto.InscripcionDto;

public interface InscripcionService {

    //registrar una inscripcion (o reactivarla si estaba cancelada)
    InscripcionDto createInscripcion(InscripcionDto inscripcionDto);

    //buscar una inscripcion por id
    InscripcionDto getInscripcionById(Long inscripcionId);

    //listar todas las inscripciones activas
    List<InscripcionDto> getAllInscripciones();

    //listar inscripciones de un evento
    List<InscripcionDto> getInscripcionesByEvento(Long eventoId);

    //listar inscripciones de un estudiante
    List<InscripcionDto> getInscripcionesByEstudiante(Long estudianteId);

    //cambiar el estado de una inscripcion (ej. de lista de espera a inscrito)
    InscripcionDto updateInscripcion(Long inscripcionId, InscripcionDto inscripcionDto);

    //cancelar una inscripcion (borrado logico)
    void deleteInscripcion(Long inscripcionId);
    
  //buscar inscripciones por nombre o apellidos del estudiante
    List<InscripcionDto> buscarPorNombreEstudiante(String nombre);

    //buscar inscripciones por titulo del evento
    List<InscripcionDto> buscarPorNombreEvento(String titulo);

    //buscar inscripciones por estado (INSCRITO, EN_LISTA_ESPERA, CANCELADO)
    List<InscripcionDto> buscarPorEstado(String estado);
    
  //buscar inscripciones segun el estado del evento
    List<InscripcionDto> buscarPorEstadoEvento(String estado);
    InscripcionDto createInscripcion(InscripcionDto inscripcionDto, boolean requiereAutorizacion);
    InscripcionDto autorizarInscripcion(Long inscripcionId);
    InscripcionDto rechazarInscripcion(Long inscripcionId);
}