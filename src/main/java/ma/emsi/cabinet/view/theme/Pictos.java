package ma.emsi.cabinet.view.theme;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.Icon;

/** Icônes dessinées : pastille d'initiales (avatar) et icône posée sur un carré coloré. */
public final class Pictos {

    private static final Color[][] TEINTES = {
            {Charte.PRIMAIRE, Charte.PRIMAIRE_DOUX},
            {Charte.BLEU, Charte.BLEU_DOUX},
            {Charte.VIOLET, Charte.VIOLET_DOUX},
            {Charte.ORANGE, Charte.ORANGE_DOUX},
            {Charte.VERT, Charte.VERT_DOUX},
            {Charte.ROUGE, Charte.ROUGE_DOUX},
    };

    private Pictos() {
    }

    /** Initiales d'un nom : « Sara Alami » donne « SA », « Dr Youssef Alami » donne « YA ». */
    public static String initiales(String nom) {
        if (nom == null || nom.isBlank()) {
            return "?";
        }
        String[] mots = nom.trim().replaceFirst("^(?i)(dr|pr)\\.?\\s+", "").split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String m : mots) {
            if (!m.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(m.charAt(0)));
            }
        }
        return sb.toString();
    }

    /** Avatar rond : initiales sur une teinte douce choisie d'après le nom (toujours la même pour un nom). */
    public static Icon avatar(String nom, int taille) {
        Color[] t = TEINTES[Math.floorMod(nom == null ? 0 : nom.hashCode(), TEINTES.length)];
        return new Initiales(initiales(nom), taille, t[0], t[1], false);
    }

    /** Avatar rond en dégradé, pour l'utilisateur connecté. */
    public static Icon avatarDegrade(String nom, int taille) {
        return new Initiales(initiales(nom), taille, Charte.TEXTE_INVERSE, null, true);
    }

    /** Icône centrée sur un carré arrondi coloré (cartes de statistiques, raccourcis). */
    public static Icon badge(Icon icone, Color fond, int taille) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(fond);
                g2.fillRoundRect(x, y, taille, taille, taille / 2, taille / 2);
                g2.dispose();
                icone.paintIcon(c, g, x + (taille - icone.getIconWidth()) / 2, y + (taille - icone.getIconHeight()) / 2);
            }

            @Override
            public int getIconWidth() {
                return taille;
            }

            @Override
            public int getIconHeight() {
                return taille;
            }
        };
    }

    /** Logo de la marque : icône blanche sur un carré en dégradé. */
    public static Icon logo(Icon icone, int taille) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(x, y, Charte.DEGRADE_DEBUT, x + taille, y + taille, Charte.DEGRADE_FIN));
                g2.fillRoundRect(x, y, taille, taille, taille / 2, taille / 2);
                g2.dispose();
                icone.paintIcon(c, g, x + (taille - icone.getIconWidth()) / 2, y + (taille - icone.getIconHeight()) / 2);
            }

            @Override
            public int getIconWidth() {
                return taille;
            }

            @Override
            public int getIconHeight() {
                return taille;
            }
        };
    }

    private record Initiales(String texte, int taille, Color encre, Color fond, boolean degrade) implements Icon {

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (degrade) {
                g2.setPaint(new GradientPaint(x, y, Charte.DEGRADE_DEBUT, x + taille, y + taille, Charte.DEGRADE_FIN));
            } else {
                g2.setColor(fond);
            }
            g2.fillOval(x, y, taille, taille);
            g2.setColor(encre);
            g2.setFont(Charte.police(Font.BOLD, taille * 0.38f));
            FontMetrics fm = g2.getFontMetrics();
            int tx = x + (taille - fm.stringWidth(texte)) / 2;
            int ty = y + (taille - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(texte, tx, ty);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return taille;
        }

        @Override
        public int getIconHeight() {
            return taille;
        }
    }
}
