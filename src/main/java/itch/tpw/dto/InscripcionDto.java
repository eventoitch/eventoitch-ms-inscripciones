package itch.tpw.dto;

import java.time.LocalDateTime;

import itch.tpw.entity.EstadoInscripcion;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InscripcionDto {

    private Long id;

    @NotNull(message = "El id del evento es obligatorio")
    @Positive(message = "El id del evento debe ser positivo")
    private Long eventoId;

    @NotNull(message = "El id del estudiante es obligatorio")
    @Positive(message = "El id del estudiante debe ser positivo")
    private Long estudianteId;

    private LocalDateTime fechaInscripcion;

    private EstadoInscripcion estado;
}