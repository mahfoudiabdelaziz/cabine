package ma.emsi.cabinet.dto.response;

import java.time.LocalDateTime;

public record RendezVousDTO(
        long idRdv,
        long idPatient,
        long idMedecin,
        LocalDateTime debut,
        LocalDateTime fin,
        String motif,
        String statut,
        LocalDateTime heureArrivee
) {
}
