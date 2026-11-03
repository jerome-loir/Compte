package com.banque.compte.api.integration;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.banque.compte.api.model.Ligne;
import com.banque.compte.api.repository.CompteRepository;
import com.banque.compte.api.repository.LigneRepository;
import com.banque.compte.api.service.CompteService;
import com.banque.compte.api.service.LigneService;

@ExtendWith(MockitoExtension.class)
@DisplayName("Suppression d'un compte (CompteService + LigneService)")
class SuppressionCompteIT {

	@Mock
	private CompteRepository compteRepository;

	@Mock
	private LigneRepository ligneRepository;

	private CompteService compteService;

	@BeforeEach
	void setUp() {
		LigneService ligneService = new LigneService(ligneRepository);
		compteService = new CompteService(compteRepository, ligneService);
	}

	@Test
	@Tag("integration-composants")
	@Tag("suppression")
	@DisplayName("Supprime les lignes du compte, et seulement elles, avant de supprimer le compte")
	void supprimerCompte_doitSupprimerLesLignesDuCompteAvantLeCompte() {
		// GIVEN
		Long numeroCompte = 1L;

		Ligne premiereLigneDuCompte = new Ligne();
		premiereLigneDuCompte.setId(10L);
		premiereLigneDuCompte.setNumeroCompte(numeroCompte);

		Ligne ligneDUnAutreCompte = new Ligne();
		ligneDUnAutreCompte.setId(20L);
		ligneDUnAutreCompte.setNumeroCompte(2L);

		Ligne secondeLigneDuCompte = new Ligne();
		secondeLigneDuCompte.setId(30L);
		secondeLigneDuCompte.setNumeroCompte(numeroCompte);

		when(ligneRepository.findAll())
				.thenReturn(List.of(premiereLigneDuCompte, ligneDUnAutreCompte, secondeLigneDuCompte));

		// WHEN
		compteService.supprimerCompte(numeroCompte);

		// THEN
		// Quelles lignes ? Celles du compte, pas celle de l'autre compte
		verify(ligneRepository, times(1)).deleteById(10L);
		verify(ligneRepository, times(1)).deleteById(30L);
		verify(ligneRepository, never()).deleteById(20L);

		// Dans quel ordre ? Toutes les lignes, puis le compte
		InOrder inOrder = inOrder(ligneRepository, compteRepository);
		inOrder.verify(ligneRepository, times(2)).deleteById(anyLong());
		inOrder.verify(compteRepository, times(1)).deleteById(numeroCompte);
	}
}
