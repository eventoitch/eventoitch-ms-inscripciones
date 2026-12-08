package itch.tpw;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import itch.tpw.controller.InscripcionController;
import itch.tpw.exception.GlobalExceptionHandler;
import itch.tpw.security.ManejadorErroresSeguridad;
import itch.tpw.security.SecurityConfig;
import itch.tpw.service.InscripcionService;

@WebMvcTest(controllers = InscripcionController.class)
@Import({ SecurityConfig.class, ManejadorErroresSeguridad.class, GlobalExceptionHandler.class })
@TestPropertySource(properties = "seguridad.jwt.secreto=" + DocenteSoloConsultaTests.SECRETO)
@EnableWebSecurity
class DocenteSoloConsultaTests {

	static final String SECRETO = "secreto-de-pruebas-con-al-menos-treinta-y-dos-caracteres";

	@Autowired
	private MockMvc mvc;
	@MockitoBean
	private InscripcionService service;

	@Test
	void elDocenteConsultaInscripcionesDeAlumnosYEventos() throws Exception {
		mvc.perform(get("/api/inscripciones/evento/1").header("Authorization", bearer("DOCENTE")))
				.andExpect(status().isOk());
		mvc.perform(get("/api/inscripciones/estudiante/99").header("Authorization", bearer("DOCENTE")))
				.andExpect(status().isOk());
	}

	@Test
	void elDocenteNoAutorizaYElEstudianteNoVeLoAjeno() throws Exception {
		mvc.perform(put("/api/inscripciones/1/autorizar").header("Authorization", bearer("DOCENTE")))
				.andExpect(status().isForbidden());
		mvc.perform(get("/api/inscripciones/estudiante/99").header("Authorization", bearer("ESTUDIANTE")))
				.andExpect(status().isForbidden());
	}

	private static String bearer(String rol) throws Exception {
		SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), new JWTClaimsSet.Builder()
				.claim("tipo", "ACCESS").claim("rol", rol).claim("usuarioId", 7)
				.expirationTime(Date.from(Instant.now().plusSeconds(300))).build());
		jwt.sign(new MACSigner(SECRETO.getBytes(StandardCharsets.UTF_8)));
		return "Bearer " + jwt.serialize();
	}
}
