package ma.emsi.cabinet.dto.response;

import java.time.LocalDateTime;

/** Une ligne de la liste des rendez-vous ou de la file d'attente du tableau de bord. */
public record RendezVousLigneDto(long id, long patientId, String patient, LocalDateTime heure, String statut) {
}
