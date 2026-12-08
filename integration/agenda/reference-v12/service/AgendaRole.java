package ma.emsi.cabinet.service;

/** Rôle fourni par la session authentifiée lors de l'intégration. */
public enum AgendaRole {
    SECRETAIRE, MEDECIN;

    public boolean peutGererConsultations() { return this == MEDECIN; }

    public void exigerMedecin() {
        if (!peutGererConsultations())
            throw new SecurityException("Action réservée au médecin.");
    }
}
