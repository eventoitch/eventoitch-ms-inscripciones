package itch.tpw.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tpw.entity.EstadoInscripcion;
import itch.tpw.entity.Inscripcion;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Long> {

	Optional<Inscripcion> findByEventoIdAndEstudianteId(Long eventoId, Long estudianteId);
	
	List<Inscripcion> findByEventoIdOrderByFechaInscripcionAsc(Long eventoId);

	List<Inscripcion> findByEstudianteIdOrderByFechaInscripcionDesc(Long estudianteId);

	long countByEventoIdAndEstado(Long eventoId, EstadoInscripcion estado);
	
	Optional<Inscripcion> findFirstByEventoIdAndEstadoOrderByFechaInscripcionAsc(Long eventoId, EstadoInscripcion estado);
	
	List<Inscripcion> findByEventoIdInOrderByFechaInscripcionAsc(List<Long> eventoIds);

	List<Inscripcion> findByEstudianteIdInOrderByFechaInscripcionAsc(List<Long> estudianteIds);

	List<Inscripcion> findByEstadoOrderByFechaInscripcionAsc(EstadoInscripcion estado);
}
