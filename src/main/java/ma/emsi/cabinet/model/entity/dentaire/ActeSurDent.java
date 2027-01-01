package ma.emsi.cabinet.model.entity.dentaire;

import java.time.LocalDateTime;

/** Acte réalisé sur une dent pendant une consultation (lecture seule du module Consultations de Marouan). */
public record ActeSurDent(int dent, LocalDateTime date, String libelle, int quantite, String nomMedecin,
                          String statutConsultation) {
}
