package ma.emsi.cabinet.model.entity.notification;

/** Événements du parcours du patient annoncés d'une session à l'autre. */
public enum TypeNotification {
    PATIENT_ARRIVE("Patient arrivé"),
    PATIENT_APPELE("Patient appelé"),
    SITUATION_FINANCIERE("Situation financière mise à jour"),
    PAIEMENT_RECU("Paiement reçu");

    private final String libelle;

    TypeNotification(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }
}
