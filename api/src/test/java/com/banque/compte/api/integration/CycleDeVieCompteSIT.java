package com.banque.compte.api.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@DisplayName("Cycle de vie d'un compte (API + base H2)")
class CycleDeVieCompteSIT {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	@Tag("integration-systeme")
	@DisplayName("Un compte peut être créé, lu, modifié partiellement puis supprimé")
	void cycleDeVieDUnCompte() throws Exception {
		// Nom unique : le test ne dépend pas des données du script SQL
		final String nom = "SIT_" + System.currentTimeMillis();
		final String nomModifie = nom + "_modifie";

		// ÉTAPE 1 - Création
		final String reponseCreation = mockMvc.perform(post("/compte")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nom":"%s","prenom":"Jean","mail":"jean@test.fr"}
								""".formatted(nom)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.numeroCompte").isNumber())
				.andReturn().getResponse().getContentAsString();
		final long numeroCompte = objectMapper.readTree(reponseCreation).get("numeroCompte").asLong();

		// ÉTAPE 2 - Lecture : le compte créé est bien relu depuis la base
		mockMvc.perform(get("/compte/{id}", numeroCompte))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nom").value(nom))
				.andExpect(jsonPath("$.prenom").value("Jean"))
				.andExpect(jsonPath("$.mail").value("jean@test.fr"));

		// ÉTAPE 3 - Modification partielle : seul le nom est transmis
		mockMvc.perform(put("/compte/{id}", numeroCompte)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nom":"%s"}
								""".formatted(nomModifie)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nom").value(nomModifie));

		// ÉTAPE 4 - Relecture : la modification est persistée, les champs non transmis sont intacts
		mockMvc.perform(get("/compte/{id}", numeroCompte))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nom").value(nomModifie))
				.andExpect(jsonPath("$.prenom").value("Jean"))
				.andExpect(jsonPath("$.mail").value("jean@test.fr"));

		// ÉTAPE 5 - Suppression
		mockMvc.perform(delete("/compte/{id}", numeroCompte))
				.andExpect(status().isNoContent());

		// ÉTAPE 6 - Le compte n'existe plus
		mockMvc.perform(get("/compte/{id}", numeroCompte))
				.andExpect(status().isNotFound());
	}
}
