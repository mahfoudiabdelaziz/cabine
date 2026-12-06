package ma.emsi.cabinet.config;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;

import ma.emsi.cabinet.exception.RepositoryException;

/**
 * Regroupe plusieurs opérations de repositories dans une transaction « tout ou rien ».
 * Exemple (futur module Facturation) : enregistrer un paiement ET mettre à jour le reste à payer.
 *
 * <pre>
 * transactionManager.executer(() -> {
 *     paiementRepository.save(paiement);
 *     factureRepository.update(facture);
 *     return paiement;
 * });
 * </pre>
 * Si une exception est levée, tout est annulé (rollback) ; sinon tout est validé (commit).
 */
public class TransactionManager {

    // (non final : les tests unitaires la remplacent par une version sans base)

    private final DbConnection db;

    public TransactionManager(DbConnection db) {
        this.db = db;
    }

    public <T> T executer(Supplier<T> travail) {
        if (db.transactionEnCours()) {        // transaction déjà ouverte : on y participe
            return travail.get();
        }
        Connection c;
        try {
            c = db.ouvrirPourTransaction();
            c.setAutoCommit(false);
        } catch (SQLException e) {
            throw new RepositoryException("Ouverture de la transaction impossible", e);
        }
        db.attacherTransaction(c);
        try {
            T resultat = travail.get();
            c.commit();
            return resultat;
        } catch (RuntimeException e) {
            annuler(c);
            throw e;
        } catch (SQLException e) {
            annuler(c);
            throw new RepositoryException("Validation de la transaction impossible", e);
        } finally {
            db.detacherTransaction();
            try {
                c.close();
            } catch (SQLException ignoree) {
                // la connexion est perdue de toute façon
            }
        }
    }

    private static void annuler(Connection c) {
        try {
            c.rollback();
        } catch (SQLException ignoree) {
            // l'erreur d'origine est plus utile que celle du rollback
        }
    }
}
