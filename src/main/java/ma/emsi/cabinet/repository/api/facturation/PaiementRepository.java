package ma.emsi.cabinet.repository.api.facturation;

import java.math.BigDecimal;
import java.util.List;
import ma.emsi.cabinet.model.entity.facturation.Paiement;

/** Persistance des paiements. */
public interface PaiementRepository {

    void save(Paiement paiement);

    List<Paiement> findByFacture(long idFacture);

    /** Somme des paiements d'une facture (0 s'il n'y en a aucun). */
    BigDecimal totalPaye(long idFacture);
}
