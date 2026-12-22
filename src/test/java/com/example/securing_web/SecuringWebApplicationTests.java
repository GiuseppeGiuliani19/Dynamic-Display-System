package com.example.securing_web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:test;MODE=MySQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"ADMIN_USERNAME=capo",
		"ADMIN_PASSWORD=pw-Test-12345"
})
@AutoConfigureMockMvc
class SecuringWebApplicationTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private ImpiantoRepository impianti;

	@Autowired
	private SegnalazioneRepository segnalazioni;

	@Test
	@WithMockUser
	void pagesRender() throws Exception {
		Impianto impianto = new Impianto();
		impianto.setDescrizione("Test");
		impianto.setStatus("attivo");
		impianto.setPath("pal1");
		impianti.save(impianto);
		for (String url : new String[] {"/impianti", "/aggiungiImpianto", "/report",
				"/modificaImpianto?idimpianto=" + impianto.getIdimpianto()}) {
			mvc.perform(get(url)).andExpect(status().isOk());
		}
		mvc.perform(post("/cancellaImpianto").param("idimpianto", "1")).andExpect(status().isForbidden());
		mvc.perform(post("/cancellaImpianto").with(csrf()).param("idimpianto", impianto.getIdimpianto().toString()))
				.andExpect(status().is3xxRedirection());
	}

	@Test
	void requiresLogin() throws Exception {
		mvc.perform(get("/impianti")).andExpect(status().is3xxRedirection());
		mvc.perform(get("/login")).andExpect(status().isOk());
	}

	@Test
	void firstUserCanLogIn() throws Exception {
		mvc.perform(formLogin().user("capo").password("pw-Test-12345")).andExpect(authenticated());
		mvc.perform(formLogin().user("capo").password("sbagliata")).andExpect(unauthenticated());
	}

	@Test
	void screensLoadWithoutLogin() throws Exception {
		for (String url : new String[] {"/html/banner1.html", "/xml/pal1.xml", "/banner1.css", "/meteo.js", "/star1.png"}) {
			mvc.perform(get(url)).andExpect(status().isOk());
		}
	}

	@Test
	@WithMockUser
	void reportIncludesTheLastMinute() throws Exception {
		Segnalazione segnale = new Segnalazione();
		segnale.setIdImpianto(77L);
		segnale.setIdPalinsesto(1L);
		segnale.setIdCartellone(1L);
		segnale.setDurata(30);
		segnale.setTimestamp(LocalDateTime.of(2024, 5, 1, 10, 30, 45));
		segnalazioni.save(segnale);
		mvc.perform(get("/report").param("startDate", "2024-05-01T10:00").param("endDate", "2024-05-01T10:30"))
				.andExpect(content().string(containsString("<td>77</td>")));
		mvc.perform(get("/report").param("startDate", "2024-05-01T10:00").param("endDate", "2024-05-01T10:29"))
				.andExpect(content().string(not(containsString("<td>77</td>"))));
	}
}
