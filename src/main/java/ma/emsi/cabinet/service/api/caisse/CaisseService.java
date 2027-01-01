package ma.emsi.cabinet.service.api.caisse;

import java.math.BigDecimal;
import java.time.LocalDate;

import ma.emsi.cabinet.dto.response.caisse.JournalCaisseDto;

/** Caisse du cabinet (médecin et secrétaire) : elle se met à jour à chaque paiement encaissé. */
public interface CaisseService {

    /** Journal d'un jour passé ou d'aujourd'hui. */
    JournalCaisseDto journal(LocalDate jour);

    /** Total encaissé aujourd'hui, affiché après chaque encaissement. */
    BigDecimal totalDuJour();
}
