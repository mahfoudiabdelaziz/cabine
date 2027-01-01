package ma.emsi.cabinet.view.facturation;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.dto.response.facturation.LigneFactureDto;
import ma.emsi.cabinet.dto.response.facturation.PaiementDto;
import ma.emsi.cabinet.util.MontantEnLettres;

/** Mise en page de la facture (HTML affiché par un JEditorPane, imprimable ou enregistrable en PDF). */
public final class FactureHtml {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String LOGO = "/assets/images/logo-dentalsoft.png";

    private FactureHtml() {
    }

    public static String rendre(FactureDetailsDto f, EnteteCabinetDto cabinet) {
        URL logo = FactureHtml.class.getResource(LOGO);
        StringBuilder h = new StringBuilder();
        h.append("<html><body style='font-family:sans-serif; font-size:11pt; margin:18px'>")
         .append("<table width='100%'><tr><td width='60'>");
        if (logo != null) {
            h.append("<img src='").append(logo.toExternalForm()).append("' width='56' height='56'>");
        }
        h.append("</td><td><b style='font-size:15pt; color:#0F766E'>").append(echapper(cabinet.nom())).append("</b><br>")
         .append("<span style='color:#475569'>").append(echapper(cabinet.adresseComplete()));
        if (!cabinet.telephone().isBlank()) {
            h.append("<br>Tél. ").append(echapper(cabinet.telephone()));
        }
        if (!cabinet.email().isBlank()) {
            h.append(" • ").append(echapper(cabinet.email()));
        }
        if (!cabinet.ice().isBlank()) {
            h.append("<br>ICE ").append(echapper(cabinet.ice()));
        }
        h.append("</span></td>")
         .append("<td align='right'><b style='font-size:14pt'>FACTURE</b><br>N° ").append(echapper(f.numero()))
         .append("<br>Le ").append(f.dateFacture().format(DATE)).append("</td></tr></table><hr>")
         .append("<p><b>Patient :</b> ").append(echapper(f.nomPatient()))
         .append(" &nbsp;&nbsp; <span style='color:gray'>(consultation n° ").append(f.idConsultation()).append(")</span></p>")
         .append("<table width='100%' cellpadding='5' cellspacing='0' border='1' style='border-collapse:collapse'>")
         .append("<tr bgcolor='#E6F2F2'><th align='left'>Acte</th><th>Qté</th><th align='right'>Prix unitaire</th>")
         .append("<th align='right'>Montant</th></tr>");
        for (LigneFactureDto l : f.lignes()) {
            h.append("<tr><td>").append(echapper(l.libelle())).append("</td><td align='center'>").append(l.quantite())
             .append("</td><td align='right'>").append(Montants.formater(l.prixUnitaire()))
             .append("</td><td align='right'>").append(Montants.formater(l.montant())).append("</td></tr>");
        }
        h.append("<tr><td colspan='3' align='right'><b>Total</b></td><td align='right'><b>")
         .append(Montants.formater(f.montantTotal())).append("</b></td></tr></table>")
         .append("<p>Arrêtée la présente facture à la somme de : <b>")
         .append(MontantEnLettres.dirhams(f.montantTotal())).append("</b>.</p>");
        if (!f.paiements().isEmpty()) {
            h.append("<p><b>Paiements reçus</b></p><ul>");
            for (PaiementDto p : f.paiements()) {
                h.append("<li>").append(p.datePaiement().format(DATE)).append(" — ").append(echapper(p.mode()))
                 .append(" : ").append(Montants.formater(p.montant())).append("</li>");
            }
            h.append("</ul>");
        }
        h.append("<p align='right'>Total payé : ").append(Montants.formater(f.montantPaye()))
         .append("<br><b>Reste dû : ").append(Montants.formater(f.resteDu())).append("</b><br>")
         .append("Statut : ").append(echapper(f.statut())).append("</p>")
         .append("<br><p align='right'>Cachet et signature</p></body></html>");
        return h.toString();
    }

    static String echapper(String texte) {
        if (texte == null) {
            return "";
        }
        return texte.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
