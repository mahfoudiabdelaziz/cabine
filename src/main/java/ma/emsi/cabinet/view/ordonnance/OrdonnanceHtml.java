package ma.emsi.cabinet.view.ordonnance;

import static ma.emsi.cabinet.view.impression.EnteteHtml.echapper;

import java.time.format.DateTimeFormatter;
import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;
import ma.emsi.cabinet.dto.response.ordonnance.LigneOrdonnanceDto;
import ma.emsi.cabinet.dto.response.ordonnance.OrdonnanceDetailsDto;
import ma.emsi.cabinet.view.impression.EnteteHtml;

/** Mise en page de l'ordonnance (HTML simple, affiché par un JEditorPane et imprimable ou enregistrable en PDF). */
public final class OrdonnanceHtml {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private OrdonnanceHtml() {
    }

    public static String rendre(OrdonnanceDetailsDto o, EnteteCabinetDto cabinet) {
        StringBuilder html = new StringBuilder();
        html.append("<html><body style='font-family:sans-serif; font-size:12pt; margin:18px; color:#0F172A'>")
            .append(EnteteHtml.rendre(cabinet, echapper(titreMedecin(o.nomMedecin())),
                    "Ordonnance n° " + echapper(o.numero()) + "<br>Le " + o.dateEmission().format(DATE)))
            .append("<p><b>Patient :</b> ").append(echapper(o.nomPatient()))
            .append(" &nbsp;&nbsp; <span style='color:#64748B'>(consultation n° ").append(o.idConsultation())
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
        html.append("<br><br><p align='right' style='color:#64748B'>Signature et cachet du médecin</p>")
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
}
