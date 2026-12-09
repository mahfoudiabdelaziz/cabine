package ma.emsi.cabinet.dto.response.consultation;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Rendez-vous du patient, patient arrivé, pas encore lié à une consultation (module Rendez-vous). */
public record RdvOptionDto(Long id, LocalDateTime debut, String statut) {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Override
    public String toString() {
        return "RDV du " + debut.format(FORMAT) + " (" + statut + ")";
    }
}
