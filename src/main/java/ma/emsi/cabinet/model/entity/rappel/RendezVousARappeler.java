package ma.emsi.cabinet.model.entity.rappel;

import java.time.LocalDateTime;

/**
 * Rendez-vous lu dans l'agenda (table rendez_vous de Souhaila), avec le patient, le médecin
 * et le dernier rappel réussi s'il y en a un.
 * @param dernierCanal null si le patient n'a jamais été rappelé pour ce rendez-vous
 */
public record RendezVousARappeler(long idRdv, LocalDateTime debut, String motif, String statut, long idPatient,
                                  String prenom, String nom, String telephone, String nomMedecin,
                                  Canal dernierCanal, StatutRappel dernierStatut, LocalDateTime dernierLe,
                                  String dernierPar) {

    /** « Prénom Nom », comme on s'adresse au patient dans le message. */
    public String nomPatient() {
        String p = prenom == null ? "" : prenom.strip();
        String n = nom == null ? "" : nom.strip();
        return (p + " " + n).strip();
    }
}
