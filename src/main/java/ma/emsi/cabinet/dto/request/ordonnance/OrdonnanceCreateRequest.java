package ma.emsi.cabinet.dto.request.ordonnance;

import java.util.List;

/** Données du formulaire « Nouvelle ordonnance ». Le patient et le médecin viennent de la consultation choisie. */
public record OrdonnanceCreateRequest(long idConsultation, String remarques, List<LigneOrdonnanceRequest> lignes) {
}
