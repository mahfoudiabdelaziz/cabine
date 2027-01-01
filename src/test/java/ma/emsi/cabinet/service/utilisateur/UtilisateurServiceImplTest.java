package ma.emsi.cabinet.service.utilisateur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.request.utilisateur.UtilisateurCreateRequest;
import ma.emsi.cabinet.dto.request.utilisateur.UtilisateurUpdateRequest;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.entity.utilisateur.Utilisateur;
import ma.emsi.cabinet.service.impl.utilisateur.SessionServiceImpl;
import ma.emsi.cabinet.service.impl.utilisateur.UtilisateurServiceImpl;
import ma.emsi.cabinet.support.FakePasswordEncoder;
import ma.emsi.cabinet.support.InMemoryUtilisateurRepository;
import ma.emsi.cabinet.support.Sessions;
import ma.emsi.cabinet.support.TransactionsSansBase;

/** Gestion des utilisateurs : droits ADMIN, validations, hachage, DTO sans mot de passe. */
class UtilisateurServiceImplTest {

    private InMemoryUtilisateurRepository repository;
    private UtilisateurServiceImpl service;
    private long idAdmin;

    @BeforeEach
    void preparer() {
        repository = new InMemoryUtilisateurRepository();
        Utilisateur admin = new Utilisateur("admin", "hash:Admin2026", "Administrateur", Role.ADMIN);
        repository.save(admin);
        idAdmin = admin.getId();
        service = nouveauService(Sessions.avec(idAdmin, Role.ADMIN));
    }

    private UtilisateurServiceImpl nouveauService(SessionServiceImpl session) {
        return new UtilisateurServiceImpl(repository, new FakePasswordEncoder(), session, new TransactionsSansBase());
    }

    @Test
    void creationHacheLeMotDePasse() {
        UtilisateurDetailsDto u = service.creer(new UtilisateurCreateRequest("dr.alami", "Medecin2026", "Dr Alami", Role.MEDECIN));
        assertEquals("dr.alami", u.login());
        assertTrue(u.actif());
        assertEquals("hash:Medecin2026", repository.hachageDe("dr.alami"));
    }

    @Test
    void leDtoDeReponseNeContientPasDeMotDePasse() {
        boolean champMotDePasse = Arrays.stream(UtilisateurDetailsDto.class.getRecordComponents())
                .anyMatch(c -> c.getName().toLowerCase().contains("passe"));
        assertFalse(champMotDePasse);
    }

    @Test
    void reserveAuRoleAdmin() {
        UtilisateurServiceImpl parSecretaire = nouveauService(Sessions.avec(99, Role.SECRETAIRE));
        assertThrows(AccessDeniedException.class, parSecretaire::lister);
        assertThrows(AccessDeniedException.class, () -> nouveauService(new SessionServiceImpl()).lister());
    }

    @Test
    void validationsDeSaisie() {
        assertThrows(ValidationException.class,
                () -> service.creer(new UtilisateurCreateRequest("a b", "Medecin2026", "X", Role.MEDECIN)));   // login
        assertThrows(ValidationException.class,
                () -> service.creer(new UtilisateurCreateRequest("medecin", "court1", "X", Role.MEDECIN)));    // mot de passe
        assertThrows(ValidationException.class,
                () -> service.creer(new UtilisateurCreateRequest("medecin", "sanschiffre", "X", Role.MEDECIN)));
        assertThrows(ValidationException.class,
                () -> service.creer(new UtilisateurCreateRequest("medecin", "Medecin2026", " ", Role.MEDECIN)));// nom
        assertThrows(ValidationException.class,
                () -> service.creer(new UtilisateurCreateRequest("medecin", "Medecin2026", "X", null)));       // rôle
    }

    @Test
    void loginUnique() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.creer(new UtilisateurCreateRequest("admin", "Autre2026x", "Autre", Role.SECRETAIRE)));
        assertTrue(e.getMessage().contains("déjà utilisé"));
    }

    @Test
    void modificationSansMotDePasseConserveLAncien() {
        UtilisateurDetailsDto u = service.creer(new UtilisateurCreateRequest("sara", "Secret2026", "Sara", Role.SECRETAIRE));
        service.modifier(new UtilisateurUpdateRequest(u.id(), "sara", "Sara Idrissi", Role.SECRETAIRE, true, ""));
        assertEquals("hash:Secret2026", repository.hachageDe("sara"));
        assertEquals("Sara Idrissi", repository.findById(u.id()).orElseThrow().getNomComplet());
        service.modifier(new UtilisateurUpdateRequest(u.id(), "sara", "Sara Idrissi", Role.SECRETAIRE, true, "Nouveau2026"));
        assertEquals("hash:Nouveau2026", repository.hachageDe("sara"));
    }

    @Test
    void lAdminNePeutPasSeDesactiverLuiMeme() {
        assertThrows(ValidationException.class, () -> service.changerStatut(idAdmin, false));
        assertThrows(ValidationException.class,
                () -> service.modifier(new UtilisateurUpdateRequest(idAdmin, "admin", "Administrateur", Role.MEDECIN, true, "")));
    }

    @Test
    void desactivationEtReactivation() {
        UtilisateurDetailsDto u = service.creer(new UtilisateurCreateRequest("sara", "Secret2026", "Sara", Role.SECRETAIRE));
        assertFalse(service.changerStatut(u.id(), false).actif());
        assertTrue(service.changerStatut(u.id(), true).actif());
    }
}
