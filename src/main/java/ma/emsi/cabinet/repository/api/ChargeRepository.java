package ma.emsi.cabinet.repository.api;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import ma.emsi.cabinet.model.entity.Charge;

/**
 * Accès à la table charge (module d'Aya).
 * Pas de modification ni de suppression : seules la création et la consultation sont demandées (BF-32).
 */
public interface ChargeRepository {

    void save(Charge charge);

    /** Charges dont la date est dans [debutInclus, finExclue[, les plus récentes d'abord. */
    List<Charge> findByPeriode(LocalDateTime debutInclus, LocalDateTime finExclue);

    BigDecimal total(LocalDateTime debutInclus, LocalDateTime finExclue);
}
