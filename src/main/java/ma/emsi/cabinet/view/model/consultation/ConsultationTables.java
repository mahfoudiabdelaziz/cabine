package ma.emsi.cabinet.view.model.consultation;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import javax.swing.JTable;

import ma.emsi.cabinet.dto.response.consultation.ActeDto;
import ma.emsi.cabinet.dto.response.consultation.ConsultationSummaryDto;
import ma.emsi.cabinet.dto.response.consultation.InterventionDto;
import ma.emsi.cabinet.model.enums.StatutConsultation;

/** Colonnes des tables du module et formats d'affichage (dates, montants en MAD). */
public final class ConsultationTables {

    public static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ConsultationTables() {
    }

    /** Montant au format marocain/français : 1 250,00 MAD (espace simple : affiché par toutes les polices). */
    public static String mad(BigDecimal montant) {
        DecimalFormatSymbols symboles = DecimalFormatSymbols.getInstance(Locale.FRANCE);
        symboles.setGroupingSeparator(' ');
        symboles.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.00", symboles).format(montant == null ? BigDecimal.ZERO : montant) + " MAD";
    }

    /** « Dr » devant le nom, sauf s'il y est déjà (les comptes du socle s'appellent « Dr Youssef Alami »). */
    public static String medecin(String nomComplet) {
        if (nomComplet == null || nomComplet.isBlank()) {
            return "?";
        }
        return nomComplet.startsWith("Dr ") || nomComplet.startsWith("Dr.") ? nomComplet : "Dr " + nomComplet;
    }

    /** Largeurs préférées des colonnes (la dernière colonne prend la place restante). */
    public static void largeurs(JTable table, int... pixels) {
        for (int i = 0; i < pixels.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(pixels[i]);
        }
    }

    public static String statut(StatutConsultation s) {
        return s == StatutConsultation.VALIDEE ? "Clôturée" : "En cours";
    }

    public static LignesTableModel<ConsultationSummaryDto> historique() {
        return new LignesTableModel<ConsultationSummaryDto>()
                .colonne("Date", String.class, c -> c.dateConsultation().format(DATE_HEURE))
                .colonne("Médecin", String.class, c -> medecin(c.medecin()))
                .colonne("Actes", Integer.class, ConsultationSummaryDto::nombreActes)
                .colonne("Total", String.class, c -> mad(c.total()))
                .colonne("Statut", String.class, c -> statut(c.statut()));
    }

    public static LignesTableModel<InterventionDto> interventions() {
        return new LignesTableModel<InterventionDto>()
                .colonne("Acte", String.class, InterventionDto::libelleActe)
                .colonne("Dent", String.class, i -> i.dent() == null ? "global" : i.dent())
                .colonne("Qté", Integer.class, InterventionDto::quantite)
                .colonne("Prix unit.", String.class, i -> mad(i.prixUnitaire()))
                .colonne("Sous-total", String.class, i -> mad(i.sousTotal()));
    }

    public static LignesTableModel<ActeDto> catalogue() {
        return new LignesTableModel<ActeDto>()
                .colonne("Libellé", String.class, ActeDto::libelle)
                .colonne("Catégorie", String.class, a -> a.categorie() == null ? "" : a.categorie())
                .colonne("Tarif", String.class, a -> mad(a.prixBase()))
                .colonne("Dent requise", String.class, a -> a.localise() ? "oui" : "non")
                .colonne("État", String.class, a -> a.actif() ? "actif" : "désactivé");
    }
}
