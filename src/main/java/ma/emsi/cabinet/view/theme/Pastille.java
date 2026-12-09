package ma.emsi.cabinet.view.theme;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JLabel;

/** Étiquette arrondie colorée (statut d'un rendez-vous, rôle, compteur). */
public class Pastille extends JLabel {

    private static final long serialVersionUID = 1L;

    private Color fond;

    public Pastille(String texte, Color couleur, Color fond) {
        super(texte);
        this.fond = fond;
        setForeground(couleur);
        setFont(Charte.police(Font.BOLD, 12));
        setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        setOpaque(false);
    }

    /** Pastille d'un statut de rendez-vous (valeurs de la colonne rendez_vous.statut). */
    public static Pastille statut(String statut) {
        String s = statut == null ? "" : statut;
        return switch (s) {
            case "PLANIFIE" -> new Pastille("Planifié", Charte.BLEU, Charte.BLEU_DOUX);
            case "CONFIRME" -> new Pastille("Confirmé", Charte.VIOLET, Charte.VIOLET_DOUX);
            case "ARRIVE" -> new Pastille("Arrivé", Charte.VERT, Charte.VERT_DOUX);
            case "EN_COURS" -> new Pastille("En cours", Charte.ORANGE, Charte.ORANGE_DOUX);
            case "TERMINE" -> new Pastille("Terminé", Charte.TEXTE_MOYEN, Charte.SURVOL);
            case "ANNULE" -> new Pastille("Annulé", Charte.ROUGE, Charte.ROUGE_DOUX);
            case "ABSENT" -> new Pastille("Absent", Charte.ROUGE, Charte.ROUGE_DOUX);
            default -> new Pastille(s, Charte.TEXTE_MOYEN, Charte.SURVOL);
        };
    }

    public void setFond(Color fond) {
        this.fond = fond;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(fond);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }
}
