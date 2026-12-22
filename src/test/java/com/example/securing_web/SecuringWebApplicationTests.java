package com.example.securing_web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:test;MODE=MySQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class SecuringWebApplicationTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private ImpiantoRepository impianti;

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
}
