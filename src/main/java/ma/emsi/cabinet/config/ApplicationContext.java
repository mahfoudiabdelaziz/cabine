package ma.emsi.cabinet.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import ma.emsi.cabinet.exception.ConfigurationException;

/**
 * Conteneur IoC (Inversion of Control) du projet, écrit à la main avec la Reflection Java.
 *
 * <p>Fonctionnement :</p>
 * <ol>
 *   <li>Lit application.properties (fichier externe au JAR : paramètres dataSource.* et classes à assembler).</li>
 *   <li>Chaque ligne {@code dao.xxx}, {@code repository.xxx}, {@code service.xxx}, {@code controller.xxx}
 *       ou {@code component.xxx} donne le nom complet d'une classe à créer. Le contexte la charge avec
 *       {@code Class.forName} et l'enregistre sous sa propre classe ET sous chacune de ses interfaces.</li>
 *   <li>Pour créer un objet, il lit par Reflection le constructeur public de la classe, crée d'abord
 *       chaque paramètre (récursivement), puis appelle {@code Constructor.newInstance(...)}.
 *       C'est l'injection de dépendances par constructeur.</li>
 *   <li>Chaque objet est créé une seule fois (singleton) et réutilisé.</li>
 *   <li>Toutes les classes déclarées sont créées au démarrage : une erreur de configuration
 *       est donc signalée immédiatement, avec un message clair.</li>
 * </ol>
 *
 * <p>Règles : une classe gérée a exactement un constructeur public ; ses paramètres sont des interfaces
 * implémentées par une classe déclarée, des classes concrètes (créées automatiquement, ex. DbConnection),
 * {@link Properties} (le contenu de application.properties) ou {@link java.sql.Connection}
 * (la connexion partagée de DbConnection, pour les repositories écrits selon le modèle DentalPro).</p>
 */
public class ApplicationContext {

    /** Préfixes des lignes qui déclarent une classe à assembler (format du projet DentalPro + repository). */
    public static final List<String> PREFIXES = List.of("dao.", "repository.", "service.", "controller.", "component.");

    private final Properties proprietes = new Properties();
    private final Map<String, Class<?>> declarations = new LinkedHashMap<>();
    private final Map<Class<?>, Class<?>> implementations = new LinkedHashMap<>();
    private final Map<Class<?>, Set<Class<?>>> ambiguites = new HashMap<>();
    private final Map<Class<?>, Object> instances = new HashMap<>();
    private final Set<Class<?>> enCreation = new LinkedHashSet<>();

    /**
     * Crée le contexte à partir de propriétés déjà chargées.
     * @param configuration contenu de application.properties (dataSource.*, dao.*, service.*, controller.*...)
     */
    public ApplicationContext(Properties configuration) {
        proprietes.putAll(configuration);
        lireDeclarations();
        demarrer();
    }

    /**
     * Charge application.properties depuis le disque (fichier EXTERNE au JAR, comme demandé par les consignes).
     * @param fichier chemin du fichier, en général « application.properties » à côté du JAR
     */
    public static ApplicationContext depuisFichier(Path fichier) {
        if (!Files.isRegularFile(fichier)) {
            throw new ConfigurationException("Fichier de configuration introuvable : " + fichier.toAbsolutePath()
                    + ". Copiez application.properties.example en application.properties à côté du JAR "
                    + "(ou à la racine du projet dans IntelliJ), ou donnez son chemin au lancement.");
        }
        try (Reader in = Files.newBufferedReader(fichier, StandardCharsets.UTF_8)) {
            Properties p = new Properties();
            p.load(in);
            return new ApplicationContext(p);
        } catch (IOException e) {
            throw new ConfigurationException("Lecture impossible du fichier " + fichier.toAbsolutePath(), e);
        }
    }

    /** Charge un fichier de propriétés du classpath (utilisé par les tests). */
    public static ApplicationContext depuisClasspath(String ressource) {
        try (InputStream in = ApplicationContext.class.getResourceAsStream(ressource)) {
            if (in == null) {
                throw new ConfigurationException("Ressource introuvable dans le classpath : " + ressource);
            }
            Properties p = new Properties();
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            return new ApplicationContext(p);
        } catch (IOException e) {
            throw new ConfigurationException("Lecture impossible de " + ressource, e);
        }
    }

    /** Retourne l'unique instance correspondant à ce type (interface déclarée ou classe concrète). */
    public synchronized <T> T getBean(Class<T> type) {
        Object instance = instances.get(type);
        if (instance == null) {
            instance = creer(type);
        }
        return type.cast(instance);
    }

    /**
     * Enregistre un objet déjà construit (ex. une fausse implémentation pour une démonstration ou un test
     * d'écran). Il remplace l'éventuelle instance existante pour ce type.
     */
    public synchronized <T> void enregistrerInstance(Class<T> type, T instance) {
        instances.put(type, instance);
    }

    /** Valeur d'une propriété de configuration, ou null. */
    public String getPropriete(String cle) {
        return proprietes.getProperty(cle);
    }

    /** Lignes de configuration lues et classes correspondantes (utile pour la démonstration). */
    public Map<String, Class<?>> getDeclarations() {
        return Collections.unmodifiableMap(declarations);
    }

    // ---------------------------------------------------------------- lecture de la configuration

    /** Lit les lignes dao.*, repository.*, service.*, controller.*, component.* et vérifie chaque classe. */
    private void lireDeclarations() {
        List<String> cles = new ArrayList<>(proprietes.stringPropertyNames());
        Collections.sort(cles);
        for (String cle : cles) {
            if (PREFIXES.stream().noneMatch(cle::startsWith)) {
                continue;
            }
            Class<?> classe = chargerClasse(proprietes.getProperty(cle).trim(), cle);
            if (classe.isInterface() || Modifier.isAbstract(classe.getModifiers())) {
                throw new ConfigurationException(cle + " : " + classe.getName() + " est une interface ou une classe abstraite. "
                        + "Indiquez la classe d'implémentation.");
            }
            declarations.put(cle, classe);
            enregistrer(classe, classe);
            for (Class<?> interfaceImplementee : toutesLesInterfaces(classe)) {
                enregistrer(interfaceImplementee, classe);
            }
        }
    }

    private void enregistrer(Class<?> type, Class<?> classe) {
        Class<?> deja = implementations.putIfAbsent(type, classe);
        if (deja != null && deja != classe) {
            ambiguites.computeIfAbsent(type, t -> new LinkedHashSet<>(List.of(deja))).add(classe);
        }
    }

    /** Interfaces de la classe, de ses classes mères et des interfaces mères (ex. CrudRepository). */
    private static Set<Class<?>> toutesLesInterfaces(Class<?> classe) {
        Set<Class<?>> resultat = new LinkedHashSet<>();
        for (Class<?> c = classe; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Class<?> i : c.getInterfaces()) {
                ajouterAvecParents(i, resultat);
            }
        }
        return resultat;
    }

    private static void ajouterAvecParents(Class<?> i, Set<Class<?>> resultat) {
        if (resultat.add(i)) {
            for (Class<?> parent : i.getInterfaces()) {
                ajouterAvecParents(parent, resultat);
            }
        }
    }

    private static Class<?> chargerClasse(String nom, String cle) {
        try {
            return Class.forName(nom);
        } catch (ClassNotFoundException e) {
            throw new ConfigurationException(cle + " : classe introuvable « " + nom + " » (faute de frappe ou mauvais package ?)\n"
                    + "Votre fichier application.properties date peut-être d'une version précédente :\n"
                    + "remplacez-le par une copie de application.properties.example (à la racine du projet).", e);
        }
    }

    /** Crée toutes les classes déclarées dès le démarrage. */
    private void demarrer() {
        for (Class<?> classe : declarations.values()) {
            getBean(classe);
        }
    }

    // ---------------------------------------------------------------- création par Reflection

    private Object creer(Class<?> type) {
        if (type == Properties.class) {
            return proprietes;
        }
        if (type == java.sql.Connection.class) {
            // modèle DentalPro : une seule connexion partagée, fournie par DbConnection
            Object connexion = getBean(DbConnection.class).connexionPartagee();
            instances.put(type, connexion);
            return connexion;
        }
        Class<?> implementation = trouverImplementation(type);
        Object existant = instances.get(implementation);
        if (existant != null) {
            instances.put(type, existant);
            return existant;
        }
        if (enCreation.contains(implementation)) {
            throw new ConfigurationException("Dépendance circulaire : " + chaine(implementation));
        }
        enCreation.add(implementation);
        try {
            Constructor<?> constructeur = constructeurPublicUnique(implementation);
            Class<?>[] typesParametres = constructeur.getParameterTypes();
            Object[] arguments = new Object[typesParametres.length];
            for (int i = 0; i < typesParametres.length; i++) {
                verifierInjectable(typesParametres[i], implementation);
                arguments[i] = getBean(typesParametres[i]);       // injection récursive
            }
            Object instance = constructeur.newInstance(arguments);  // instanciation par Reflection
            instances.put(implementation, instance);
            instances.put(type, instance);
            return instance;
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof ConfigurationException ce) {
                throw ce;
            }
            throw new ConfigurationException("Le constructeur de " + implementation.getSimpleName()
                    + " a échoué : " + cause.getMessage(), cause);
        } catch (ReflectiveOperationException e) {
            throw new ConfigurationException("Instanciation impossible de " + implementation.getName(), e);
        } finally {
            enCreation.remove(implementation);
        }
    }

    private Class<?> trouverImplementation(Class<?> type) {
        if (ambiguites.containsKey(type)) {
            throw new ConfigurationException("Plusieurs classes déclarées implémentent " + type.getName() + " : "
                    + ambiguites.get(type) + ". Gardez-en une seule dans application.properties.");
        }
        if (type.isInterface() || Modifier.isAbstract(type.getModifiers())) {
            Class<?> implementation = implementations.get(type);
            if (implementation == null) {
                throw new ConfigurationException("Aucune implémentation déclarée pour " + type.getName()
                        + ". Ajoutez une ligne « service.xxx=<classe> » (ou dao., repository., controller., component.) "
                        + "dans application.properties, ou recopiez application.properties.example s'il est plus récent.");
            }
            return implementation;
        }
        return type;
    }

    private static Constructor<?> constructeurPublicUnique(Class<?> classe) {
        Constructor<?>[] publics = classe.getConstructors();
        if (publics.length != 1) {
            throw new ConfigurationException(classe.getName() + " doit avoir exactement un constructeur public (trouvé : "
                    + publics.length + ")");
        }
        return publics[0];
    }

    private static void verifierInjectable(Class<?> parametre, Class<?> proprietaire) {
        if (parametre.isPrimitive() || parametre.isArray() || parametre == String.class
                || parametre.getName().startsWith("java.") && parametre != Properties.class
                        && parametre != java.sql.Connection.class) {
            throw new ConfigurationException("Paramètre non injectable « " + parametre.getSimpleName()
                    + " » dans le constructeur de " + proprietaire.getSimpleName());
        }
    }

    private String chaine(Class<?> fin) {
        StringBuilder sb = new StringBuilder();
        for (Class<?> c : enCreation) {
            sb.append(c.getSimpleName()).append(" -> ");
        }
        return sb.append(fin.getSimpleName()).toString();
    }
}
