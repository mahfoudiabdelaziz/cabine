package ma.emsi.cabinet.model.entity.rappel;

/**
 * Résultat d'une tentative de rappel.
 * <ul>
 *   <li>ENVOYE : SMS accepté par le fournisseur.</li>
 *   <li>OUVERT : WhatsApp ouvert avec le message déjà écrit ; la secrétaire appuie elle-même sur Envoyer.</li>
 *   <li>ECHEC : le fournisseur a refusé le SMS (le détail est enregistré).</li>
 * </ul>
 */
public enum StatutRappel {
    ENVOYE("Envoyé"),
    OUVERT("Ouvert dans WhatsApp"),
    ECHEC("Échec");

    private final String libelle;

    StatutRappel(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }

    /** Un rappel envoyé ou ouvert compte comme fait : on ne le refait pas sans le demander. */
    public boolean reussi() {
        return this != ECHEC;
    }
}
