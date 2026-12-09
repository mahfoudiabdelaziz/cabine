package ma.emsi.cabinet.dto.response.patient;

import java.time.LocalDateTime;

/** Informations d'affichage du dossier médical d'un patient. */
public record DossierMedicalDto(
        Long id,
        String numero,
        Long patientId,
        Long medecinCreateurId,
        LocalDateTime dateCreation,
        LocalDateTime dateDerniereMiseAJour
) { }
