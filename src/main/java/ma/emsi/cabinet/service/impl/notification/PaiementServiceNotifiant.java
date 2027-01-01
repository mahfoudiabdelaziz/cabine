package ma.emsi.cabinet.service.impl.notification;

import java.util.List;

import ma.emsi.cabinet.dto.request.facturation.PaiementRequest;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.dto.response.facturation.PaiementDto;
import ma.emsi.cabinet.model.entity.notification.TypeNotification;
import ma.emsi.cabinet.repository.api.notification.ParcoursRepository;
import ma.emsi.cabinet.service.api.facturation.PaiementService;
import ma.emsi.cabinet.service.api.notification.NotificationService;
import ma.emsi.cabinet.service.impl.facturation.PaiementServiceImpl;

/** Décorateur des encaissements : le médecin de la consultation apprend que son patient a payé. */
public class PaiementServiceNotifiant implements PaiementService {

    private final PaiementService paiements;
    private final NotificationService notifications;
    private final ParcoursRepository parcours;

    public PaiementServiceNotifiant(PaiementServiceImpl paiements, NotificationService notifications,
                                    ParcoursRepository parcours) {
        this.paiements = paiements;
        this.notifications = notifications;
        this.parcours = parcours;
    }

    @Override
    public FactureDetailsDto encaisser(PaiementRequest requete) {
        FactureDetailsDto facture = paiements.encaisser(requete);
        Annonces.sansBloquer(() -> parcours.medecinDeLaFacture(facture.id()).ifPresent(medecin ->
                notifications.notifierMedecin(medecin, TypeNotification.PAIEMENT_RECU,
                        facture.nomPatient() + " a réglé " + Dirhams.formater(requete.montant()) + " ("
                                + requete.mode().getLibelle() + "). Reste dû : " + Dirhams.formater(facture.resteDu())
                                + ".", facture.id())));
        return facture;
    }

    @Override
    public List<PaiementDto> paiementsDeLaFacture(long idFacture) {
        return paiements.paiementsDeLaFacture(idFacture);
    }
}
