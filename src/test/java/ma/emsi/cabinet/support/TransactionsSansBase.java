package ma.emsi.cabinet.support;

import java.util.function.Supplier;

import ma.emsi.cabinet.config.TransactionManager;

/** TransactionManager de test : exécute directement le travail, sans connexion MySQL. */
public class TransactionsSansBase extends TransactionManager {

    public TransactionsSansBase() {
        super(null);
    }

    @Override
    public <T> T executer(Supplier<T> travail) {
        return travail.get();
    }
}
