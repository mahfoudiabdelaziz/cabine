package ma.emsi.cabinet.view.certificat;

import java.time.format.DateTimeFormatter;

import ma.emsi.cabinet.dto.response.certificat.CertificatDto;
import ma.emsi.cabinet.dto.response.certificat.EnteteCabinetDto;

/**
 * Texte et mise en page du certificat (HTML affiché par un JEditorPane, imprimable ou enregistrable en PDF).
 * Les formules s'accordent avec le sexe du patient quand il est connu.
 */
public final class CertificatHtml {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH'h'mm");

    private CertificatHtml() {
    }

    /** Phrase principale du certificat, sans mise en forme (réutilisée par l'aperçu du formulaire et les tests). */
    public static String attestation(CertificatDto c) {
        Accord a = Accord.de(c.sexePatient());
        StringBuilder t = new StringBuilder("Je soussigné(e), ").append(c.nomMedecin())
                .append(", médecin dentiste, certifie que ").append(a.civilite).append(' ').append(c.nomPatient());
        if (c.dateNaissancePatient() != null) {
            t.append(", ").append(a.ne).append(" le ").append(c.dateNaissancePatient().format(DATE));
        }
        if (c.cinPatient() != null && !c.cinPatient().isBlank()) {
            t.append(", CIN ").append(c.cinPatient().strip());
        }
        t.append(", ");
        String jours = c.nombreJours() == null ? "" : c.nombreJours() + (c.nombreJours() > 1 ? " jours" : " jour");
        switch (c.type()) {
            case PRESENCE -> {
                t.append("s'est ").append(a.presente).append(" à mon cabinet ");
                if (c.dateConsultation() != null) {
                    t.append("le ").append(c.dateConsultation().format(DATE)).append(" à ")
                     .append(c.dateConsultation().format(HEURE));
                } else {
                    t.append("le ").append(c.dateEmission().format(DATE));
                }
                t.append(" pour des soins dentaires.");
            }
            case REPOS -> t.append("a été ").append(a.examine).append(" ce jour et que son état de santé nécessite un repos de ")
                    .append(jours).append(", du ").append(c.dateDebut().format(DATE)).append(" au ")
                    .append(c.dateFin().format(DATE)).append(" inclus.");
            case DISPENSE_SPORT -> t.append("doit être ").append(a.dispense)
                    .append(" de toute activité physique et sportive pendant ").append(jours).append(", du ")
                    .append(c.dateDebut().format(DATE)).append(" au ").append(c.dateFin().format(DATE)).append(" inclus.");
            case SOINS -> t.append("suit actuellement un traitement dentaire à mon cabinet.");
        }
        return t.toString();
    }

    public static String rendre(CertificatDto c, EnteteCabinetDto cabinet) {
        Accord a = Accord.de(c.sexePatient());
        StringBuilder h = new StringBuilder();
        h.append("<html><body style='font-family:sans-serif; font-size:14pt; margin:30px; color:#0F172A'>");
        if (c.annule()) {
            h.append("<table width='100%' cellpadding='8' bgcolor='#FDECEF'><tr><td><b style='color:#C8314F'>")
             .append("CERTIFICAT ANNULÉ</b><br><span style='color:#C8314F'>Motif : ")
             .append(echapper(c.motifAnnulation())).append("</span></td></tr></table><br>");
        }
        h.append("<table width='100%'><tr><td valign='top'>")
         .append("<b style='font-size:18pt; color:#0F766E'>").append(echapper(cabinet.nom())).append("</b><br>")
         .append(echapper(c.nomMedecin())).append(" — médecin dentiste<br>");
        if (!cabinet.adresse().isBlank()) {
            h.append("<span style='color:#64748B'>").append(echapper(cabinet.adresse())).append(", ")
             .append(echapper(cabinet.ville())).append("</span><br>");
        }
        if (!cabinet.telephone().isBlank()) {
            h.append("<span style='color:#64748B'>Tél. ").append(echapper(cabinet.telephone())).append("</span>");
        }
        h.append("</td><td align='right' valign='top' style='color:#64748B'>N° ").append(echapper(c.numero()))
         .append("<br>").append(echapper(cabinet.ville())).append(", le ").append(c.dateEmission().format(DATE))
         .append("</td></tr></table><hr>")
         .append("<p align='center' style='font-size:20pt; margin-top:26px'><b>")
         .append(echapper(c.typeLibelle().toUpperCase())).append("</b></p><br>")
         .append("<p style='margin-top:10px'>").append(echapper(attestation(c))).append("</p>");
        if (c.observations() != null) {
            h.append("<p><i>Observations :</i> ").append(echapper(c.observations()).replace("\n", "<br>")).append("</p>");
        }
        h.append("<p>Certificat établi à la demande de ").append(a.interesse)
         .append(" et remis en main propre pour servir et valoir ce que de droit.</p><br>")
         .append("<p align='right'>Fait à ").append(echapper(cabinet.ville())).append(", le ")
         .append(c.dateEmission().format(DATE)).append("<br><br><br>")
         .append("<span style='color:#64748B'>Signature et cachet du médecin</span></p>")
         .append("</body></html>");
        return h.toString();
    }

    static String echapper(String texte) {
        if (texte == null) {
            return "";
        }
        return texte.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&#39;")
                .replace("\"", "&quot;");
    }

    /** Formes accordées selon le sexe enregistré dans le dossier du patient (« Homme », « Femme » ou vide). */
    private record Accord(String civilite, String ne, String presente, String examine, String dispense,
                          String interesse) {

        static Accord de(String sexe) {
            if ("Femme".equalsIgnoreCase(sexe)) {
                return new Accord("Mme", "née", "présentée", "examinée", "dispensée", "l'intéressée");
            }
            if ("Homme".equalsIgnoreCase(sexe)) {
                return new Accord("M.", "né", "présenté", "examiné", "dispensé", "l'intéressé");
            }
            return new Accord("M./Mme", "né(e)", "présenté(e)", "examiné(e)", "dispensé(e)", "l'intéressé(e)");
        }
    }
}
