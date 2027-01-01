package ma.emsi.cabinet.model.entity.rappel;

/** Moyen d'envoi du rappel, choisi par la secrétaire pour chaque patient. */
public enum Canal {
    WHATSAPP("WhatsApp"),
    SMS("SMS");

    private final String libelle;

    Canal(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
