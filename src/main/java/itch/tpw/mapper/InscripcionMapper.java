package itch.tpw.mapper;

import itch.tpw.dto.InscripcionDto;
import itch.tpw.entity.Inscripcion;

public class InscripcionMapper {

    public static InscripcionDto maptoInscripcionDto(Inscripcion inscripcion) {
        return new InscripcionDto(
                inscripcion.getId(),
                inscripcion.getEventoId(),
                inscripcion.getEstudianteId(),
                inscripcion.getFechaInscripcion(),
                inscripcion.getEstado()
        );
    }

    public static Inscripcion maptoInscripcion(InscripcionDto inscripcionDto) {
        Inscripcion inscripcion = new Inscripcion();
        inscripcion.setId(inscripcionDto.getId());
        inscripcion.setEventoId(inscripcionDto.getEventoId());
        inscripcion.setEstudianteId(inscripcionDto.getEstudianteId());
        inscripcion.setFechaInscripcion(inscripcionDto.getFechaInscripcion());
        inscripcion.setEstado(inscripcionDto.getEstado());
        return inscripcion;
    }
}