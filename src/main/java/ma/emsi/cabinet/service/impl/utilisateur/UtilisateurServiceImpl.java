package ma.emsi.cabinet.service.impl.utilisateur;

import ma.emsi.cabinet.dto.mapper.utilisateur.UtilisateurMapper;
import java.util.List;

import ma.emsi.cabinet.config.TransactionManager;
import ma.emsi.cabinet.dto.request.utilisateur.UtilisateurCreateRequest;
import ma.emsi.cabinet.dto.request.utilisateur.UtilisateurUpdateRequest;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.entity.utilisateur.Utilisateur;
import ma.emsi.cabinet.repository.api.utilisateur.UtilisateurRepository;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.api.utilisateur.UtilisateurService;
import ma.emsi.cabinet.util.Validation;
import ma.emsi.cabinet.util.utilisateur.PasswordEncoder;

/**
 * Gestion des utilisateurs : réservée à l'ADMIN, validation des saisies, hachage obligatoire du mot de passe.
 * La vérification d'unicité du login et l'écriture sont faites dans la même transaction.
 */
public class UtilisateurServiceImpl implements UtilisateurService {

    private final UtilisateurRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final SessionService session;
    private final TransactionManager transactions;

    public UtilisateurServiceImpl(UtilisateurRepository repository, PasswordEncoder passwordEncoder,
                                  SessionService session, TransactionManager transactions) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.session = session;
        this.transactions = transactions;
    }

    @Override
    public List<UtilisateurDetailsDto> lister() {
        session.exigerRole(Role.ADMIN);
        return repository.findAll().stream().map(UtilisateurMapper::versDto).toList();
    }

    @Override
    public UtilisateurDetailsDto creer(UtilisateurCreateRequest r) {
        session.exigerRole(Role.ADMIN);
        if (r == null) {
            throw new ValidationException("Aucune donnée saisie.");
        }
        String login = Validation.login(r.login());
        String nom = Validation.texteObligatoire(r.nomComplet(), "Le nom complet", 100);
        if (r.role() == null) {
            throw new ValidationException("Le rôle est obligatoire.");
        }
        Validation.motDePasse(r.motDePasse());
        String hachage = passwordEncoder.hacher(r.motDePasse());
        return transactions.executer(() -> {
            if (repository.existsByLogin(login)) {
                throw new ValidationException("Le login « " + login + " » est déjà utilisé.");
            }
            Utilisateur u = new Utilisateur(login, hachage, nom, r.role());
            repository.save(u);
            return UtilisateurMapper.versDto(u);
        });
    }

    @Override
    public UtilisateurDetailsDto modifier(UtilisateurUpdateRequest r) {
        UtilisateurDetailsDto admin = session.exigerRole(Role.ADMIN);
        if (r == null) {
            throw new ValidationException("Aucune donnée saisie.");
        }
        String login = Validation.login(r.login());
        String nom = Validation.texteObligatoire(r.nomComplet(), "Le nom complet", 100);
        if (r.role() == null) {
            throw new ValidationException("Le rôle est obligatoire.");
        }
        boolean nouveauMotDePasse = r.nouveauMotDePasse() != null && !r.nouveauMotDePasse().isEmpty();
        if (nouveauMotDePasse) {
            Validation.motDePasse(r.nouveauMotDePasse());
        }
        return transactions.executer(() -> {
            Utilisateur u = trouver(r.id());
            if (!login.equals(u.getLogin()) && repository.existsByLogin(login)) {
                throw new ValidationException("Le login « " + login + " » est déjà utilisé.");
            }
            if (u.getId() == admin.id() && (!r.actif() || r.role() != Role.ADMIN)) {
                throw new ValidationException("Vous ne pouvez pas désactiver votre propre compte ni retirer votre rôle ADMIN.");
            }
            u.setLogin(login);
            u.setNomComplet(nom);
            u.setRole(r.role());
            u.setActif(r.actif());
            if (nouveauMotDePasse) {
                u.setMotDePasse(passwordEncoder.hacher(r.nouveauMotDePasse()));
            }
            repository.update(u);
            return UtilisateurMapper.versDto(u);
        });
    }

    @Override
    public UtilisateurDetailsDto changerStatut(long id, boolean actif) {
        UtilisateurDetailsDto admin = session.exigerRole(Role.ADMIN);
        Utilisateur u = trouver(id);
        if (u.getId() == admin.id() && !actif) {
            throw new ValidationException("Vous ne pouvez pas désactiver votre propre compte.");
        }
        u.setActif(actif);
        repository.update(u);
        return UtilisateurMapper.versDto(u);
    }

    private Utilisateur trouver(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ValidationException("Utilisateur introuvable (id " + id + ")."));
    }
}
