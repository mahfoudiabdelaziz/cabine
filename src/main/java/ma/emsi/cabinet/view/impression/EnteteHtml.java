package ma.emsi.cabinet.view.impression;

import java.net.URL;

import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;

/** En-tête commun des documents imprimés (facture, ordonnance, certificat) : logo et coordonnées du cabinet. */
public final class EnteteHtml {

    private static final String LOGO = "/assets/images/logo-dentalsoft.png";

    private EnteteHtml() {
    }

    /**
     * @param sousLeNom texte affiché sous le nom du cabinet (le médecin), déjà échappé, ou null
     * @param droite    contenu HTML de la colonne de droite (titre, numéro, date)
     */
    public static String rendre(EnteteCabinetDto cabinet, String sousLeNom, String droite) {
        StringBuilder h = new StringBuilder("<table width='100%' cellpadding='0' cellspacing='0'><tr>");
        URL logo = EnteteHtml.class.getResource(LOGO);
        if (logo != null) {
            h.append("<td width='70' valign='top'><img src='").append(logo.toExternalForm())
             .append("' width='56' height='56'></td>");
        }
        h.append("<td valign='top'><b style='font-size:15pt; color:#0F766E'>").append(echapper(cabinet.nom())).append("</b>");
        if (sousLeNom != null && !sousLeNom.isBlank()) {
            h.append("<br><b>").append(sousLeNom).append("</b>");
        }
        h.append("<br><span style='color:#475569'>").append(echapper(cabinet.adresseComplete()));
        String contact = (cabinet.telephone().isBlank() ? "" : "Tél. " + cabinet.telephone())
                + (cabinet.telephone().isBlank() || cabinet.email().isBlank() ? "" : " • ") + cabinet.email();
        if (!contact.isBlank()) {
            h.append("<br>").append(echapper(contact));
        }
        if (!cabinet.ice().isBlank()) {
            h.append("<br>ICE ").append(echapper(cabinet.ice()));
        }
        return h.append("</span></td><td align='right' valign='top'>").append(droite).append("</td></tr></table><hr>")
                .toString();
    }

    /** Les textes saisis sont échappés : un « < » dans un nom ne doit pas casser la mise en page. */
    public static String echapper(String texte) {
        if (texte == null) {
            return "";
        }
        return texte.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&#39;")
                .replace("\"", "&quot;");
    }
}
