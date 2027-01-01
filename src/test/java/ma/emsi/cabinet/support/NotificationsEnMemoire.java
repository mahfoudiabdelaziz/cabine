package ma.emsi.cabinet.support;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import ma.emsi.cabinet.model.entity.notification.Notification;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.notification.NotificationRepository;

/** Table notifications en mémoire, avec les mêmes règles de destinataire que la requête SQL. */
public class NotificationsEnMemoire implements NotificationRepository {

    public final List<Notification> lignes = new ArrayList<>();

    @Override
    public void save(Notification n) {
        lignes.add(new Notification(lignes.size() + 1L, n.type(), n.message(), n.role(), n.idDestinataire(),
                n.idEmetteur(), "Émetteur", n.idReference(), LocalDateTime.now(), false));
    }

    @Override
    public List<Notification> pour(long id, Role role, int limite) {
        return miennes(id, role).toList().reversed().stream().limit(limite).toList();
    }

    @Override
    public List<Notification> nonLuesApres(long id, Role role, long apresId, int limite) {
        List<Notification> liste = miennes(id, role).filter(n -> !n.lue() && n.id() > apresId).toList();
        return liste.subList(Math.max(0, liste.size() - limite), liste.size());
    }

    @Override
    public int compterNonLues(long id, Role role) {
        return (int) miennes(id, role).filter(n -> !n.lue()).count();
    }

    @Override
    public boolean marquerLue(long idNotification, long id, Role role) {
        return lire(miennes(id, role).filter(n -> n.id() == idNotification && !n.lue()).toList()) == 1;
    }

    @Override
    public int marquerToutesLues(long id, Role role) {
        return lire(miennes(id, role).filter(n -> !n.lue()).toList());
    }

    private int lire(List<Notification> liste) {
        for (Notification n : liste) {
            lignes.set(lignes.indexOf(n), new Notification(n.id(), n.type(), n.message(), n.role(), n.idDestinataire(),
                    n.idEmetteur(), n.nomEmetteur(), n.idReference(), n.creeeLe(), true));
        }
        return liste.size();
    }

    private Stream<Notification> miennes(long id, Role role) {
        return lignes.stream().filter(n -> n.role() == role)
                .filter(n -> n.idDestinataire() == null || n.idDestinataire() == id)
                .filter(n -> n.idEmetteur() == null || n.idEmetteur() != id);
    }
}
