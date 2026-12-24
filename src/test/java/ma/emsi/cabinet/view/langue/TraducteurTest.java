package ma.emsi.cabinet.view.langue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TraducteurTest {

    private Locale localeAvant;

    @BeforeEach
    void memoriser() {
        localeAvant = Locale.getDefault();
    }

    @AfterEach
    void remettreEnFrancais() {
        Traducteur.utiliser(Langue.FRANCAIS);
        Locale.setDefault(localeAvant);
    }

    @Test
    void enFrancaisLeTexteNeChangePas() {
        Traducteur.utiliser(Langue.FRANCAIS);
        assertEquals("Enregistrer", Traducteur.t("Enregistrer"));
    }

    @Test
    void unTexteConnuEstTraduitEnAnglaisEtEnArabe() {
        Traducteur.utiliser(Langue.ANGLAIS);
        assertEquals("Save", Traducteur.t("Enregistrer"));
        Traducteur.utiliser(Langue.ARABE);
        assertEquals("حفظ", Traducteur.t("Enregistrer"));
    }

    @Test
    void unTexteInconnuResteEnFrancais() {
        Traducteur.utiliser(Langue.ANGLAIS);
        assertEquals("Mme Benali Fatima", Traducteur.t("Mme Benali Fatima"));
    }

    @Test
    void lesValeursVariablesSontRecopieesALaBonnePlace() {
        Traducteur.utiliser(Langue.ANGLAIS);
        assertEquals("Certificate CERT-20261224-0001 saved.", Traducteur.t("Certificat CERT-20261224-0001 enregistré."));
        assertEquals("Hello, Dr Alami", Traducteur.t("Bonjour, Dr Alami"));
    }

    @Test
    void uneValeurQuiEstUnLibelleEstTraduiteAussi() {
        Traducteur.utiliser(Langue.ANGLAIS);
        assertEquals("Status: Missing", Traducteur.t("État : Absente"));
        assertEquals("First molar, upper right", Traducteur.t("Première molaire supérieure droite"));
    }

    @Test
    void leHtmlGardeSesBalises() {
        Traducteur.utiliser(Langue.ANGLAIS);
        assertEquals("<html>The dental clinic,<br>simply organized.</html>",
                Traducteur.t("<html>Le cabinet dentaire,<br>simplement organisé.</html>"));
    }

    @Test
    void lArabeSEcritDeDroiteAGaucheAvecDesChiffresLatins() {
        assertTrue(Langue.ARABE.droiteAGauche());
        assertEquals("12", String.format(Langue.ARABE.locale(), "%d", 12));
    }

    @Test
    void chaqueLigneDuDictionnaireATroisColonnesEtLesMemesVariables() throws Exception {
        Pattern variable = Pattern.compile("\\{\\d+}");
        List<String> erreurs = new ArrayList<>();
        int lignes = 0;
        try (InputStream in = Traducteur.class.getResourceAsStream("/i18n/traductions.tsv");
             BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String ligne;
            while ((ligne = r.readLine()) != null) {
                if (ligne.isBlank() || ligne.startsWith("#")) {
                    continue;
                }
                lignes++;
                String[] c = ligne.split("\t", -1);
                if (c.length != 3 || c[1].isBlank() || c[2].isBlank()) {
                    erreurs.add("colonnes : " + ligne);
                    continue;
                }
                List<String> attendues = variables(variable.matcher(c[0]));
                if (!attendues.equals(variables(variable.matcher(c[1])))
                        || !attendues.equals(variables(variable.matcher(c[2])))) {
                    erreurs.add("variables : " + ligne);
                }
            }
        }
        assertTrue(lignes > 700, "dictionnaire trop court : " + lignes);
        assertEquals(List.of(), erreurs);
    }

    private static List<String> variables(Matcher m) {
        List<String> v = new ArrayList<>();
        while (m.find()) {
            v.add(m.group());
        }
        v.sort(null);
        return v;
    }
}
