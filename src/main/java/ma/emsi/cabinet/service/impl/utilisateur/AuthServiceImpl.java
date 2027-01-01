package ma.emsi.cabinet.service.impl.utilisateur;

import ma.emsi.cabinet.dto.mapper.utilisateur.UtilisateurMapper;
import ma.emsi.cabinet.dto.request.utilisateur.LoginRequest;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.AuthException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.utilisateur.Utilisateur;
import ma.emsi.cabinet.repository.api.utilisateur.UtilisateurRepository;
import ma.emsi.cabinet.service.api.utilisateur.AuthService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.util.utilisateur.PasswordEncoder;

/** Authentification. Les trois dépendances sont injectées par l'ApplicationContext (constructeur). */
public class AuthServiceImpl implements AuthService {

    /** Même message dans les deux cas : on ne révèle pas si le login existe. */
    static final String MESSAGE_ECHEC = "Login ou mot de passe incorrect.";

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionService session;

    public AuthServiceImpl(UtilisateurRepository utilisateurRepository, PasswordEncoder passwordEncoder,
                           SessionService session) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.session = session;
    }

    @Override
    public UtilisateurDetailsDto connecter(LoginRequest requete) {
        if (requete == null || requete.login() == null || requete.login().isBlank()
                || requete.motDePasse() == null || requete.motDePasse().isEmpty()) {
            throw new ValidationException("Saisissez votre login et votre mot de passe.");
        }
        Utilisateur u = utilisateurRepository.findByLogin(requete.login().strip()).orElse(null);
        if (u == null || !passwordEncoder.verifier(requete.motDePasse(), u.getMotDePasse())) {
            throw new AuthException(MESSAGE_ECHEC);
        }
        if (!u.isActif()) {
            throw new AuthException("Ce compte est désactivé. Contactez l'administrateur.");
        }
        UtilisateurDetailsDto dto = UtilisateurMapper.versDto(u);
        session.ouvrir(dto);
        return dto;
    }

    @Override
    public void deconnecter() {
        session.fermer();
    }

    @Override
    public UtilisateurDetailsDto utilisateurConnecte() {
        return session.getUtilisateur();
    }
}
