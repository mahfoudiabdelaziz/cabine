package ma.emsi.cabinet.repository.api.notification;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Lecture seule des autres modules (rendez-vous, dossiers, factures), uniquement pour écrire le texte des
 * notifications et trouver leur destinataire.
 */
public interface ParcoursRepository {

    /** Rendez-vous d'un patient avec un médecin. */
    record Passage(long idRdv, String patient, long idMedecin, String medecin, LocalDateTime debut) {
    }

    Optional<Passage> passage(long idRdv);

    Optional<String> patientDuDossier(long idDossier);

    /** Médecin qui a réalisé la consultation facturée. */
    Optional<Long> medecinDeLaFacture(long idFacture);
}
