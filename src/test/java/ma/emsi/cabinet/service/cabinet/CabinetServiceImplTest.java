package ma.emsi.cabinet.service.cabinet;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.EnumSet;
import java.util.Properties;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import ma.emsi.cabinet.dto.request.cabinet.CabinetRequest;
import ma.emsi.cabinet.dto.response.cabinet.CabinetDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.impl.cabinet.CabinetServiceImpl;
import ma.emsi.cabinet.support.CabinetEnMemoire;
import ma.emsi.cabinet.support.Sessions;

/** Création, configuration et horaires du cabinet, sans base. */
class CabinetServiceImplTest {

    private static final Set<DayOfWeek> SEMAINE = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);
    private final CabinetEnMemoire base = new CabinetEnMemoire();
    private final LocalDate lundi = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));

    private CabinetServiceImpl service(Role role) {
        return new CabinetServiceImpl(base, Sessions.avec(1, role), new Properties());
    }

    private static CabinetRequest fiche(String nom, String telephone, String email, String ice) {
        return new CabinetRequest(nom, "12, avenue Mohammed V", "Rabat", telephone, email, ice,
                LocalTime.of(9, 0), LocalTime.of(18, 0), SEMAINE, 30);
    }

    private static CabinetRequest valide() {
        return fiche("Cabinet Al Amal", "05 37 12 34 56", "", null);
    }

    @Test
    void ladministrateurCreeLeCabinetPuisLeModifie() {
        CabinetServiceImpl admin = service(Role.ADMIN);
        assertTrue(admin.trouver().isEmpty());

        CabinetDto cree = admin.enregistrer(valide());
        assertEquals("Cabinet Al Amal", cree.nom());
        assertNull(cree.email(), "un e-mail vide n'est pas enregistré");

        CabinetDto modifie = admin.enregistrer(fiche("Cabinet Al Amal 2", "0612345678", "contact@alamal.ma",
                "001 234 567 000 089"));
        assertEquals(cree.id(), modifie.id(), "il n'y a qu'un cabinet");
        assertEquals("001234567000089", modifie.ice());
        assertEquals("Cabinet Al Amal 2", admin.trouver().orElseThrow().nom());
    }

    @Test
    void lesAutresRolesLisentMaisNeConfigurentPas() {
        service(Role.ADMIN).enregistrer(valide());
        for (Role role : new Role[] {Role.MEDECIN, Role.SECRETAIRE}) {
            assertEquals("Cabinet Al Amal", service(role).trouver().orElseThrow().nom());
            assertThrows(AccessDeniedException.class, () -> service(role).enregistrer(valide()));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "12", "0437123456", "abcdefghij", "06 12 34 56"})
    void telephoneInvalideRefuse(String telephone) {
        assertThrows(ValidationException.class,
                () -> service(Role.ADMIN).enregistrer(fiche("Cabinet", telephone, null, null)));
        assertNull(base.fiche, "rien n'est enregistré");
    }

    @Test
    void emailIceHorairesEtJoursSontVerifies() {
        CabinetServiceImpl s = service(Role.ADMIN);
        assertThrows(ValidationException.class, () -> s.enregistrer(fiche(" ", "0537123456", null, null)));
        assertThrows(ValidationException.class, () -> s.enregistrer(fiche("Cabinet", "0537123456", "contact@", null)));
        assertThrows(ValidationException.class, () -> s.enregistrer(fiche("Cabinet", "0537123456", null, "12345")));
        CabinetRequest v = valide();
        assertThrows(ValidationException.class, () -> s.enregistrer(new CabinetRequest(v.nom(), v.adresse(), v.ville(),
                v.telephone(), null, null, LocalTime.of(18, 0), LocalTime.of(9, 0), SEMAINE, 30)));
        assertThrows(ValidationException.class, () -> s.enregistrer(new CabinetRequest(v.nom(), v.adresse(), v.ville(),
                v.telephone(), null, null, v.ouverture(), v.fermeture(), Set.of(), 30)));
        assertThrows(ValidationException.class, () -> s.enregistrer(new CabinetRequest(v.nom(), v.adresse(), v.ville(),
                v.telephone(), null, null, v.ouverture(), v.fermeture(), SEMAINE, 7)));
    }

    @Test
    void sansCabinetLesDocumentsUtilisentLaConfigurationEtLagendaEstLibre() {
        Properties p = new Properties();
        p.setProperty("cabinet.nom", "Cabinet du fichier");
        CabinetServiceImpl s = new CabinetServiceImpl(base, Sessions.avec(3, Role.SECRETAIRE), p);
        assertEquals("Cabinet du fichier", s.entete().nom());
        assertEquals("Rabat", s.entete().adresseComplete());
        LocalDateTime nuit = lundi.atTime(3, 0);
        assertDoesNotThrow(() -> s.verifierOuverture(nuit, nuit.plusMinutes(30)));

        service(Role.ADMIN).enregistrer(valide());
        assertEquals("Cabinet Al Amal", s.entete().nom());
        assertEquals("12, avenue Mohammed V, Rabat", s.entete().adresseComplete());
    }

    @Test
    void unRendezVousResteDansLesHorairesDouverture() {
        service(Role.ADMIN).enregistrer(valide());
        CabinetServiceImpl s = service(Role.SECRETAIRE);
        assertDoesNotThrow(() -> s.verifierOuverture(lundi.atTime(9, 0), lundi.atTime(9, 30)));
        assertDoesNotThrow(() -> s.verifierOuverture(lundi.atTime(17, 30), lundi.atTime(18, 0)));

        var tropTot = assertThrows(ValidationException.class,
                () -> s.verifierOuverture(lundi.atTime(8, 45), lundi.atTime(9, 15)));
        assertEquals("Le cabinet est ouvert de 09:00 à 18:00.", tropTot.getMessage());
        assertThrows(ValidationException.class, () -> s.verifierOuverture(lundi.atTime(17, 45), lundi.atTime(18, 15)));

        LocalDate dimanche = lundi.plusDays(6);
        var ferme = assertThrows(ValidationException.class,
                () -> s.verifierOuverture(dimanche.atTime(10, 0), dimanche.atTime(10, 30)));
        assertEquals("Le cabinet est fermé le dimanche.", ferme.getMessage());
    }
}
