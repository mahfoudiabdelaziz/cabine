package ma.emsi.cabinet.dto.response.caisse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import ma.emsi.cabinet.model.entity.facturation.ModePaiement;

/**
 * Caisse d'une journée.
 * @param parMode    total encaissé pour chaque mode de paiement (0 si aucun)
 * @param total      total encaissé ce jour
 * @param totalMois  total encaissé depuis le premier jour du même mois, jusqu'à ce jour
 * @param depenses   charges du jour ; null pour la secrétaire, qui n'a pas accès aux charges
 */
public record JournalCaisseDto(LocalDate jour, List<Ligne> lignes, Map<ModePaiement, BigDecimal> parMode,
                               BigDecimal total, BigDecimal totalMois, BigDecimal depenses) {

    public record Ligne(LocalTime heure, String numeroFacture, String nomPatient, ModePaiement mode, BigDecimal montant) {
    }

    /** Encaissements moins dépenses du jour, ou null si les dépenses ne sont pas visibles. */
    public BigDecimal solde() {
        return depenses == null ? null : total.subtract(depenses);
    }
}
