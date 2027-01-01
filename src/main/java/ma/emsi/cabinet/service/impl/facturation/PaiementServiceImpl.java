package ma.emsi.cabinet.service.impl.facturation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import ma.emsi.cabinet.config.TransactionManager;
import ma.emsi.cabinet.dto.request.facturation.PaiementRequest;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.dto.response.facturation.PaiementDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.facturation.Facture;
import ma.emsi.cabinet.model.entity.facturation.Paiement;
import ma.emsi.cabinet.model.entity.facturation.StatutFacture;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.facturation.FactureRepository;
import ma.emsi.cabinet.repository.api.facturation.PaiementRepository;
import ma.emsi.cabinet.service.api.facturation.PaiementService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;

/**
 * Règles des encaissements :
 * <ul>
 *   <li>montant strictement positif, au centime près, et mode de paiement obligatoire ;</li>
 *   <li>l'encaissement ne dépasse jamais le reste dû (la facture est verrouillée pendant la transaction) ;</li>
 *   <li>le statut de la facture suit le montant payé : NON_PAYEE → PARTIELLE (acompte) → PAYEE.</li>
 * </ul>
 */
public class PaiementServiceImpl implements PaiementService {

    private final PaiementRepository paiements;
    private final FactureRepository factures;
    private final SessionService session;
    private final TransactionManager transactions;

    public PaiementServiceImpl(PaiementRepository paiements, FactureRepository factures, SessionService session,
                               TransactionManager transactions) {
        this.paiements = paiements;
        this.factures = factures;
        this.session = session;
        this.transactions = transactions;
    }

    @Override
    public FactureDetailsDto encaisser(PaiementRequest r) {
        autoriser();
        if (r == null || r.idFacture() <= 0) {
            throw new ValidationException("Choisissez la facture à régler.");
        }
        if (r.montant() == null || r.montant().signum() <= 0) {
            throw new ValidationException("Le montant doit être supérieur à 0.");
        }
        if (r.montant().stripTrailingZeros().scale() > 2) {
            throw new ValidationException("Le montant se saisit au centime près (2 décimales au plus).");
        }
        if (r.mode() == null) {
            throw new ValidationException("Choisissez le mode de paiement.");
        }
        return transactions.executer(() -> {
            if (!factures.verrouiller(r.idFacture())) {
                throw new ValidationException("Facture introuvable.");
            }
            Facture facture = factures.findById(r.idFacture()).orElseThrow();
            BigDecimal dejaPaye = paiements.totalPaye(r.idFacture());
            BigDecimal reste = facture.getMontantTotal().subtract(dejaPaye);
            if (reste.signum() <= 0) {
                throw new ValidationException("Cette facture est déjà entièrement payée.");
            }
            if (r.montant().compareTo(reste) > 0) {
                throw new ValidationException("Le montant (" + r.montant().toPlainString()
                        + " DH) dépasse le reste dû (" + reste.toPlainString() + " DH).");
            }
            paiements.save(new Paiement(r.idFacture(), LocalDate.now(), r.montant(), r.mode()));
            BigDecimal nouveauPaye = dejaPaye.add(r.montant());
            StatutFacture statut = StatutFacture.pour(facture.getMontantTotal(), nouveauPaye);
            factures.updateStatut(r.idFacture(), statut);
            facture.setMontantPaye(nouveauPaye);
            facture.setStatut(statut);
            return FacturationMapper.versDto(facture, paiements.findByFacture(r.idFacture()));
        });
    }

    @Override
    public List<PaiementDto> paiementsDeLaFacture(long idFacture) {
        autoriser();
        return paiements.findByFacture(idFacture).stream().map(FacturationMapper::versDto).toList();
    }

    private void autoriser() {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
    }
}
