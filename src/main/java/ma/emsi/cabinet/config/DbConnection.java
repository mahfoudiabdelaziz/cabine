package ma.emsi.cabinet.config;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.ZonedDateTime;
import java.util.Properties;

import ma.emsi.cabinet.exception.ConfigurationException;

/**
 * Point d'accès UNIQUE à la base pour tous les repositories.
 * Créée par l'ApplicationContext, qui lui injecte les propriétés dataSource.driver, dataSource.url,
 * dataSource.user et dataSource.pass de application.properties (fichier externe, jamais poussé sur Git).
 *
 * <p>Pendant une transaction ouverte par {@link TransactionManager}, getConnection() rend la connexion
 * de la transaction (même thread) : tous les repositories écrivent alors dans la même transaction.</p>
 */
public class DbConnection {

    private final String url;
    private final String utilisateur;
    private final String motDePasse;
    private final ThreadLocal<Connection> transactionCourante = new ThreadLocal<>();
    private Connection partagee;          // connexion unique des modules écrits « à la DentalPro »
    private Connection partageeProxy;

    public DbConnection(Properties config) {
        String driver = obligatoire(config, "dataSource.driver");
        this.url = obligatoire(config, "dataSource.url");
        this.utilisateur = obligatoire(config, "dataSource.user");
        this.motDePasse = config.getProperty("dataSource.pass");
        if (motDePasse == null) {
            throw new ConfigurationException("Propriété obligatoire manquante dans application.properties : dataSource.pass");
        }
        try {
            Class.forName(driver);   // chargement du pilote JDBC par Reflection
        } catch (ClassNotFoundException e) {
            throw new ConfigurationException("Pilote JDBC introuvable : " + driver + " (dépendance Maven manquante ?)", e);
        }
    }

    /**
     * Ouvre une nouvelle connexion (l'appelant la ferme avec try-with-resources),
     * ou rend la connexion de la transaction en cours.
     */
    public Connection getConnection() throws SQLException {
        Connection transaction = transactionCourante.get();
        if (transaction != null) {
            return sansFermeture(transaction);
        }
        return ouvrir();
    }

    /**
     * Connexion UNIQUE partagée, pour les repositories qui reçoivent une {@code java.sql.Connection}
     * dans leur constructeur (modèle DentalPro du professeur, ex. module Consultations).
     * L'ApplicationContext l'injecte automatiquement. La vraie connexion est ouverte au premier usage
     * (l'application démarre même si MySQL est arrêté) et rouverte si elle a été perdue.
     * close() est ignoré : elle vit aussi longtemps que l'application.
     */
    public synchronized Connection connexionPartagee() {
        if (partageeProxy == null) {
            partageeProxy = (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                    new Class<?>[] {Connection.class}, (proxy, methode, args) -> {
                        if (methode.getName().equals("close")) {
                            return null;
                        }
                        try {
                            return methode.invoke(connexionReelle(), args);
                        } catch (java.lang.reflect.InvocationTargetException e) {
                            throw e.getCause();
                        }
                    });
        }
        return partageeProxy;
    }

    private synchronized Connection connexionReelle() throws SQLException {
        if (partagee == null || partagee.isClosed() || !partagee.isValid(2)) {
            partagee = ouvrir();
        }
        return partagee;
    }

    /** Ouvre une connexion brute réservée au TransactionManager. */
    Connection ouvrirPourTransaction() throws SQLException {
        return ouvrir();
    }

    /**
     * Nouvelle connexion réglée sur l'heure de ce poste. Le conteneur MySQL peut être dans un autre fuseau :
     * sans ce réglage, NOW() (heure d'arrivée, notification, clôture) serait décalé par rapport à l'écran.
     */
    private Connection ouvrir() throws SQLException {
        Connection c = DriverManager.getConnection(url, utilisateur, motDePasse);
        try (Statement s = c.createStatement()) {
            s.execute("SET time_zone = '" + decalageDuPoste() + "'");
            return c;
        } catch (SQLException e) {
            c.close();
            throw e;
        }
    }

    /** Décalage actuel avec UTC au format de MySQL : « +01:00 ». */
    static String decalageDuPoste() {
        String decalage = ZonedDateTime.now().getOffset().getId();
        return "Z".equals(decalage) ? "+00:00" : decalage;
    }

    void attacherTransaction(Connection c) {
        transactionCourante.set(c);
    }

    void detacherTransaction() {
        transactionCourante.remove();
    }

    boolean transactionEnCours() {
        return transactionCourante.get() != null;
    }

    /**
     * Enveloppe (Proxy dynamique, Reflection) dont close() ne fait rien :
     * le try-with-resources des repositories ne ferme pas la connexion de la transaction.
     */
    private static Connection sansFermeture(Connection cible) {
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(), new Class<?>[] {Connection.class},
                (proxy, methode, args) -> {
                    if (methode.getName().equals("close")) {
                        return null;
                    }
                    try {
                        return methode.invoke(cible, args);
                    } catch (java.lang.reflect.InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }

    private static String obligatoire(Properties config, String cle) {
        String valeur = config.getProperty(cle);
        if (valeur == null || valeur.isBlank()) {
            throw new ConfigurationException("Propriété obligatoire manquante dans application.properties : " + cle);
        }
        return valeur.trim();
    }
}
