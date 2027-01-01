package ma.emsi.cabinet.view.facturation;

import static ma.emsi.cabinet.view.impression.EnteteHtml.echapper;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.dto.response.facturation.LigneFactureDto;
import ma.emsi.cabinet.dto.response.facturation.PaiementDto;
import ma.emsi.cabinet.util.MontantEnLettres;
import ma.emsi.cabinet.view.impression.EnteteHtml;

/** Mise en page de la facture (HTML affiché par un JEditorPane, imprimable ou enregistrable en PDF). */
public final class FactureHtml {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String TITRE = " bgcolor='#E6F4F2'";
    private static final String TRAIT = " style='border-bottom-width:1px; border-bottom-style:solid; border-bottom-color:#D9E2EC'";

    private FactureHtml() {
    }

    public static String rendre(FactureDetailsDto f, EnteteCabinetDto cabinet) {
        StringBuilder h = new StringBuilder();
        h.append("<html><body style='font-family:sans-serif; font-size:11pt; margin:18px; color:#0F172A'>")
         .append(EnteteHtml.rendre(cabinet, null, "<b style='font-size:15pt'>FACTURE</b><br>N° " + echapper(f.numero())
                 + "<br>Le " + f.dateFacture().format(DATE)))
         .append("<p><b>Patient :</b> ").append(echapper(f.nomPatient()))
         .append(" &nbsp;&nbsp; <span style='color:#64748B'>(consultation n° ").append(f.idConsultation()).append(")</span></p><br>")
         .append("<table width='100%' cellpadding='7' cellspacing='0'>")
         .append("<tr><th align='left'").append(TITRE).append(">Acte</th><th align='center'").append(TITRE)
         .append(">Qté</th><th align='right'").append(TITRE).append(">Prix unitaire</th><th align='right'").append(TITRE)
         .append(">Montant</th></tr>");
        for (LigneFactureDto l : f.lignes()) {
            h.append("<tr><td").append(TRAIT).append(">").append(echapper(l.libelle()))
             .append("</td><td align='center'").append(TRAIT).append(">").append(l.quantite())
             .append("</td><td align='right'").append(TRAIT).append(">").append(Montants.formater(l.prixUnitaire()))
             .append("</td><td align='right'").append(TRAIT).append(">").append(Montants.formater(l.montant()))
             .append("</td></tr>");
        }
        total(h, "<b>Total à payer</b>", "<b>" + Montants.formater(f.montantTotal()) + "</b>", "#0F172A");
        h.append("</table><p>Arrêtée la présente facture à la somme de : <b>")
         .append(MontantEnLettres.dirhams(f.montantTotal())).append("</b>.</p><br>");
        h.append("<table width='100%' cellpadding='4' cellspacing='0'>");
        for (PaiementDto p : f.paiements()) {
            total(h, "Payé le " + p.datePaiement().format(DATE) + " (" + echapper(p.mode()) + ")",
                    Montants.formater(p.montant()), "#475569");
        }
        boolean soldee = f.resteDu().compareTo(BigDecimal.ZERO) <= 0;
        total(h, "<b>Reste à payer</b>", "<b>" + Montants.formater(f.resteDu()) + "</b>", soldee ? "#15803D" : "#C8314F");
        total(h, "Statut", echapper(f.statut()), "#475569");
        h.append("</table><br><br><p align='right' style='color:#64748B'>Cachet et signature</p></body></html>");
        return h.toString();
    }

    /** Ligne de total : le libellé occupe trois colonnes, le montant la dernière. */
    private static void total(StringBuilder h, String libelle, String montant, String couleur) {
        h.append("<tr><td colspan='3' align='right' style='color:").append(couleur).append("'>").append(libelle)
         .append("</td><td align='right' width='130' style='color:").append(couleur).append("'>").append(montant)
         .append("</td></tr>");
    }
}
