package ma.emsi.cabinet.view.notification;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.Timer;

import ma.emsi.cabinet.controller.notification.NotificationController;
import ma.emsi.cabinet.dto.response.notification.EtatNotificationsDto;
import ma.emsi.cabinet.dto.response.notification.NotificationDto;
import ma.emsi.cabinet.model.entity.notification.TypeNotification;
import ma.emsi.cabinet.view.langue.Traducteur;
import ma.emsi.cabinet.view.palette.Theme;
import ma.emsi.cabinet.view.palette.Theme.Symbol;
import ma.emsi.cabinet.view.theme.BoutonUI;
import ma.emsi.cabinet.view.theme.Charte;
import ma.emsi.cabinet.view.theme.PanneauDefilant;

/**
 * Cloche de la barre du haut : elle demande toutes les {@value #PERIODE_MS} ms s'il y a du nouveau (autre poste,
 * autre session), affiche le nombre de notifications non lues, annonce les nouvelles et ouvre la liste au clic.
 */
public class ClocheNotifications extends JButton {

    private static final long serialVersionUID = 1L;
    private static final int PERIODE_MS = 4_000;
    private static final int LARGEUR_LISTE = 400;
    private static final int HAUTEUR_LISTE = 430;

    private final transient NotificationController controller;
    private final transient Consumer<NotificationDto> ouvrir;
    private final transient Consumer<TypeNotification> rafraichir;
    private final transient AnnoncesEcran annonces;
    private final Timer horloge = new Timer(PERIODE_MS, e -> demander());
    private final JPopupMenu menu = new JPopupMenu();
    private long derniere;                       // dernière notification déjà annoncée
    private int nonLues;
    private boolean enCours;

    /**
     * @param ouvrir     ouvre l'écran concerné par la notification choisie
     * @param rafraichir recharge l'écran affiché quand une notification le concerne
     */
    public ClocheNotifications(JFrame fenetre, NotificationController controller, Consumer<NotificationDto> ouvrir,
                               Consumer<TypeNotification> rafraichir) {
        super(Theme.symbol(Symbol.BELL, 21, Charte.TEXTE_MOYEN));
        this.controller = controller;
        this.ouvrir = ouvrir;
        this.rafraichir = rafraichir;
        this.annonces = new AnnoncesEcran(fenetre, this::choisir);
        putClientProperty(BoutonUI.VARIANTE, BoutonUI.NU);
        setPreferredSize(new Dimension(42, 40));
        setBorder(BorderFactory.createEmptyBorder());
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("Notifications");
        getAccessibleContext().setAccessibleName("Notifications");
        addActionListener(e -> ouvrirListe());
        horloge.setInitialDelay(600);
        menu.setBorder(BorderFactory.createLineBorder(Charte.BORDURE));
        menu.setBackground(Charte.SURFACE);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        horloge.start();
    }

    @Override
    public void removeNotify() {
        horloge.stop();
        annonces.fermer();
        super.removeNotify();
    }

    public int nonLues() {
        return nonLues;
    }

    private void demander() {
        if (enCours || !isShowing()) {
            return;
        }
        enCours = true;
        long apres = derniere;
        new SwingWorker<EtatNotificationsDto, Void>() {
            @Override
            protected EtatNotificationsDto doInBackground() {
                return controller.etat(apres);
            }

            @Override
            protected void done() {
                enCours = false;
                try {
                    recevoir(get());
                } catch (ExecutionException e) {
                    // base injoignable ou session fermée : la cloche réessaie au prochain tour, sans gêner l'écran
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void recevoir(EtatNotificationsDto etat) {
        if (!isShowing()) {
            return;
        }
        compter(etat.nonLues());
        for (NotificationDto n : etat.nouvelles()) {
            derniere = Math.max(derniere, n.id());
            annonces.afficher(n);
            rafraichir.accept(n.type());
        }
    }

    private void compter(int nombre) {
        nonLues = nombre;
        getAccessibleContext().setAccessibleDescription(nombre + " non lue(s)");
        repaint();
    }

    /** Ouverte depuis la liste ou l'annonce : elle devient lue et l'écran concerné s'affiche. */
    private void choisir(NotificationDto n) {
        menu.setVisible(false);
        enArrierePlan(() -> controller.marquerLue(n.id()), () -> {
            if (!n.lue()) {
                compter(Math.max(0, nonLues - 1));
            }
        });
        ouvrir.accept(n);
    }

    private void toutMarquer() {
        menu.setVisible(false);
        enArrierePlan(controller::marquerToutesLues, () -> compter(0));
    }

    private void ouvrirListe() {
        new SwingWorker<List<NotificationDto>, Void>() {
            @Override
            protected List<NotificationDto> doInBackground() {
                return controller.dernieres();
            }

            @Override
            protected void done() {
                try {
                    montrer(get());
                } catch (ExecutionException e) {
                    montrer(List.of());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void montrer(List<NotificationDto> liste) {
        if (!isShowing()) {
            return;
        }
        annonces.fermer();                                       // la liste remplace les annonces à l'écran
        menu.removeAll();
        JPanel contenu = new JPanel(new BorderLayout());
        contenu.setBackground(Charte.SURFACE);
        JPanel tete = new JPanel(new BorderLayout());
        tete.setOpaque(false);
        tete.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Charte.BORDURE),
                BorderFactory.createEmptyBorder(12, 16, 10, 10)));
        JLabel titre = new JLabel("Notifications");
        titre.setFont(Charte.gras(16));
        tete.add(titre, BorderLayout.LINE_START);
        if (liste.stream().anyMatch(n -> !n.lue())) {
            JButton tout = new JButton("Tout marquer comme lu");
            tout.putClientProperty(BoutonUI.VARIANTE, BoutonUI.NU);
            tout.setForeground(Charte.PRIMAIRE);
            tout.setFont(Charte.gras(12));
            tout.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            tout.addActionListener(e -> toutMarquer());
            tete.add(tout, BorderLayout.LINE_END);
        }
        contenu.add(tete, BorderLayout.NORTH);
        if (liste.isEmpty()) {
            JLabel vide = new JLabel("Aucune notification pour le moment.", SwingConstants.CENTER);
            vide.setForeground(Charte.TEXTE_DOUX);
            vide.setPreferredSize(new Dimension(LARGEUR_LISTE, 110));
            contenu.add(vide, BorderLayout.CENTER);
        } else {
            JPanel lignes = new PanneauDefilant();
            lignes.setLayout(new BoxLayout(lignes, BoxLayout.Y_AXIS));
            lignes.setBackground(Charte.SURFACE);
            LocalDateTime maintenant = LocalDateTime.now();
            liste.forEach(n -> lignes.add(ligne(n, maintenant)));
            JScrollPane defilement = new JScrollPane(lignes);
            defilement.setBorder(null);
            defilement.getVerticalScrollBar().setUnitIncrement(18);
            defilement.setPreferredSize(new Dimension(LARGEUR_LISTE,
                    Math.min(HAUTEUR_LISTE, 12 + liste.size() * 86)));
            contenu.add(defilement, BorderLayout.CENTER);
        }
        menu.add(contenu);
        menu.applyComponentOrientation(getComponentOrientation());
        menu.pack();
        int x = getComponentOrientation().isLeftToRight() ? getWidth() - menu.getPreferredSize().width : 0;
        menu.show(this, x, getHeight() + 8);
    }

    private JPanel ligne(NotificationDto n, LocalDateTime maintenant) {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        Color fond = n.lue() ? Charte.SURFACE : Charte.PRIMAIRE_DOUX;
        p.setBackground(fond);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Charte.BORDURE),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 86));
        p.setPreferredSize(new Dimension(LARGEUR_LISTE - 20, 86));
        p.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        p.add(new JLabel(StyleNotification.icone(n.type(), 38)), BorderLayout.LINE_START);
        JPanel textes = new JPanel(new BorderLayout(0, 2));
        textes.setOpaque(false);
        JPanel haut = new JPanel(new BorderLayout(8, 0));
        haut.setOpaque(false);
        JLabel titre = new JLabel(n.titre());
        titre.setFont(Charte.police(n.lue() ? Font.PLAIN : Font.BOLD, 13));
        haut.add(titre, BorderLayout.CENTER);
        JLabel quand = new JLabel(StyleNotification.anciennete(n.creeeLe(), maintenant));
        quand.setFont(Charte.police(Font.PLAIN, 11));
        quand.setForeground(Charte.TEXTE_DOUX);
        haut.add(quand, BorderLayout.LINE_END);
        textes.add(haut, BorderLayout.NORTH);
        JTextArea texte = new JTextArea(Traducteur.t(n.message()));
        texte.setEditable(false);
        texte.setFocusable(false);
        texte.setLineWrap(true);
        texte.setWrapStyleWord(true);
        texte.setOpaque(false);
        texte.setBorder(null);
        texte.setFont(Charte.police(Font.PLAIN, 12));
        texte.setForeground(Charte.TEXTE_MOYEN);
        texte.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        textes.add(texte, BorderLayout.CENTER);
        p.add(textes, BorderLayout.CENTER);
        MouseAdapter souris = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                choisir(n);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                p.setBackground(Charte.SURVOL);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                p.setBackground(fond);
            }
        };
        p.addMouseListener(souris);
        texte.addMouseListener(souris);
        return p;
    }

    private static void enArrierePlan(Runnable travail, Runnable apres) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                travail.run();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    apres.run();
                } catch (ExecutionException e) {
                    // la notification restera « non lue » : sans conséquence
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (nonLues == 0) {
            return;
        }
        String texte = nonLues > 9 ? "9+" : Integer.toString(nonLues);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(Charte.gras(11));
        FontMetrics fm = g2.getFontMetrics();
        int h = 18;
        int l = Math.max(h, fm.stringWidth(texte) + 9);
        int x = getWidth() / 2 + 1;
        int y = 2;
        g2.setColor(Charte.SURFACE);
        g2.fillRoundRect(x - 2, y - 2, l + 4, h + 4, h + 4, h + 4);
        g2.setColor(Charte.ROUGE);
        g2.fillRoundRect(x, y, l, h, h, h);
        g2.setColor(Charte.TEXTE_INVERSE);
        g2.drawString(texte, x + (l - fm.stringWidth(texte)) / 2, y + (h - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}
