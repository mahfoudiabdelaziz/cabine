package ma.emsi.cabinet.repository.api.caisse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import ma.emsi.cabinet.model.entity.caisse.Encaissement;

/** Lecture de la caisse : la caisse n'a pas de table, elle se calcule depuis les paiements et les charges. */
public interface CaisseRepository {

    /** Paiements reçus ce jour, dans l'ordre d'encaissement. */
    List<Encaissement> encaissements(LocalDate jour);

    BigDecimal totalEncaisse(LocalDate debut, LocalDate fin);

    BigDecimal totalCharges(LocalDate jour);
}
