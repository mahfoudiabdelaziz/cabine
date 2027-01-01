package ma.emsi.cabinet.service.rappel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import ma.emsi.cabinet.dto.request.rappel.EnvoiRappelRequest;
import ma.emsi.cabinet.dto.response.rappel.ApercuMessageDto;
import ma.emsi.cabinet.dto.response.rappel.RappelDto;
import ma.emsi.cabinet.dto.response.rappel.RendezVousRappelDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.rappel.Canal;
import ma.emsi.cabinet.model.entity.rappel.StatutRappel;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.impl.cabinet.CabinetServiceImpl;
import ma.emsi.cabinet.service.impl.rappel.ModeleMessage;
import ma.emsi.cabinet.service.impl.rappel.RappelServiceImpl;
import ma.emsi.cabinet.support.CabinetEnMemoire;
import ma.emsi.cabinet.support.Sessions;

class RappelServiceImplTest {

    private static final long SARA = 3;

    private RappelsEnMemoire base;
    private RappelServiceImpl service;
    private final LocalDateTime demain9h = LocalDate.now().plusDays(1).atTime(9, 0);

    @BeforeEach
    void preparer() {
        base = new RappelsEnMemoire();
        base.ajouter(1, demain9h, "PLANIFIE", "06 11 00 00 05");
        base.ajouter(2, demain9h.plusHours(1), "CONFIRME", "0537000000");      // fixe
        base.ajouter(3, demain9h.plusHours(2), "ANNULE", "0611000007");
        base.ajouter(4, LocalDateTime.now().minusHours(1), "PLANIFIE", "0611000008");   // déjà passé
        service = avec(Role.SECRETAIRE, new Properties());
    }

    private RappelServiceImpl avec(Role role, Properties p) {
        return new RappelServiceImpl(base, base, base, Sessions.avec(SARA, role),
                new CabinetServiceImpl(new CabinetEnMemoire(), Sessions.avec(SARA, role), p), p);
    }

    private RappelDto envoyer(long rdv, Canal canal) {
        return service.envoyer(new EnvoiRappelRequest(rdv, canal, null, false));
    }

    @Test
    void parDefautLaListeEstCelleDeDemainSansLesAnnules() {
        List<RendezVousRappelDto> liste = service.aRappeler(null);

        assertEquals(2, liste.size());
        assertEquals("Sara Alami", liste.get(0).patient());
        assertTrue(liste.get(0).portableValide());
        assertFalse(liste.get(1).portableValide(), "un fixe ne reçoit ni SMS ni WhatsApp");
        assertNull(liste.get(0).dernierRappel());
    }

    @Test
    void laDateDoitEtreEntreAujourdhuiEtDeuxSemaines() {
        assertThrows(ValidationException.class, () -> service.aRappeler(LocalDate.now().minusDays(1)));
        assertThrows(ValidationException.class,
                () -> service.aRappeler(LocalDate.now().plusDays(RappelServiceImpl.JOURS_MAX + 1)));
        service.aRappeler(LocalDate.now());
    }

    @Test
    void unSmsEstEnvoyeAuFournisseurEtTrace() {
        RappelDto r = envoyer(1, Canal.SMS);

        assertEquals(StatutRappel.ENVOYE, r.statut());
        assertEquals("+212611000005", r.telephone());
        assertNull(r.lienWhatsApp());
        assertEquals("TEST-1", r.detail());
        assertEquals(1, base.smsEnvoyes.size());
        assertTrue(base.smsEnvoyes.get(0).startsWith("+212611000005 : Bonjour Sara Alami"), base.smsEnvoyes.get(0));
        assertEquals(SARA, base.rappels.get(0).idUtilisateur());
        assertTrue(r.message().contains("09h00"), r.message());
        assertTrue(r.message().contains("Dr Youssef Alami"), r.message());
    }

    @Test
    void whatsAppPrepareUnLienWaMeSansPasserParLeFournisseurSms() {
        RappelDto r = envoyer(1, Canal.WHATSAPP);

        assertEquals(StatutRappel.OUVERT, r.statut());
        assertTrue(r.lienWhatsApp().startsWith("https://wa.me/212611000005?text=Bonjour%20Sara%20Alami"),
                r.lienWhatsApp());
        assertFalse(r.lienWhatsApp().contains("+"), "les espaces sont codés %20, pas +");
        assertTrue(base.smsEnvoyes.isEmpty());
        assertEquals(1, base.rappels.size());
    }

    @Test
    void unPatientDejaRappeleNeLEstPasUneDeuxiemeFoisSansLeDemander() {
        envoyer(1, Canal.SMS);

        ValidationException e = assertThrows(ValidationException.class, () -> envoyer(1, Canal.WHATSAPP));
        assertTrue(e.getMessage().contains("déjà été rappelé"), e.getMessage());

        RappelDto encore = service.envoyer(new EnvoiRappelRequest(1, Canal.WHATSAPP, null, true));
        assertEquals(StatutRappel.OUVERT, encore.statut());
        assertEquals(2, base.rappels.size());
    }

    @Test
    void unEchecDuFournisseurEstTraceEtPermetDeReessayer() {
        base.fournisseurEnPanne = true;
        RappelDto r = envoyer(1, Canal.SMS);

        assertEquals(StatutRappel.ECHEC, r.statut());
        assertEquals("Crédit SMS épuisé", r.detail());
        base.fournisseurEnPanne = false;
        assertEquals(StatutRappel.ENVOYE, envoyer(1, Canal.SMS).statut(), "un échec ne compte pas comme rappel fait");
        assertEquals(2, base.rappels.size());
    }

    @Test
    void unNumeroFixeEstRefuseAvecUneExplication() {
        ValidationException e = assertThrows(ValidationException.class, () -> envoyer(2, Canal.SMS));
        assertTrue(e.getMessage().contains("portable"), e.getMessage());
        assertTrue(base.rappels.isEmpty());
    }

    @Test
    void unRendezVousAnnuleOuPasseNEstPasRappele() {
        assertThrows(ValidationException.class, () -> envoyer(3, Canal.SMS));
        assertThrows(ValidationException.class, () -> envoyer(4, Canal.SMS));
        assertThrows(ValidationException.class, () -> envoyer(99, Canal.SMS));
        assertTrue(base.rappels.isEmpty());
    }

    @Test
    void leCanalEstObligatoire() {
        assertThrows(ValidationException.class, () -> envoyer(1, null));
        assertThrows(ValidationException.class, () -> service.envoyer(null));
    }

    @Test
    void uneVariableInconnueEstRefuseeAvantToutEnvoi() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.envoyer(new EnvoiRappelRequest(1, Canal.SMS, "Bonjour {patiant}", false)));
        assertTrue(e.getMessage().contains("{patiant}"), e.getMessage());
        assertTrue(base.smsEnvoyes.isEmpty());
    }

    @Test
    void unMessageTropLongEstRefuse() {
        String modele = "{patient} " + "x".repeat(RappelServiceImpl.MESSAGE_MAX);
        assertThrows(ValidationException.class, () -> service.envoyer(new EnvoiRappelRequest(1, Canal.SMS, modele, false)));
    }

    @Test
    void lApercuDonneLeTexteSaLongueurEtLeNombreDeSms() {
        ApercuMessageDto a = service.apercu(1, "Rappel : {date} à {heure}, {cabinet}.");

        assertTrue(a.texte().startsWith("Rappel : "), a.texte());
        assertTrue(a.texte().endsWith("09h00, Cabinet dentaire DentalSoft."), a.texte());
        assertEquals(a.texte().length(), a.caracteres());
        assertEquals(1, a.sms());
        assertTrue(base.rappels.isEmpty(), "un aperçu n'envoie rien");
    }

    @Test
    void leNomDuCabinetEtLeModeleViennentDeLaConfiguration() {
        Properties p = new Properties();
        p.setProperty("cabinet.nom", "Cabinet Dr Alami");
        p.setProperty("rappel.modele", "{cabinet} : RDV {heure}");
        RappelServiceImpl configure = avec(Role.SECRETAIRE, p);

        assertEquals("{cabinet} : RDV {heure}", configure.modeleParDefaut());
        assertEquals("Cabinet Dr Alami : RDV 09h00", configure.apercu(1, null).texte());
    }

    @Test
    void leNombreDeSmsSuitLaLongueur() {
        assertEquals(1, ModeleMessage.nombreDeSms("x".repeat(160)));
        assertEquals(2, ModeleMessage.nombreDeSms("x".repeat(161)));
        assertEquals(2, ModeleMessage.nombreDeSms("x".repeat(306)));
        assertEquals(3, ModeleMessage.nombreDeSms("x".repeat(307)));
    }

    @Test
    void leMedecinPeutAussiRappeler() {
        RappelServiceImpl medecin = avec(Role.MEDECIN, new Properties());
        assertEquals(StatutRappel.ENVOYE, medecin.envoyer(new EnvoiRappelRequest(1, Canal.SMS, null, false)).statut());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN"})
    void lAdministrateurNEnvoiePasDeRappels(String role) {
        RappelServiceImpl admin = avec(Role.valueOf(role), new Properties());
        assertThrows(AccessDeniedException.class, () -> admin.aRappeler(null));
        assertThrows(AccessDeniedException.class, () -> admin.envoyer(new EnvoiRappelRequest(1, Canal.SMS, null, false)));
        assertTrue(base.rappels.isEmpty());
    }
}
