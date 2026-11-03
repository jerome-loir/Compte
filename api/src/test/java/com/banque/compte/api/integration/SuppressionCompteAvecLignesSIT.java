package com.banque.compte.api.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
@DisplayName("Suppression d'un compte avec ses lignes (API + base H2)")
class SuppressionCompteAvecLignesSIT {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	private long creerCompte(String nom) throws Exception {
		final String reponse = mockMvc.perform(post("/compte")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nom":"%s","prenom":"Jean","mail":"jean@test.fr"}
								""".formatted(nom)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return objectMapper.readTree(reponse).get("numeroCompte").asLong();
	}

	private long creerLigne(long numeroCompte, String description) throws Exception {
		final String reponse = mockMvc.perform(post("/ligne")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"numeroCompte":%d,"description":"%s","categorie":"Courses","montant":-23.98,"dateOperation":"2025-09-21"}
								""".formatted(numeroCompte, description)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return objectMapper.readTree(reponse).get("id").asLong();
	}

	@Test
	@Tag("integration-systeme")
	@Tag("suppression")
	@DisplayName("Supprimer un compte supprime ses lignes en base, et seulement les siennes")
	void supprimerCompte_doitSupprimerSesLignesEtLaisserCellesDesAutresComptes() throws Exception {
		// GIVEN : un compte avec deux lignes, et un autre compte avec une ligne
		final String suffixe = String.valueOf(System.currentTimeMillis());
		final long compteASupprimer = creerCompte("SIT_a_supprimer_" + suffixe);
		final long compteConserve = creerCompte("SIT_conserve_" + suffixe);
		final long premiereLigne = creerLigne(compteASupprimer, "ligne1_" + suffixe);
		final long secondeLigne = creerLigne(compteASupprimer, "ligne2_" + suffixe);
		final long ligneConservee = creerLigne(compteConserve, "ligne3_" + suffixe);

		// Garde-fou : sans lignes au départ, le test réussirait sans rien prouver
		mockMvc.perform(get("/lignes/{numeroCompte}", compteASupprimer))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));

		// WHEN
		mockMvc.perform(delete("/compte/{id}", compteASupprimer))
				.andExpect(status().isNoContent());

		// THEN : le compte et ses lignes ont disparu de la base
		mockMvc.perform(get("/compte/{id}", compteASupprimer))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/lignes/{numeroCompte}", compteASupprimer))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isArray())
				.andExpect(jsonPath("$").isEmpty());
		mockMvc.perform(get("/ligne/{id}", premiereLigne))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/ligne/{id}", secondeLigne))
				.andExpect(status().isNotFound());

		// THEN : la ligne de l'autre compte est intacte
		mockMvc.perform(get("/ligne/{id}", ligneConservee))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.numeroCompte").value(compteConserve));

		// Nettoyage de l'autre compte (et de sa ligne)
		mockMvc.perform(delete("/compte/{id}", compteConserve))
				.andExpect(status().isNoContent());
	}
}
