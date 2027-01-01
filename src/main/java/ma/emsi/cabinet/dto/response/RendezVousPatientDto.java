package ma.emsi.cabinet.dto.response;

import java.time.LocalDateTime;

/** Ligne du dossier patient. Le médecin est celui du rendez-vous, même pour un ancien compte. */
public record RendezVousPatientDto(LocalDateTime debut, LocalDateTime fin, String medecin,
                                   String motif, String statut) {
}
