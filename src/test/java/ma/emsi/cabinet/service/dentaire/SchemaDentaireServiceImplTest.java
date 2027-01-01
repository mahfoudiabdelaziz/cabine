package ma.emsi.cabinet.service.dentaire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import ma.emsi.cabinet.config.TransactionManager;
import ma.emsi.cabinet.dto.request.dentaire.EtatDentRequest;
import ma.emsi.cabinet.dto.request.dentaire.EtatFaceRequest;
import ma.emsi.cabinet.dto.response.dentaire.ActeDentDto;
import ma.emsi.cabinet.dto.response.dentaire.DentDto;
import ma.emsi.cabinet.dto.response.dentaire.FaceDto;
import ma.emsi.cabinet.dto.response.dentaire.PatientDentaireDto;
import ma.emsi.cabinet.dto.response.dentaire.SchemaDentaireDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.EtatFace;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.impl.dentaire.SchemaDentaireServiceImpl;
import ma.emsi.cabinet.support.Sessions;

class SchemaDentaireServiceImplTest {

    private static final long DR_ALAMI = 2;

    private SchemaEnMemoire base;
    private TransactionsComptees transactions;
    private SchemaDentaireServiceImpl service;

    /** Exécute le travail directement et compte les transactions ouvertes. */
    static final class TransactionsComptees extends TransactionManager {
        int ouvertes;

        TransactionsComptees() {
            super(null);
        }

        @Override
        public <T> T executer(Supplier<T> travail) {
            ouvertes++;
            return travail.get();
        }
    }

    @BeforeEach
    void preparer() {
        base = new SchemaEnMemoire();
        transactions = new TransactionsComptees();
        service = avec(Role.MEDECIN);
    }

    private SchemaDentaireServiceImpl avec(Role role) {
        return new SchemaDentaireServiceImpl(base, base, Sessions.avec(DR_ALAMI, role), transactions);
    }

    private DentDto noter(int dent, Face face, EtatFace etat) {
        return service.changerEtatFace(new EtatFaceRequest(1, dent, face, etat, null));
    }

    @Test
    void unPatientJamaisNoteATrenteDeuxDentsPresentesEtSaines() {
        SchemaDentaireDto s = service.schema(2);

        assertEquals("BADRI Youssef", s.patient().nomComplet());
        assertEquals(32, s.dents().size());
        assertEquals(18, s.dents().get(0).numero());
        assertEquals(48, s.dents().get(16).numero());
        assertEquals(32, s.nombreDeDents(EtatDent.PRESENTE));
        assertEquals(32 * 5, s.nombreDeFaces(EtatFace.SAINE));
        assertNull(s.dent(36).majLe());
    }

    @Test
    void laConsultationOuvreLeSchemaParLeDossierDuPatient() {
        assertEquals("ALAMI Sara", service.schemaDuDossier(1).patient().nomComplet());
        assertThrows(ValidationException.class, () -> service.schemaDuDossier(99));
        assertThrows(AccessDeniedException.class, () -> avec(Role.SECRETAIRE).schemaDuDossier(1));
    }

    @Test
    void leSchemaCompteLesActesRealisesSurChaqueDent() {
        SchemaDentaireDto s = service.schema(1);

        assertEquals(2, s.dent(36).nombreActes());
        assertEquals(1, s.dent(11).nombreActes());
        assertEquals(0, s.dent(46).nombreActes());
    }

    @Test
    void unConstatEstDateEtSigneParLeMedecinConnecte() {
        LocalDateTime avant = LocalDateTime.now().withNano(0);
        DentDto d = service.changerEtatFace(new EtatFaceRequest(1, 16, Face.LINGUALE, EtatFace.CARIE, "  Carie profonde "));

        FaceDto f = d.face(Face.LINGUALE);
        assertEquals(EtatFace.CARIE, f.etat());
        assertEquals("Palatine", f.libelle());
        assertEquals("P", f.code());
        assertEquals("Carie profonde", f.remarque());
        assertEquals("Test MEDECIN", f.medecin());
        assertTrue(!f.constateLe().isBefore(avant));
        assertEquals(DR_ALAMI, base.faces.values().iterator().next().idMedecin());
        assertEquals(EtatFace.SAINE, d.face(Face.OCCLUSALE).etat());
        assertTrue(d.aDesLesions());
    }

    @Test
    void unNouveauConstatRemplaceLePrecedentSurLaMemeFace() {
        noter(36, Face.OCCLUSALE, EtatFace.CARIE);
        DentDto d = noter(36, Face.OCCLUSALE, EtatFace.OBTURATION);

        assertEquals(EtatFace.OBTURATION, d.face(Face.OCCLUSALE).etat());
        assertEquals(1, base.faces.size());
    }

    @Test
    void uneDentMarqueeAbsentePerdSesConstatsDansUneSeuleTransaction() {
        noter(46, Face.MESIALE, EtatFace.CARIE);
        noter(46, Face.OCCLUSALE, EtatFace.CARIE);
        noter(47, Face.OCCLUSALE, EtatFace.CARIE);

        DentDto d = service.changerEtatDent(new EtatDentRequest(1, 46, EtatDent.ABSENTE, "Extraction."));

        assertEquals(EtatDent.ABSENTE, d.etat());
        assertEquals("Extraction.", d.remarque());
        assertNotNull(d.majLe());
        assertTrue(d.faces().stream().allMatch(f -> f.etat() == EtatFace.SAINE));
        assertEquals(1, base.faces.size(), "la 47 garde son constat");
        assertEquals(1, transactions.ouvertes);
    }

    @Test
    void uneCouronneGardeSesConstatsDeFaces() {
        noter(21, Face.VESTIBULAIRE, EtatFace.FRACTURE);

        DentDto d = service.changerEtatDent(new EtatDentRequest(1, 21, EtatDent.COURONNE, null));

        assertEquals(EtatDent.COURONNE, d.etat());
        assertEquals(EtatFace.FRACTURE, d.face(Face.VESTIBULAIRE).etat());
    }

    @Test
    void onNePeutPasNoterUneFaceSurUneDentAbsente() {
        service.changerEtatDent(new EtatDentRequest(1, 18, EtatDent.ABSENTE, null));

        ValidationException e = assertThrows(ValidationException.class,
                () -> noter(18, Face.OCCLUSALE, EtatFace.CARIE));
        assertTrue(e.getMessage().contains("18"), e.getMessage());
        assertTrue(base.faces.isEmpty());
    }

    @Test
    void uneDentAbsenteRemiseEnPlaceAccepteDeNouveauDesConstats() {
        service.changerEtatDent(new EtatDentRequest(1, 26, EtatDent.ABSENTE, null));
        service.changerEtatDent(new EtatDentRequest(1, 26, EtatDent.IMPLANT, "Implant posé."));

        DentDto d = noter(26, Face.OCCLUSALE, EtatFace.A_SURVEILLER);

        assertEquals(EtatDent.IMPLANT, d.etat());
        assertEquals(EtatFace.A_SURVEILLER, d.face(Face.OCCLUSALE).etat());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 10, 19, 20, 39, 49, 55, 99})
    void unNumeroDeDentHorsFdiEstRefuse(int dent) {
        assertThrows(ValidationException.class, () -> noter(dent, Face.OCCLUSALE, EtatFace.CARIE));
        assertThrows(ValidationException.class,
                () -> service.changerEtatDent(new EtatDentRequest(1, dent, EtatDent.ABSENTE, null)));
        assertThrows(ValidationException.class, () -> service.historique(1, dent));
    }

    @Test
    void lesChampsObligatoiresSontVerifies() {
        assertThrows(ValidationException.class, () -> service.changerEtatFace(null));
        assertThrows(ValidationException.class, () -> noter(36, null, EtatFace.CARIE));
        assertThrows(ValidationException.class, () -> noter(36, Face.OCCLUSALE, null));
        assertThrows(ValidationException.class,
                () -> service.changerEtatDent(new EtatDentRequest(1, 36, null, null)));
        assertTrue(base.faces.isEmpty());
        assertTrue(base.dents.isEmpty());
    }

    @Test
    void unPatientInexistantEstRefuse() {
        assertThrows(ValidationException.class, () -> service.schema(99));
        assertThrows(ValidationException.class,
                () -> service.changerEtatFace(new EtatFaceRequest(99, 36, Face.OCCLUSALE, EtatFace.CARIE, null)));
    }

    @Test
    void laRemarqueEstLimiteeA255Caracteres() {
        String longue = "x".repeat(SchemaDentaireServiceImpl.REMARQUE_MAX + 1);
        assertThrows(ValidationException.class,
                () -> service.changerEtatFace(new EtatFaceRequest(1, 36, Face.OCCLUSALE, EtatFace.CARIE, longue)));

        DentDto d = service.changerEtatFace(new EtatFaceRequest(1, 36, Face.OCCLUSALE, EtatFace.CARIE, "   "));
        assertNull(d.face(Face.OCCLUSALE).remarque());
    }

    @ParameterizedTest
    @ValueSource(strings = {"SECRETAIRE", "ADMIN"})
    void leSchemaDentaireEstReserveAuMedecin(String role) {
        SchemaDentaireServiceImpl autre = avec(Role.valueOf(role));

        assertThrows(AccessDeniedException.class, () -> autre.schema(1));
        assertThrows(AccessDeniedException.class, () -> autre.rechercherPatients("A"));
        assertThrows(AccessDeniedException.class, () -> autre.historique(1, 36));
        assertThrows(AccessDeniedException.class,
                () -> autre.changerEtatFace(new EtatFaceRequest(1, 36, Face.OCCLUSALE, EtatFace.CARIE, null)));
        assertThrows(AccessDeniedException.class,
                () -> autre.changerEtatDent(new EtatDentRequest(1, 36, EtatDent.ABSENTE, null)));
        assertTrue(base.faces.isEmpty());
    }

    @Test
    void lHistoriqueNeGardeQueLesActesDeLaDentDuPlusRecentAuPlusAncien() {
        List<ActeDentDto> h = service.historique(1, 36);

        assertEquals(2, h.size());
        assertEquals("Obturation composite", h.get(0).libelle());
        assertEquals("Radiographie rétro-alvéolaire", h.get(1).libelle());
        assertTrue(service.historique(1, 46).isEmpty());
    }

    @Test
    void laRechercheDonneLeNomCompletEtLAge() {
        List<PatientDentaireDto> trouves = service.rechercherPatients("  sara ");

        assertEquals(1, trouves.size());
        assertEquals("ALAMI Sara", trouves.get(0).nomComplet());
        assertEquals(30, trouves.get(0).age());
        assertNull(service.rechercherPatients("Badri").get(0).age());
    }
}
