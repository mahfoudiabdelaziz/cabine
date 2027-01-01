package ma.emsi.cabinet.view.agenda;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreneauAgendaTest {
    private final LocalDate six = LocalDate.of(2027, 1, 6);
    private final LocalDate sept = six.plusDays(1);
    private final LocalDateTime avant = six.minusDays(1).atTime(17, 30);

    @Test void moisPuisAutreJour() {
        var premier = CreneauAgenda.choisir(six, null, null, avant);
        assertEquals(six.atTime(9, 0), premier.debut());
        var suivant = CreneauAgenda.choisir(sept, null, premier, avant);
        assertEquals(sept.atTime(9, 0), suivant.debut());
        assertEquals(sept.atTime(9, 30), suivant.fin());
    }

    @Test void changementDeJourConserveHeureEtDureeSaisies() {
        var saisie = CreneauAgenda.lire("06/01/2027 14:10", "06/01/2027 14:55");
        var choix = CreneauAgenda.choisir(sept, null, saisie, avant);
        assertEquals(sept.atTime(14, 10), choix.debut());
        assertEquals(sept.atTime(14, 55), choix.fin());
    }

    @Test void clicHoraireConserveLaDureeEtArronditAuQuartHeureInferieur() {
        var saisie = CreneauAgenda.lire("06/01/2027 11:00", "06/01/2027 11:45");
        var choix = CreneauAgenda.choisir(sept, LocalTime.of(16, 37, 48), saisie, avant);
        assertEquals(sept.atTime(16, 30), choix.debut());
        assertEquals(sept.atTime(17, 15), choix.fin());
    }

    @Test void clicsSuccessifsNeCumulentPasLaDuree() {
        var choix = CreneauAgenda.choisir(six, LocalTime.of(10, 14), null, avant);
        assertEquals(six.atTime(10, 0), choix.debut());
        var autre = CreneauAgenda.choisir(sept, LocalTime.of(11, 30), choix, avant);
        var repete = CreneauAgenda.choisir(sept, LocalTime.of(11, 30), autre, avant);
        assertEquals(autre, repete);
        assertEquals(sept.atTime(12, 0), repete.fin());
    }

    @Test void passageDeMinuitEtChangementDAnnee() {
        var saisie = CreneauAgenda.lire("06/01/2027 23:45", "07/01/2027 00:30");
        var choix = CreneauAgenda.choisir(LocalDate.of(2027, 12, 31), null, saisie, avant);
        assertEquals("31/12/2027 23:45", choix.debut().format(CreneauAgenda.FORMAT));
        assertEquals("01/01/2028 00:30", choix.fin().format(CreneauAgenda.FORMAT));
    }

    @Test void aujourdHuiNeProposePasUneHeurePassee() {
        var choix = CreneauAgenda.choisir(six, null, null, six.atTime(13, 19));
        assertEquals(six.atTime(13, 30), choix.debut());
        assertThrows(IllegalArgumentException.class,
                () -> CreneauAgenda.choisir(six, null, null, six.atTime(23, 50)));
    }

    @Test void datePasseeRefuseeSansModifierLaSaisie() {
        var choix = CreneauAgenda.choisir(sept, LocalTime.of(10, 0), null, avant);
        assertThrows(IllegalArgumentException.class,
                () -> CreneauAgenda.choisir(six, null, choix, six.atTime(10, 1)));
        assertThrows(IllegalArgumentException.class,
                () -> CreneauAgenda.choisir(six, LocalTime.of(10, 12), choix, six.atTime(10, 5)));
        assertEquals(sept.atTime(10, 0), choix.debut());
    }

    @Test void refuserLesDatesInvalidesEtLesDureesNonPositives() {
        assertThrows(IllegalArgumentException.class,
                () -> CreneauAgenda.lire("31/02/2027 12:30", "01/03/2027 13:00"));
        assertThrows(IllegalArgumentException.class,
                () -> CreneauAgenda.lire("06/01/2027 11:00", "06/01/2027 11:00"));
        assertThrows(IllegalArgumentException.class,
                () -> CreneauAgenda.lire("06/01/2027 11:00", "06/01/2027 10:00"));
    }

    @Test
    void leNouveauRendezVousRespecteLesHorairesDuCabinet() {
        var semaine = java.util.EnumSet.range(java.time.DayOfWeek.MONDAY, java.time.DayOfWeek.FRIDAY);
        var cabinet = new CreneauAgenda.Reglages(LocalTime.of(9, 0), LocalTime.of(18, 0), semaine, java.time.Duration.ofMinutes(45));
        LocalDate vendredi = LocalDate.of(2027, 1, 8);

        var matin = CreneauAgenda.proposer(vendredi, vendredi.atTime(9, 40), cabinet);
        assertEquals(vendredi.atTime(10, 0), matin.debut());
        assertEquals(vendredi.atTime(10, 45), matin.fin(), "durée choisie par l'administrateur");

        var avantLouverture = CreneauAgenda.proposer(vendredi, vendredi.atTime(6, 10), cabinet);
        assertEquals(vendredi.atTime(9, 0), avantLouverture.debut());

        var leSoir = CreneauAgenda.proposer(vendredi, vendredi.atTime(17, 5), cabinet);
        assertEquals(vendredi.plusDays(3).atTime(9, 0), leSoir.debut(), "fermé le week-end : lundi à l'ouverture");

        var samediAffiche = CreneauAgenda.proposer(vendredi.plusDays(1), vendredi.atTime(10, 0), cabinet);
        assertEquals(vendredi.plusDays(3).atTime(9, 0), samediAffiche.debut());
        assertEquals(LocalTime.of(23, 0), CreneauAgenda.proposer(null, vendredi.atTime(22, 15),
                CreneauAgenda.Reglages.PAR_DEFAUT).debut().toLocalTime(), "sans cabinet configuré : pas de limite");
    }
}
