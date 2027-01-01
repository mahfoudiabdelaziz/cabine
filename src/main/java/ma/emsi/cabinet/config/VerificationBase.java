package ma.emsi.cabinet.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Compare la base avec schema.sql au démarrage. Le conteneur MySQL garde l'ancienne base quand on change de version :
 * sans cette vérification, l'application s'ouvrirait avec des erreurs « table inconnue » dans chaque écran.
 */
public class VerificationBase {

    private static final String SCHEMA = "/db/schema.sql";
    private static final Pattern CREATION = Pattern.compile("(?im)^\\s*CREATE TABLE\\s+(?:IF NOT EXISTS\\s+)?`?(\\w+)`?");

    private final DbConnection db;

    public VerificationBase(DbConnection db) {
        this.db = db;
    }

    /** Tables de schema.sql absentes de la base ; liste vide si la base est à jour. */
    public List<String> tablesManquantes() throws SQLException, IOException {
        Set<String> manquantes = tablesDuSchema();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE()");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                manquantes.remove(rs.getString(1).toLowerCase(Locale.ROOT));
            }
        }
        return List.copyOf(manquantes);
    }

    static Set<String> tablesDuSchema() throws IOException {
        Set<String> tables = new TreeSet<>();
        try (InputStream in = VerificationBase.class.getResourceAsStream(SCHEMA)) {
            if (in != null) {
                Matcher m = CREATION.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                while (m.find()) {
                    tables.add(m.group(1).toLowerCase(Locale.ROOT));
                }
            }
        }
        return tables;
    }
}
