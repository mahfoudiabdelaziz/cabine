package ma.emsi.cabinet.view.langue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.prefs.Preferences;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.JComponent;
import javax.swing.UIManager;

/**
 * Traduction des textes de l'interface, du français (langue du code) vers l'anglais ou l'arabe.
 *
 * <p>Le dictionnaire est le fichier {@code /i18n/traductions.tsv} : une ligne par texte, trois colonnes séparées par
 * une tabulation (français, anglais, arabe). Un texte qui contient une valeur variable s'écrit avec {0}, {1}… :
 * « {0} certificat(s) » traduit aussi « 12 certificat(s) ». Chaque membre ajoute les lignes de son module.
 * Un texte absent du dictionnaire reste en français (rien ne casse).</p>
 *
 * <p>La langue choisie est mémorisée sur le poste (Preferences Java) et reprise au lancement suivant.</p>
 */
public final class Traducteur {

    private static final String RESSOURCE = "/i18n/traductions.tsv";
    private static final Pattern BALISE = Pattern.compile("<[^>]*>");
    private static final Pattern VARIABLE = Pattern.compile("\\{(\\d+)}");
    private static final Pattern ESPACES = Pattern.compile("\\s+");

    private static volatile Langue langue = Langue.FRANCAIS;
    private static final Map<Langue, Dictionnaire> DICTIONNAIRES = new ConcurrentHashMap<>();
    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();

    private Traducteur() {
    }

    public static Langue langue() {
        return langue;
    }

    /** Change la langue de l'interface et la mémorise. Les fenêtres ouvertes ensuite sont traduites. */
    public static void choisir(Langue nouvelle) {
        utiliser(nouvelle);
        try {
            Preferences.userNodeForPackage(Traducteur.class).put("langue", langue.code());
        } catch (RuntimeException e) {
            // préférences indisponibles (poste verrouillé) : la langue vaut pour cette session seulement
        }
    }

    /** Change la langue sans la mémoriser (utilisé aussi par les tests). */
    static void utiliser(Langue nouvelle) {
        langue = nouvelle == null ? Langue.FRANCAIS : nouvelle;
        CACHE.clear();
        Locale.setDefault(langue.locale());
        JComponent.setDefaultLocale(langue.locale());
        boutonsStandard();
    }

    /** Langue mémorisée sur ce poste (français la première fois). */
    public static Langue preference() {
        try {
            return Langue.depuisCode(Preferences.userNodeForPackage(Traducteur.class).get("langue", "fr"));
        } catch (RuntimeException e) {
            return Langue.FRANCAIS;
        }
    }

    /** Texte traduit dans la langue choisie ; le texte d'origine s'il n'est pas dans le dictionnaire. */
    public static String t(String francais) {
        if (francais == null || francais.isBlank() || langue == Langue.FRANCAIS) {
            return francais;
        }
        String traduit = CACHE.get(francais);
        if (traduit == null) {                       // pas de computeIfAbsent : la traduction est récursive
            traduit = traduire(francais);
            CACHE.put(francais, traduit);
        }
        return traduit;
    }

    private static String traduire(String texte) {
        if (texte.regionMatches(true, 0, "<html>", 0, 6)) {
            return parMorceaux(texte);
        }
        if (texte.indexOf('\n') >= 0) {
            String[] lignes = texte.split("\n", -1);
            for (int i = 0; i < lignes.length; i++) {
                lignes[i] = t(lignes[i]);
            }
            return String.join("\n", lignes);
        }
        return dictionnaire().traduire(texte);
    }

    /** HTML : seuls les morceaux de texte entre les balises sont traduits. */
    private static String parMorceaux(String html) {
        StringBuilder sortie = new StringBuilder();
        Matcher m = BALISE.matcher(html);
        int fin = 0;
        while (m.find()) {
            sortie.append(morceau(html.substring(fin, m.start()))).append(m.group());
            fin = m.end();
        }
        return sortie.append(morceau(html.substring(fin))).toString();
    }

    private static String morceau(String texte) {
        String coeur = texte.strip();
        if (coeur.isEmpty() || coeur.startsWith("&")) {
            return texte;
        }
        int debut = texte.indexOf(coeur);
        return texte.substring(0, debut) + dictionnaire().traduire(coeur) + texte.substring(debut + coeur.length());
    }

    private static Dictionnaire dictionnaire() {
        return DICTIONNAIRES.computeIfAbsent(langue, Dictionnaire::charger);
    }

    /** Boutons Oui / Non / Annuler / OK des boîtes de dialogue standard de Swing. */
    private static void boutonsStandard() {
        String[][] textes = {
            {"Oui", "Yes", "نعم"}, {"Non", "No", "لا"}, {"Annuler", "Cancel", "إلغاء"}, {"OK", "OK", "موافق"}
        };
        String[] cles = {"OptionPane.yesButtonText", "OptionPane.noButtonText", "OptionPane.cancelButtonText",
            "OptionPane.okButtonText"};
        int colonne = langue.ordinal();
        for (int i = 0; i < cles.length; i++) {
            UIManager.put(cles[i], textes[i][colonne]);
        }
    }

    /** Dictionnaire d'une langue : textes exacts, puis modèles à valeurs variables. */
    static final class Dictionnaire {
        private final Map<String, String> exacts = new HashMap<>();
        private final List<Modele> modeles = new ArrayList<>();

        /** Modèle « Patient : {0} » compilé en expression régulière, avec sa traduction. */
        private record Modele(Pattern motif, List<Integer> indices, String traduction, int lettres) {
        }

        static Dictionnaire charger(Langue langue) {
            Dictionnaire d = new Dictionnaire();
            try (InputStream in = Traducteur.class.getResourceAsStream(RESSOURCE)) {
                if (in != null) {
                    d.lire(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)), langue.ordinal());
                }
            } catch (IOException e) {
                // dictionnaire illisible : l'interface reste en français
            }
            d.modeles.sort(Comparator.comparingInt(Modele::lettres).reversed());   // le plus précis d'abord
            return d;
        }

        void lire(BufferedReader lecteur, int colonne) throws IOException {
            String ligne;
            while ((ligne = lecteur.readLine()) != null) {
                if (ligne.isBlank() || ligne.startsWith("#")) {
                    continue;
                }
                String[] c = ligne.split("\t", -1);
                if (c.length <= colonne || c[colonne].isBlank()) {
                    continue;
                }
                ajouter(c[0], c[colonne]);
            }
        }

        void ajouter(String texte, String traduction) {
            String francais = ESPACES.matcher(texte.strip()).replaceAll(" ");   // « A  •  B » s'écrit « A • B »
            Matcher v = VARIABLE.matcher(francais);
            if (!v.find()) {
                exacts.put(francais, traduction);
                return;
            }
            StringBuilder regex = new StringBuilder("^");
            List<Integer> indices = new ArrayList<>();
            int fin = 0;
            v.reset();
            while (v.find()) {
                regex.append(Pattern.quote(francais.substring(fin, v.start()))).append("(.+?)");
                indices.add(Integer.parseInt(v.group(1)));
                fin = v.end();
            }
            regex.append(Pattern.quote(francais.substring(fin))).append('$');
            int lettres = VARIABLE.matcher(francais).replaceAll("").length();
            modeles.add(new Modele(Pattern.compile(regex.toString(), Pattern.DOTALL), indices, traduction, lettres));
        }

        String traduire(String texte) {
            String exact = exacts.get(texte);
            if (exact != null) {
                return exact;
            }
            String coeur = texte.strip();                  // les espaces autour du texte sont gardés tels quels
            int debut = texte.indexOf(coeur);
            String cle = ESPACES.matcher(coeur).replaceAll(" ");
            String trouve = exacts.get(cle);
            if (trouve == null) {
                trouve = parModele(cle);
            }
            return trouve == null ? texte : texte.substring(0, debut) + trouve + texte.substring(debut + coeur.length());
        }

        private String parModele(String cle) {
            for (Modele m : modeles) {
                Matcher x = m.motif().matcher(cle);
                if (x.matches()) {
                    String resultat = m.traduction();
                    for (int i = 0; i < m.indices().size(); i++) {
                        String valeur = t(x.group(i + 1));          // une valeur peut être elle-même un libellé
                        resultat = resultat.replace("{" + m.indices().get(i) + "}", valeur);
                    }
                    return resultat;
                }
            }
            return null;
        }
    }
}
