package ma.emsi.cabinet.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.request.LoginRequest;
import ma.emsi.cabinet.dto.response.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.AuthException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.Role;
import ma.emsi.cabinet.model.entity.Utilisateur;
import ma.emsi.cabinet.service.impl.AuthServiceImpl;
import ma.emsi.cabinet.service.impl.SessionServiceImpl;
import ma.emsi.cabinet.support.FakePasswordEncoder;
import ma.emsi.cabinet.support.InMemoryUtilisateurRepository;

/** Authentification, sans base de données (repository en mémoire). */
class AuthServiceImplTest {

    private InMemoryUtilisateurRepository repository;
    private SessionServiceImpl session;
    private AuthServiceImpl service;

    @BeforeEach
    void preparer() {
        repository = new InMemoryUtilisateurRepository();
        session = new SessionServiceImpl();
        service = new AuthServiceImpl(repository, new FakePasswordEncoder(), session);
        repository.save(new Utilisateur("sara", "hash:Secret123", "Sara Idrissi", Role.SECRETAIRE));
    }

    @Test
    void connexionReussieOuvreLaSessionAvecLeRole() {
        UtilisateurDetailsDto u = service.connecter(new LoginRequest("sara", "Secret123"));
        assertEquals("sara", u.login());
        assertTrue(session.aRole(Role.SECRETAIRE));
        assertFalse(session.aRole(Role.ADMIN));
    }

    @Test
    void espacesAutourDuLoginIgnores() {
        assertEquals("sara", service.connecter(new LoginRequest("  sara ", "Secret123")).login());
    }

    @Test
    void mauvaisMotDePasseRefuse() {
        AuthException e = assertThrows(AuthException.class, () -> service.connecter(new LoginRequest("sara", "faux")));
        assertEquals("Login ou mot de passe incorrect.", e.getMessage());
        assertNull(session.getUtilisateur());
    }

    @Test
    void loginInconnuDonneLeMemeMessage() {
        AuthException e = assertThrows(AuthException.class, () -> service.connecter(new LoginRequest("inconnu", "Secret123")));
        assertEquals("Login ou mot de passe incorrect.", e.getMessage());
    }

    @Test
    void compteDesactiveRefuse() {
        Utilisateur u = repository.findByLogin("sara").orElseThrow();
        u.setActif(false);
        repository.update(u);
        assertThrows(AuthException.class, () -> service.connecter(new LoginRequest("sara", "Secret123")));
    }

    @Test
    void champsVidesRefuses() {
        assertThrows(ValidationException.class, () -> service.connecter(new LoginRequest("", "")));
        assertThrows(ValidationException.class, () -> service.connecter(null));
    }

    @Test
    void deconnexionFermeLaSession() {
        service.connecter(new LoginRequest("sara", "Secret123"));
        service.deconnecter();
        assertNull(service.utilisateurConnecte());
    }
}
