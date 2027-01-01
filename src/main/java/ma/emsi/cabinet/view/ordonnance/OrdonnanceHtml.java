package ma.emsi.cabinet.view.ordonnance;

import java.time.format.DateTimeFormatter;
import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;
import ma.emsi.cabinet.dto.response.ordonnance.LigneOrdonnanceDto;
import ma.emsi.cabinet.dto.response.ordonnance.OrdonnanceDetailsDto;

/** Mise en page de l'ordonnance (HTML simple, affiché par un JEditorPane et imprimable ou enregistrable en PDF). */
public final class OrdonnanceHtml {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private OrdonnanceHtml() {
    }

    public static String rendre(OrdonnanceDetailsDto o, EnteteCabinetDto cabinet) {
        StringBuilder html = new StringBuilder();
        html.append("<html><body style='font-family:sans-serif; font-size:12pt; margin:18px'>")
            .append("<table width='100%'><tr>")
            .append("<td><b style='font-size:15pt; color:#0F766E'>").append(echapper(cabinet.nom())).append("</b><br>")
            .append("<b>").append(echapper(titreMedecin(o.nomMedecin()))).append("</b><br>")
            .append("<span style='color:#475569'>").append(echapper(cabinet.adresseComplete()))
            .append(cabinet.telephone().isBlank() ? "" : "<br>Tél. " + echapper(cabinet.telephone()))
            .append("</span></td>")
            .append("<td align='right'>Le ").append(o.dateEmission().format(DATE)).append("<br>")
            .append("Ordonnance n° ").append(echapper(o.numero())).append("</td>")
            .append("</tr></table><hr>")
            .append("<p><b>Patient :</b> ").append(echapper(o.nomPatient()))
            .append(" &nbsp;&nbsp; <span style='color:gray'>(consultation n° ").append(o.idConsultation())
            .append(")</span></p>")
            .append("<h2 style='text-align:center'>ORDONNANCE</h2><ol>");
        for (LigneOrdonnanceDto l : o.lignes()) {
            html.append("<li style='margin-bottom:10px'><b>").append(echapper(l.medicament())).append("</b><br>")
                .append(echapper(l.posologie())).append(", pendant ").append(l.dureeJours())
                .append(l.dureeJours() > 1 ? " jours" : " jour")
                .append(" &nbsp;—&nbsp; Qté : ").append(l.quantite()).append("</li>");
        }
        html.append("</ol>");
        if (o.remarques() != null && !o.remarques().isBlank()) {
            html.append("<p><b>Remarques :</b> ").append(echapper(o.remarques())).append("</p>");
        }
        html.append("<br><br><p align='right'>Signature et cachet du médecin</p>")
            .append("</body></html>");
        return html.toString();
    }

    /** « Youssef Alami » devient « Dr Youssef Alami » ; un nom qui commence déjà par « Dr » est gardé tel quel. */
    static String titreMedecin(String nom) {
        if (nom == null || nom.isBlank()) {
            return "";
        }
        return nom.strip().toLowerCase().startsWith("dr") ? nom.strip() : "Dr " + nom.strip();
    }

    /** Les textes saisis sont échappés : un « < » dans une posologie ne doit pas casser la mise en page. */
    static String echapper(String texte) {
        if (texte == null) {
            return "";
        }
        return texte.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
