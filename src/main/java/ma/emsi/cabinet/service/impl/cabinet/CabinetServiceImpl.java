package ma.emsi.cabinet.service.impl.cabinet;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;

import ma.emsi.cabinet.dto.request.cabinet.CabinetRequest;
import ma.emsi.cabinet.dto.response.cabinet.CabinetDto;
import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.cabinet.Cabinet;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.cabinet.CabinetRepository;
import ma.emsi.cabinet.service.api.cabinet.CabinetService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.util.Validation;

/**
 * Règles du cabinet (Abdelaziz) :
 * <ul>
 *   <li>seul l'administrateur crée et configure le cabinet ; il n'y en a qu'un ;</li>
 *   <li>nom, adresse, ville et téléphone obligatoires ; e-mail et ICE (15 chiffres) facultatifs mais vérifiés ;</li>
 *   <li>fermeture après ouverture, au moins un jour ouvert, durée de rendez-vous de 15 à 120 minutes ;</li>
 *   <li>les horaires s'appliquent aux nouveaux rendez-vous et aux rendez-vous déplacés.</li>
 * </ul>
 */
public class CabinetServiceImpl implements CabinetService {

    /** Durées proposées pour un rendez-vous, en minutes. */
    public static final List<Integer> DUREES = List.of(15, 30, 45, 60, 90, 120);
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final CabinetRepository cabinets;
    private final SessionService session;
    private final EnteteCabinetDto parDefaut;

    public CabinetServiceImpl(CabinetRepository cabinets, SessionService session, Properties configuration) {
        this.cabinets = cabinets;
        this.session = session;
        this.parDefaut = new EnteteCabinetDto(
                valeur(configuration, "cabinet.nom", "Cabinet dentaire DentalSoft"),
                valeur(configuration, "cabinet.adresse", ""),
                valeur(configuration, "cabinet.telephone", ""),
                valeur(configuration, "cabinet.ville", "Rabat"));
    }

    @Override
    public Optional<CabinetDto> trouver() {
        session.exigerRole(Role.values());
        return cabinets.trouver().map(CabinetServiceImpl::versDto);
    }

    @Override
    public CabinetDto enregistrer(CabinetRequest r) {
        session.exigerRole(Role.ADMIN);
        if (r == null) {
            throw new ValidationException("Aucune donnée saisie.");
        }
        String nom = Validation.texteObligatoire(r.nom(), "Le nom du cabinet", 120);
        String adresse = Validation.texteObligatoire(r.adresse(), "L'adresse", 255);
        String ville = Validation.texteObligatoire(r.ville(), "La ville", 80);
        String telephone = telephone(r.telephone());
        String email = email(r.email());
        String ice = ice(r.ice());
        if (r.ouverture() == null || r.fermeture() == null || !r.fermeture().isAfter(r.ouverture())) {
            throw new ValidationException("L'heure de fermeture doit être après l'heure d'ouverture.");
        }
        if (r.joursOuverts() == null || r.joursOuverts().isEmpty()) {
            throw new ValidationException("Cochez au moins un jour d'ouverture.");
        }
        if (!DUREES.contains(r.dureeRdv())) {
            throw new ValidationException("Choisissez la durée d'un rendez-vous dans la liste.");
        }
        Long id = cabinets.trouver().map(Cabinet::id).orElse(null);
        return versDto(cabinets.enregistrer(new Cabinet(id, nom, adresse, ville, telephone, email, ice,
                r.ouverture(), r.fermeture(), r.joursOuverts(), r.dureeRdv())));
    }

    @Override
    public EnteteCabinetDto entete() {
        return cabinets.trouver()
                .map(c -> new EnteteCabinetDto(c.nom(), c.adresse(), c.telephone(), c.ville(),
                        c.email() == null ? "" : c.email(), c.ice() == null ? "" : c.ice()))
                .orElse(parDefaut);
    }

    @Override
    public void verifierOuverture(LocalDateTime debut, LocalDateTime fin) {
        if (debut == null || fin == null) {
            return;                                                  // dates manquantes : refusées par l'agenda
        }
        cabinets.trouver().ifPresent(c -> {
            DayOfWeek jour = debut.getDayOfWeek();
            if (!c.ouvertLe(jour)) {
                throw new ValidationException("Le cabinet est fermé le "
                        + jour.getDisplayName(TextStyle.FULL, Locale.FRENCH) + ".");
            }
            if (!c.horairesRespectes(debut, fin)) {
                throw new ValidationException("Le cabinet est ouvert de " + c.ouverture().format(HEURE) + " à "
                        + c.fermeture().format(HEURE) + ".");
            }
        });
    }

    /** Numéro marocain, fixe ou portable : 05, 06, 07 ou 08, ou +212. */
    private static String telephone(String saisi) {
        String t = Validation.texteObligatoire(saisi, "Le téléphone", 20);
        String chiffres = t.replaceAll("[\\s.\\-()]", "");
        if (!chiffres.matches("(0|\\+212|00212)[5-8]\\d{8}")) {
            throw new ValidationException("Téléphone invalide : 10 chiffres, par exemple 05 37 12 34 56.");
        }
        return t;
    }

    private static String email(String saisi) {
        String e = Validation.texteFacultatif(saisi, "L'e-mail", 190);
        if (e != null && !e.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s.]{2,}")) {
            throw new ValidationException("Adresse e-mail invalide.");
        }
        return e;
    }

    private static String ice(String saisi) {
        String i = Validation.texteFacultatif(saisi, "L'ICE", 30);
        if (i == null) {
            return null;
        }
        String chiffres = i.replace(" ", "");
        if (!chiffres.matches("\\d{15}")) {
            throw new ValidationException("L'ICE contient exactement 15 chiffres.");
        }
        return chiffres;
    }

    private static CabinetDto versDto(Cabinet c) {
        return new CabinetDto(c.id(), c.nom(), c.adresse(), c.ville(), c.telephone(), c.email(), c.ice(),
                c.ouverture(), c.fermeture(), c.joursOuverts(), c.dureeRdv());
    }

    private static String valeur(Properties p, String cle, String parDefaut) {
        String v = p.getProperty(cle);
        return v == null || v.isBlank() ? parDefaut : v.trim();
    }
}
