package com.example.securing_web;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:test;MODE=MySQL",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"LOGIN_PATH=" + SecuringWebApplicationTests.LOGIN,
		"ADMIN_USERNAME=capo",
		"ADMIN_PASSWORD=pw-Test-12345"
})
@AutoConfigureMockMvc
class SecuringWebApplicationTests {

	static final String LOGIN = "/ingresso-7f3k";

	@Autowired
	private AvvisoAccessoRepository avvisi;

	@Autowired
	private UserRepository utenti;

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
		for (String url : new String[] {"/", "/home", "/impianti", "/report", "/aggiungiImpianto", "/modificaImpianto?idimpianto=1",
				"/visualizzaPalinsesto?idimpianto=1", "/login", "/non-esiste"}) {
			mvc.perform(get(url)).andExpect(status().isNotFound()).andExpect(header().doesNotExist("Location"));
		}
		mvc.perform(post("/cancellaImpianto").with(csrf()).param("idimpianto", "1")).andExpect(status().isNotFound());
		mvc.perform(get(LOGIN)).andExpect(status().isOk()).andExpect(content().string(containsString("action=\"" + LOGIN + "\"")));
	}

	@Test
	void firstUserCanLogIn() throws Exception {
		for (int i = 0; i < 12; i++) {
			mvc.perform(formLogin(LOGIN).user("capo").password("pw-Test-12345")).andExpect(authenticated());
		}
		mvc.perform(formLogin(LOGIN).user("capo").password("sbagliata")).andExpect(unauthenticated());
		Assertions.assertTrue(utenti.getUserByUsername("capo").getPassword().startsWith("$2"));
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
				.andExpect(content().string(containsString(">77</td>")));
		mvc.perform(get("/report").param("startDate", "2024-05-01T10:00").param("endDate", "2024-05-01T10:29"))
				.andExpect(content().string(not(containsString(">77</td>"))));
	}

	@Test
	@WithMockUser
	void forgedDataIsRefused() throws Exception {
		String[][] wrong = {
				{"descrizione", " "}, {"descrizione", "x".repeat(256)}, {"latitudine", "NaN"}, {"latitudine", "91"},
				{"longitudine", "-181"}, {"longitudine", "Infinity"}, {"longitudine", "abc"},
				{"path", "../../application"}, {"path", "https://evil.example/x"}, {"status", "boh"}};
		long before = impianti.count();
		for (String[] change : wrong) {
			Map<String, String> data = new HashMap<>(Map.of("descrizione", "Ok", "latitudine", "38.1",
					"longitudine", "13.3", "path", "pal1", "status", "attivo"));
			data.put(change[0], change[1]);
			MockHttpServletRequestBuilder request = post("/aggiungiImpianto").with(csrf());
			data.forEach(request::param);
			mvc.perform(request).andExpect(status().isBadRequest());
		}
		Assertions.assertEquals(before, impianti.count());
	}

	@Test
	@WithMockUser
	void impossibleReportDatesAreRefused() throws Exception {
		for (String date : new String[]{"+999999999-12-31T23:59", "0001-01-01T00:00", "9999-12-31T23:59", "ieri"}) {
			mvc.perform(get("/report").param("startDate", "2026-01-01T00:00").param("endDate", date))
					.andExpect(status().isBadRequest());
		}
	}

	@Test
	@WithMockUser
	void descriptionIsEscaped() throws Exception {
		mvc.perform(post("/aggiungiImpianto").with(csrf()).param("descrizione", "<script>alert(1)</script>")
				.param("latitudine", "38.1").param("longitudine", "13.3").param("path", "pal2").param("status", "attivo"))
				.andExpect(redirectedUrl("/impianti"));
		mvc.perform(get("/impianti")).andExpect(content().string(not(containsString("<script>alert(1)"))))
				.andExpect(header().string("X-Frame-Options", "SAMEORIGIN"));
	}

	@Test
	void tooManyWrongPasswordsBlockTheAddress() throws Exception {
		RequestPostProcessor attacker = request -> {
			request.setRemoteAddr("203.0.113.9");
			return request;
		};
		for (int i = 0; i < LoginThrottle.LIMIT; i++) {
			mvc.perform(post(LOGIN).servletPath(LOGIN).with(csrf()).with(attacker)
					.param("username", "ladro").param("password", "no")).andExpect(redirectedUrl(LOGIN + "?error"));
		}
		Assertions.assertEquals(0, avvisi.count());
		for (int i = 0; i < 80; i++) {
			mvc.perform(post(LOGIN).servletPath(LOGIN).with(csrf()).with(attacker)
					.param("username", "ladro").param("password", "pw-Test-12345")).andExpect(redirectedUrl(LOGIN + "?bloccato"));
		}
		Assertions.assertEquals(1, avvisi.count());
		mvc.perform(formLogin(LOGIN).user("capo").password("pw-Test-12345")).andExpect(authenticated());
		mvc.perform(get("/impianti").with(user("capo")))
				.andExpect(content().string(containsString("ladro · indirizzo 203.0.113.9")));
	}

	@Test
	void simultaneousWrongPasswordsRaiseOneAlert() throws Exception {
		int threads = 40;
		CountDownLatch start = new CountDownLatch(1);
		try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
			List<Future<String>> answers = new ArrayList<>();
			for (int i = 0; i < threads; i++) {
				answers.add(pool.submit(() -> {
					start.await();
					return mvc.perform(post(LOGIN).servletPath(LOGIN).with(csrf()).with(request -> {
						request.setRemoteAddr("203.0.113.77");
						return request;
					}).param("username", "fretta").param("password", "no")).andReturn().getResponse().getRedirectedUrl();
				}));
			}
			start.countDown();
			int checked = 0;
			for (Future<String> answer : answers) {
				checked += (LOGIN + "?error").equals(answer.get()) ? 1 : 0;
			}
			Assertions.assertEquals(LoginThrottle.LIMIT, checked);
		}
		List<AvvisoAccesso> mine = new ArrayList<>();
		avvisi.findAll().forEach(alert -> {
			if ("fretta".equals(alert.getUtente())) {
				mine.add(alert);
			}
		});
		avvisi.deleteAll(mine); // Gli altri test contano gli avvisi
		Assertions.assertEquals(1, mine.size());
	}
}
