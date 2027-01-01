package ma.emsi.cabinet.service.ordonnance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.request.ordonnance.LigneOrdonnanceRequest;
import ma.emsi.cabinet.dto.request.ordonnance.OrdonnanceCreateRequest;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.entity.ordonnance.Medicament;
import ma.emsi.cabinet.model.entity.ordonnance.Ordonnance;
import ma.emsi.cabinet.repository.api.ordonnance.MedicamentRepository;
import ma.emsi.cabinet.repository.api.ordonnance.OrdonnanceRepository;
import ma.emsi.cabinet.repository.demo.ConsultationReferenceDeDemonstration;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.impl.ordonnance.OrdonnanceServiceImpl;
import ma.emsi.cabinet.support.Sessions;
import ma.emsi.cabinet.support.TransactionsSansBase;

/**
 * Règles d'émission d'une ordonnance, testées sans base : faux repositories en mémoire et consultations de
 * démonstration (101 et 102 : dr.alami, id 2 ; 103 : dr.bennani, id 4).
 */
class OrdonnanceServiceImplTest {

    private final List<Ordonnance> enregistrees = new ArrayList<>();

    private final OrdonnanceRepository ordonnances = new OrdonnanceRepository() {
        @Override
        public void save(Ordonnance o) {
            o.setId(enregistrees.size() + 1L);
            enregistrees.add(o);
        }

        @Override
        public Optional<Ordonnance> findById(long id) {
            return enregistrees.stream().filter(o -> o.getId() == id).findFirst();
        }

        @Override
        public List<Ordonnance> findByMedecin(long idMedecin) {
            return enregistrees.stream().filter(o -> o.getIdMedecin() == idMedecin).toList();
        }

        @Override
        public List<Ordonnance> findByConsultation(long idConsultation) {
            return enregistrees.stream().filter(o -> o.getIdConsultation() == idConsultation).toList();
        }
    };

    private final Map<Long, Medicament> catalogue = new HashMap<>(Map.of(
            1L, new Medicament(1, "Amoxicilline", "comprimé", "1 g", true),
            5L, new Medicament(5, "Paracétamol", "comprimé", "1 g", true),
            9L, new Medicament(9, "Ancien produit", "sirop", null, false)));

    private final MedicamentRepository medicaments = new MedicamentRepository() {
        @Override
        public List<Medicament> findActifs() {
            return catalogue.values().stream().filter(Medicament::isActif).toList();
        }

        @Override
        public Optional<Medicament> findById(long id) {
            return Optional.ofNullable(catalogue.get(id));
        }
    };

    private OrdonnanceServiceImpl service(SessionService session) {
        return new OrdonnanceServiceImpl(ordonnances, medicaments, new ConsultationReferenceDeDemonstration(),
                session, new TransactionsSansBase());
    }

    private static final LigneOrdonnanceRequest AMOXICILLINE =
            new LigneOrdonnanceRequest(1, "1 comprimé 3 fois par jour", 7, 2);
    private static final LigneOrdonnanceRequest PARACETAMOL =
            new LigneOrdonnanceRequest(5, "1 comprimé si douleur, 3 par jour maximum", 3, 1);

    @Test
    void leMedecinDeLaConsultationEmetUneOrdonnance() {
        var o = service(Sessions.avec(2, Role.MEDECIN))
                .emettre(new OrdonnanceCreateRequest(101, "Revoir dans 7 jours", List.of(AMOXICILLINE, PARACETAMOL)));

        assertTrue(o.numero().startsWith("ORD-"), o.numero());
        assertEquals(101L, o.idConsultation());
        assertEquals(1L, o.idPatient());
        assertEquals("Sara Alami", o.nomPatient());
        assertEquals(2, o.lignes().size());
        assertEquals("Amoxicilline 1 g (comprimé)", o.lignes().get(0).medicament());
        assertEquals(1, enregistrees.size());
    }

    @Test
    void refuseeSiLaConsultationEstAbsente() {
        var service = service(Sessions.avec(2, Role.MEDECIN));

        var erreur = assertThrows(ValidationException.class,
                () -> service.emettre(new OrdonnanceCreateRequest(999, null, List.of(AMOXICILLINE))));
        assertTrue(erreur.getMessage().contains("introuvable"), erreur.getMessage());
        assertTrue(enregistrees.isEmpty());
    }

    @Test
    void refuseeSansMedicament() {
        var service = service(Sessions.avec(2, Role.MEDECIN));

        assertThrows(ValidationException.class, () -> service.emettre(new OrdonnanceCreateRequest(101, null, List.of())));
        assertTrue(enregistrees.isEmpty());
    }

    @Test
    void refuseeSiLeMedicamentEstInconnuOuRetire() {
        var service = service(Sessions.avec(2, Role.MEDECIN));

        assertThrows(ValidationException.class, () -> service.emettre(new OrdonnanceCreateRequest(101, null,
                List.of(new LigneOrdonnanceRequest(42, "1 par jour", 5, 1)))));
        assertThrows(ValidationException.class, () -> service.emettre(new OrdonnanceCreateRequest(101, null,
                List.of(new LigneOrdonnanceRequest(9, "1 par jour", 5, 1)))));
    }

    @Test
    void refuseeSiUnMedicamentFigureDeuxFois() {
        var service = service(Sessions.avec(2, Role.MEDECIN));

        var erreur = assertThrows(ValidationException.class,
                () -> service.emettre(new OrdonnanceCreateRequest(101, null, List.of(AMOXICILLINE, AMOXICILLINE))));
        assertTrue(erreur.getMessage().contains("deux fois"), erreur.getMessage());
    }

    @Test
    void posologieDureeEtQuantiteSontControlees() {
        var service = service(Sessions.avec(2, Role.MEDECIN));

        assertThrows(ValidationException.class, () -> service.emettre(new OrdonnanceCreateRequest(101, null,
                List.of(new LigneOrdonnanceRequest(1, "  ", 7, 1)))));
        assertThrows(ValidationException.class, () -> service.emettre(new OrdonnanceCreateRequest(101, null,
                List.of(new LigneOrdonnanceRequest(1, "1 par jour", 0, 1)))));
        assertThrows(ValidationException.class, () -> service.emettre(new OrdonnanceCreateRequest(101, null,
                List.of(new LigneOrdonnanceRequest(1, "1 par jour", 7, 100)))));
        assertTrue(enregistrees.isEmpty());
    }

    @Test
    void laSecretaireNAccedePasAuxOrdonnances() {
        var service = service(Sessions.avec(3, Role.SECRETAIRE));

        assertThrows(AccessDeniedException.class,
                () -> service.emettre(new OrdonnanceCreateRequest(101, null, List.of(AMOXICILLINE))));
        assertThrows(AccessDeniedException.class, service::ordonnancesDuMedecin);
    }

    @Test
    void unAutreMedecinNePeutPasPrescrireSurLaConsultation() {
        var service = service(Sessions.avec(4, Role.MEDECIN));   // dr.bennani, consultation 101 de dr.alami

        assertThrows(AccessDeniedException.class,
                () -> service.emettre(new OrdonnanceCreateRequest(101, null, List.of(AMOXICILLINE))));
        assertEquals(1, service.consultationsDuMedecin().size(), "dr.bennani ne voit que sa consultation 103");
    }
}
