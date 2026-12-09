package ma.emsi.cabinet.repository.api.facturation;

import java.util.List;
import java.util.Optional;
import ma.emsi.cabinet.model.entity.facturation.Facture;
import ma.emsi.cabinet.model.entity.facturation.StatutFacture;

/** Persistance des factures et de leurs lignes. Le montant payé est calculé à partir des paiements. */
public interface FactureRepository {

    /** Enregistre la facture et ses lignes, puis renseigne les identifiants générés. */
    void save(Facture facture);

    Optional<Facture> findById(long id);

    /** Toutes les factures, les plus récentes d'abord. */
    List<Facture> findAll();

    boolean existsByConsultation(long idConsultation);

    /**
     * Verrouille la facture jusqu'à la fin de la transaction (deux encaissements simultanés ne peuvent pas
     * dépasser le reste dû). Retourne false si la facture n'existe pas.
     */
    boolean verrouiller(long id);

    void updateStatut(long id, StatutFacture statut);

    void deleteById(long id);
}
