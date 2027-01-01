package ma.emsi.cabinet.service.rappel;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import ma.emsi.cabinet.model.entity.rappel.Rappel;
import ma.emsi.cabinet.model.entity.rappel.RendezVousARappeler;
import ma.emsi.cabinet.repository.api.rappel.RappelRepository;
import ma.emsi.cabinet.repository.api.rappel.RendezVousRappelRepository;
import ma.emsi.cabinet.service.api.rappel.EnvoiSms;

/** Fausse base et faux fournisseur SMS pour les tests des rappels. */
class RappelsEnMemoire implements RappelRepository, RendezVousRappelRepository, EnvoiSms {

    final Map<Long, RendezVousARappeler> rdvs = new LinkedHashMap<>();
    final List<Rappel> rappels = new ArrayList<>();
    final List<String> smsEnvoyes = new ArrayList<>();
    boolean fournisseurEnPanne;

    void ajouter(long id, LocalDateTime debut, String statut, String telephone) {
        rdvs.put(id, new RendezVousARappeler(id, debut, "Contrôle", statut, id, "Sara", "Alami", telephone,
                "Dr Youssef Alami", null, null, null, null));
    }

    @Override
    public long save(Rappel r) {
        long id = rappels.size() + 1L;
        rappels.add(r.avecId(id));
        return id;
    }

    @Override
    public Optional<Rappel> dernierReussi(long idRdv) {
        return rappels.stream().filter(r -> r.idRdv() == idRdv && r.statut().reussi())
                .max(Comparator.comparing(Rappel::envoyeLe).thenComparing(Rappel::id));
    }

    @Override
    public List<Rappel> parRendezVous(long idRdv) {
        return rappels.stream().filter(r -> r.idRdv() == idRdv).toList();
    }

    @Override
    public List<RendezVousARappeler> aRappeler(LocalDate jour) {
        return rdvs.values().stream()
                .filter(r -> r.debut().toLocalDate().equals(jour))
                .filter(r -> r.statut().equals("PLANIFIE") || r.statut().equals("CONFIRME"))
                .toList();
    }

    @Override
    public Optional<RendezVousARappeler> findById(long idRdv) {
        return Optional.ofNullable(rdvs.get(idRdv));
    }

    @Override
    public Resultat envoyer(String numero, String message) {
        if (fournisseurEnPanne) {
            return Resultat.refuse("Crédit SMS épuisé");
        }
        smsEnvoyes.add(numero + " : " + message);
        return Resultat.accepte("TEST-" + smsEnvoyes.size());
    }

    @Override
    public String description() {
        return "SMS de test";
    }
}
