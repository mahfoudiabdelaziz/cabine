package ma.emsi.cabinet.support;

import java.lang.reflect.Proxy;
import java.sql.Connection;

/**
 * Fausse connexion JDBC pour tester les transactions sans base de données.
 * Elle retient seulement ce que fait {@code JdbcTransactionManager} : début de transaction
 * (autoCommit à false), commit et rollback.
 */
public final class ConnexionEspion {

    private boolean autoCommit = true;
    private boolean transactionOuverte;
    private int commits;
    private int rollbacks;

    public Connection connexion() {
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[] {Connection.class}, (proxy, methode, args) -> switch (methode.getName()) {
                    case "getAutoCommit" -> autoCommit;
                    case "setAutoCommit" -> {
                        autoCommit = (Boolean) args[0];
                        if (!autoCommit) {
                            transactionOuverte = true;
                        }
                        yield null;
                    }
                    case "commit" -> {
                        commits++;
                        yield null;
                    }
                    case "rollback" -> {
                        rollbacks++;
                        yield null;
                    }
                    case "toString" -> "ConnexionEspion";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException("Non prévu dans le test : " + methode.getName());
                });
    }

    public boolean transactionOuverte() {
        return transactionOuverte;
    }

    public int commits() {
        return commits;
    }

    public int rollbacks() {
        return rollbacks;
    }
}
