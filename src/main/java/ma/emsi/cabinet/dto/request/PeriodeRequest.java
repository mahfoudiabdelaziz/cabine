package ma.emsi.cabinet.dto.request;

import java.time.LocalDate;

/** Période choisie à l'écran : du jour « debut » au jour « fin », les deux inclus. */
public record PeriodeRequest(LocalDate debut, LocalDate fin) {
}
