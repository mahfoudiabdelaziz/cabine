package ma.emsi.cabinet.service.certificat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import ma.emsi.cabinet.dto.request.certificat.CertificatCreateRequest;
import ma.emsi.cabinet.dto.request.certificat.CertificatFiltreRequest;
import ma.emsi.cabinet.dto.response.certificat.CertificatDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.certificat.TypeCertificat;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.impl.certificat.CertificatServiceImpl;
import ma.emsi.cabinet.support.Sessions;

class CertificatServiceImplTest {

    private static final long DR_ALAMI = 2;
    private static final long DR_BENNANI = 4;

    private CertificatsEnMemoire base;
    private CertificatServiceImpl service;
    private final LocalDate aujourdhui = LocalDate.now();

    @BeforeEach
    void preparer() {
        base = new CertificatsEnMemoire();
        service = medecin(DR_ALAMI);
    }

    private CertificatServiceImpl medecin(long id) {
        return new CertificatServiceImpl(base, base, Sessions.avec(id, Role.MEDECIN));
    }

    private static CertificatCreateRequest repos(LocalDate debut, Integer jours) {
        return new CertificatCreateRequest(2, null, TypeCertificat.REPOS, debut, jours, "Extraction dentaire.");
    }

    @Test
    void unCertificatDePresenceEstDateDuJourEtSigneParLeMedecinConnecte() {
        CertificatDto c = service.creer(new CertificatCreateRequest(1, 10L, TypeCertificat.PRESENCE, null, null, null));

        assertEquals(aujourdhui, c.dateEmission());
        assertEquals("Test MEDECIN", c.nomMedecin());
        assertEquals("ALAMI Sara", c.nomPatient());
        assertEquals("VALIDE", c.statut());
        assertEquals(10L, c.idConsultation());
        assertEquals(DR_ALAMI, base.certificats.get(c.id()).getIdMedecin());
        assertTrue(c.numero().matches("CERT-" + aujourdhui.format(DateTimeFormatter.BASIC_ISO_DATE) + "-[0-9A-F]{4}"),
                c.numero());
    }

    @Test
    void unReposCouvreLaPeriodeSaisieFinIncluse() {
        CertificatDto c = service.creer(repos(aujourdhui, 3));

        assertEquals(aujourdhui, c.dateDebut());
        assertEquals(3, c.nombreJours().intValue());
        assertEquals(aujourdhui.plusDays(2), c.dateFin());
    }

    @Test
    void unCertificatSansDureeIgnoreLaPeriodeSaisie() {
        CertificatDto c = service.creer(new CertificatCreateRequest(1, null, TypeCertificat.SOINS, aujourdhui, 5, null));

        assertNull(c.dateDebut());
        assertNull(c.nombreJours());
        assertNull(c.dateFin());
    }

    @Test
    void leReposExigeUneDateDeDebut() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.creer(repos(null, 2)));
        assertTrue(e.getMessage().contains("date de début"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 91})
    void laDureeVaDeUnAQuatreVingtDixJours(int jours) {
        assertThrows(ValidationException.class, () -> service.creer(repos(aujourdhui, jours)));
    }

    @Test
    void laDureeEstObligatoirePourUneDispense() {
        assertThrows(ValidationException.class, () -> service.creer(
                new CertificatCreateRequest(1, null, TypeCertificat.DISPENSE_SPORT, aujourdhui, null, null)));
    }

    @Test
    void laDateDeDebutPeutPrecederDeSeptJoursAuPlus() {
        service.creer(repos(aujourdhui.minusDays(7), 2));
        assertThrows(ValidationException.class, () -> service.creer(repos(aujourdhui.minusDays(8), 2)));
    }

    @Test
    void laDateDeDebutNePeutPasDepasserTrenteJours() {
        service.creer(repos(aujourdhui.plusDays(30), 2));
        assertThrows(ValidationException.class, () -> service.creer(repos(aujourdhui.plusDays(31), 2)));
    }

    @Test
    void leTypeEtLePatientSontObligatoires() {
        assertThrows(ValidationException.class, () -> service.creer(
                new CertificatCreateRequest(1, null, null, null, null, null)));
        assertThrows(ValidationException.class, () -> service.creer(
                new CertificatCreateRequest(99, null, TypeCertificat.PRESENCE, null, null, null)));
        assertThrows(ValidationException.class, () -> service.creer(null));
        assertTrue(base.certificats.isEmpty());
    }

    @Test
    void laConsultationDoitConcernerLeMemePatient() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.creer(
                new CertificatCreateRequest(1, 20L, TypeCertificat.PRESENCE, null, null, null)));
        assertTrue(e.getMessage().contains("ne concerne pas"));
        assertThrows(ValidationException.class, () -> service.creer(
                new CertificatCreateRequest(1, 999L, TypeCertificat.PRESENCE, null, null, null)));
    }

    @Test
    void lesObservationsSontLimiteesAMilleCaracteres() {
        String longues = "x".repeat(1001);
        assertThrows(ValidationException.class, () -> service.creer(
                new CertificatCreateRequest(1, null, TypeCertificat.SOINS, null, null, longues)));
        CertificatDto c = service.creer(new CertificatCreateRequest(1, null, TypeCertificat.SOINS, null, null, "   "));
        assertNull(c.observations());
    }

    @Test
    void laSecretaireNAPasAccesAuxCertificats() {
        CertificatServiceImpl secretaire = new CertificatServiceImpl(base, base, Sessions.avec(3, Role.SECRETAIRE));

        assertThrows(AccessDeniedException.class, () -> secretaire.creer(repos(aujourdhui, 1)));
        assertThrows(AccessDeniedException.class, () -> secretaire.lister(
                new CertificatFiltreRequest(aujourdhui, aujourdhui, null)));
        assertThrows(AccessDeniedException.class, () -> secretaire.rechercherPatients(null));
    }

    @Test
    void unNumeroDejaPrisEstRemplace() {
        base.numerosPris.add("*");              // la première proposition sera « déjà prise »
        CertificatDto c = service.creer(new CertificatCreateRequest(1, null, TypeCertificat.PRESENCE, null, null, null));

        assertEquals(2, base.verificationsDeNumero);
        assertTrue(c.numero().startsWith("CERT-"));
    }

    @Test
    void leMedecinAuteurAnnuleAvecUnMotif() {
        CertificatDto c = service.creer(repos(aujourdhui, 2));

        CertificatDto annule = service.annuler(c.id(), "  Erreur de durée  ");

        assertTrue(annule.annule());
        assertEquals("Erreur de durée", annule.motifAnnulation());
        assertTrue(base.certificats.get(c.id()).estAnnule());
    }

    @Test
    void lAnnulationExigeUnMotifEtNeSeFaitQuUneFois() {
        CertificatDto c = service.creer(repos(aujourdhui, 2));

        assertThrows(ValidationException.class, () -> service.annuler(c.id(), " "));
        assertFalse(base.certificats.get(c.id()).estAnnule());
        service.annuler(c.id(), "Doublon");
        ValidationException e = assertThrows(ValidationException.class, () -> service.annuler(c.id(), "Encore"));
        assertTrue(e.getMessage().contains("déjà annulé"));
        assertThrows(ValidationException.class, () -> service.annuler(404, "Inconnu"));
    }

    @Test
    void unAutreMedecinNePeutPasAnnuler() {
        CertificatDto c = service.creer(repos(aujourdhui, 2));

        assertThrows(AccessDeniedException.class, () -> medecin(DR_BENNANI).annuler(c.id(), "Pas le mien"));
        assertFalse(base.certificats.get(c.id()).estAnnule());
    }

    @Test
    void laListeFiltreParPeriodeEtParTexte() {
        service.creer(repos(aujourdhui, 1));
        service.creer(new CertificatCreateRequest(1, null, TypeCertificat.PRESENCE, null, null, null));

        assertEquals(2, service.lister(new CertificatFiltreRequest(aujourdhui, aujourdhui, null)).size());
        List<CertificatDto> badri = service.lister(new CertificatFiltreRequest(aujourdhui, aujourdhui, "badri"));
        assertEquals(1, badri.size());
        assertEquals("BADRI Youssef", badri.get(0).nomPatient());
        assertEquals(0, service.lister(new CertificatFiltreRequest(aujourdhui.minusDays(10), aujourdhui.minusDays(1),
                null)).size());
        assertThrows(ValidationException.class, () -> service.lister(
                new CertificatFiltreRequest(aujourdhui, aujourdhui.minusDays(1), null)));
    }

    @Test
    void leFormulaireProposeLesPatientsEtLeursConsultations() {
        assertEquals(2, service.rechercherPatients(null).size());
        assertEquals("ALAMI Sara", service.rechercherPatients("ala").get(0).nomComplet());
        assertEquals(1, service.consultationsDuPatient(1).size());
        assertEquals(10L, service.consultationsDuPatient(1).get(0).id());
    }
}
