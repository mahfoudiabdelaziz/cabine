package ma.emsi.cabinet.support;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ma.emsi.cabinet.model.entity.facturation.Facture;
import ma.emsi.cabinet.model.entity.facturation.Paiement;
import ma.emsi.cabinet.model.entity.facturation.StatutFacture;
import ma.emsi.cabinet.repository.api.facturation.FactureRepository;
import ma.emsi.cabinet.repository.api.facturation.PaiementRepository;

/** Faux repositories de facturation en mémoire, qui partagent leurs données (comme les tables). */
public final class FacturationEnMemoire {

    public final List<Facture> factures = new ArrayList<>();
    public final List<Paiement> paiements = new ArrayList<>();

    public final FactureRepository factureRepository = new FactureRepository() {
        @Override
        public void save(Facture f) {
            f.setId(factures.size() + 1L);
            factures.add(f);
        }

        @Override
        public Optional<Facture> findById(long id) {
            return factures.stream().filter(f -> f.getId() == id).findFirst().map(this::avecMontantPaye);
        }

        @Override
        public List<Facture> findAll() {
            return factures.stream().map(this::avecMontantPaye).toList();
        }

        @Override
        public boolean existsByConsultation(long idConsultation) {
            return factures.stream().anyMatch(f -> f.getIdConsultation() == idConsultation);
        }

        @Override
        public boolean verrouiller(long id) {
            return factures.stream().anyMatch(f -> f.getId() == id);
        }

        @Override
        public void updateStatut(long id, StatutFacture statut) {
            factures.stream().filter(f -> f.getId() == id).forEach(f -> f.setStatut(statut));
        }

        @Override
        public void deleteById(long id) {
            factures.removeIf(f -> f.getId() == id);
        }

        private Facture avecMontantPaye(Facture f) {
            f.setMontantPaye(paiementRepository.totalPaye(f.getId()));
            return f;
        }
    };

    public final PaiementRepository paiementRepository = new PaiementRepository() {
        @Override
        public void save(Paiement p) {
            p.setId(paiements.size() + 1L);
            paiements.add(p);
        }

        @Override
        public List<Paiement> findByFacture(long idFacture) {
            return paiements.stream().filter(p -> p.getIdFacture() == idFacture).toList();
        }

        @Override
        public BigDecimal totalPaye(long idFacture) {
            return findByFacture(idFacture).stream().map(Paiement::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    };
}
