package ma.emsi.cabinet.service.impl.rappel;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import ma.emsi.cabinet.dto.request.rappel.EnvoiRappelRequest;
import ma.emsi.cabinet.dto.response.rappel.ApercuMessageDto;
import ma.emsi.cabinet.dto.response.rappel.RappelDto;
import ma.emsi.cabinet.dto.response.rappel.RendezVousRappelDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.rappel.Canal;
import ma.emsi.cabinet.model.entity.rappel.Rappel;
import ma.emsi.cabinet.model.entity.rappel.RendezVousARappeler;
import ma.emsi.cabinet.model.entity.rappel.StatutRappel;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.rappel.RappelRepository;
import ma.emsi.cabinet.repository.api.rappel.RendezVousRappelRepository;
import ma.emsi.cabinet.service.api.cabinet.CabinetService;
import ma.emsi.cabinet.service.api.rappel.EnvoiSms;
import ma.emsi.cabinet.service.api.rappel.RappelService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.util.TelephoneMaroc;

/**
 * Règles des rappels (Abdelaziz).
 * <ul>
 *   <li>Secrétaire ou médecin ; la secrétaire choisit le canal (WhatsApp ou SMS) pour chaque patient.</li>
 *   <li>Seulement les rendez-vous planifiés ou confirmés, et pas encore passés.</li>
 *   <li>Liste du jour : d'aujourd'hui à {@value #JOURS_MAX} jours à l'avance (demain par défaut).</li>
 *   <li>Portable marocain obligatoire (06 ou 07) : un numéro fixe ne reçoit ni SMS ni WhatsApp.</li>
 *   <li>Un seul rappel réussi par rendez-vous, sauf si l'utilisateur demande explicitement de renvoyer.</li>
 *   <li>Message de {@value #MESSAGE_MAX} caractères au plus ; une variable inconnue est refusée.</li>
 *   <li>Chaque tentative est enregistrée, même en cas d'échec du fournisseur SMS.</li>
 *   <li>WhatsApp : le message est préparé dans un lien wa.me ; c'est la secrétaire qui appuie sur Envoyer.</li>
 * </ul>
 */
public class RappelServiceImpl implements RappelService {

    public static final int MESSAGE_MAX = 500;
    public static final int JOURS_MAX = 14;
    private static final Set<String> RAPPELABLES = Set.of("PLANIFIE", "CONFIRME");
    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("dd/MM 'à' HH:mm");

    private final RappelRepository rappels;
    private final RendezVousRappelRepository agenda;
    private final EnvoiSms sms;
    private final SessionService session;
    private final CabinetService cabinet;
    private final String modele;

    public RappelServiceImpl(RappelRepository rappels, RendezVousRappelRepository agenda, EnvoiSms sms,
                             SessionService session, CabinetService cabinet, Properties configuration) {
        this.rappels = rappels;
        this.agenda = agenda;
        this.sms = sms;
        this.session = session;
        this.cabinet = cabinet;
        this.modele = valeur(configuration, "rappel.modele", ModeleMessage.PAR_DEFAUT);
    }

    @Override
    public List<RendezVousRappelDto> aRappeler(LocalDate jour) {
        session.exigerRole(Role.SECRETAIRE, Role.MEDECIN);
        LocalDate aujourdhui = LocalDate.now();
        LocalDate j = jour == null ? aujourdhui.plusDays(1) : jour;
        if (j.isBefore(aujourdhui)) {
            throw new ValidationException("Choisissez aujourd'hui ou une date à venir.");
        }
        if (j.isAfter(aujourdhui.plusDays(JOURS_MAX))) {
            throw new ValidationException("Les rappels se préparent au plus " + JOURS_MAX + " jours à l'avance.");
        }
        return agenda.aRappeler(j).stream().map(RappelServiceImpl::ligne).toList();
    }

    @Override
    public ApercuMessageDto apercu(long idRdv, String modeleSaisi) {
        session.exigerRole(Role.SECRETAIRE, Role.MEDECIN);
        String texte = message(modeleSaisi, charger(idRdv));
        return new ApercuMessageDto(texte, texte.length(), ModeleMessage.nombreDeSms(texte));
    }

    @Override
    public RappelDto envoyer(EnvoiRappelRequest r) {
        UtilisateurDetailsDto utilisateur = session.exigerRole(Role.SECRETAIRE, Role.MEDECIN);
        if (r == null) {
            throw new ValidationException("Aucune donnée saisie.");
        }
        if (r.canal() == null) {
            throw new ValidationException("Choisissez WhatsApp ou SMS.");
        }
        RendezVousARappeler rdv = charger(r.idRdv());
        if (!RAPPELABLES.contains(rdv.statut())) {
            throw new ValidationException("Le rendez-vous de " + rdv.nomPatient() + " est « " + rdv.statut()
                    + " » : pas de rappel.");
        }
        LocalDateTime maintenant = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        if (!rdv.debut().isAfter(maintenant)) {
            throw new ValidationException("Le rendez-vous de " + rdv.nomPatient() + " est déjà passé.");
        }
        String numero = TelephoneMaroc.portable(rdv.telephone()).orElseThrow(() -> new ValidationException(
                "Le numéro de " + rdv.nomPatient() + " (" + (rdv.telephone() == null ? "aucun" : rdv.telephone())
                        + ") n'est pas un portable marocain : corrigez-le dans la fiche patient."));
        if (!r.forcer()) {
            rappels.dernierReussi(rdv.idRdv()).ifPresent(dernier -> {
                throw new ValidationException(rdv.nomPatient() + " a déjà été rappelé(e) le "
                        + dernier.envoyeLe().format(HORODATAGE) + " par " + dernier.nomUtilisateur() + " ("
                        + dernier.canal().libelle() + "). Cochez « Renvoyer » pour envoyer un nouveau rappel.");
            });
        }
        String texte = message(r.modele(), rdv);

        StatutRappel statut;
        String detail;
        String lien = null;
        if (r.canal() == Canal.SMS) {
            EnvoiSms.Resultat res = sms.envoyer(numero, texte);
            statut = res.accepte() ? StatutRappel.ENVOYE : StatutRappel.ECHEC;
            detail = res.detail();
        } else {
            lien = "https://wa.me/" + TelephoneMaroc.pourWhatsApp(numero) + "?text="
                    + URLEncoder.encode(texte, StandardCharsets.UTF_8).replace("+", "%20");
            statut = StatutRappel.OUVERT;
            detail = "Message préparé dans WhatsApp, envoyé par l'utilisateur.";
        }
        Rappel rappel = new Rappel(null, rdv.idRdv(), r.canal(), numero, texte, statut, maintenant, utilisateur.id(),
                utilisateur.nomComplet(), tronquer(detail));
        long id = rappels.save(rappel);
        return new RappelDto(id, rdv.idRdv(), rdv.nomPatient(), r.canal(), statut, texte, numero, lien, maintenant,
                rappel.detail());
    }

    @Override
    public String modeleParDefaut() {
        return modele;
    }

    @Override
    public String fournisseurSms() {
        return sms.description();
    }

    private RendezVousARappeler charger(long idRdv) {
        return agenda.findById(idRdv).orElseThrow(() -> new ValidationException("Rendez-vous introuvable."));
    }

    private String message(String modeleSaisi, RendezVousARappeler rdv) {
        String m = modeleSaisi == null || modeleSaisi.isBlank() ? modele : modeleSaisi;
        String texte = ModeleMessage.rendre(m, rdv, cabinet.entete().nom());
        if (texte.isEmpty()) {
            throw new ValidationException("Le message est vide.");
        }
        if (texte.length() > MESSAGE_MAX) {
            throw new ValidationException("Le message fait " + texte.length() + " caractères : " + MESSAGE_MAX
                    + " au plus.");
        }
        return texte;
    }

    private static RendezVousRappelDto ligne(RendezVousARappeler r) {
        java.util.Optional<String> portable = TelephoneMaroc.portable(r.telephone());
        boolean valide = portable.isPresent();
        String dernier = r.dernierCanal() == null ? null
                : r.dernierCanal().libelle() + " · " + r.dernierStatut().libelle().toLowerCase() + " le "
                        + r.dernierLe().format(HORODATAGE) + " par " + r.dernierPar();
        String affiche = valide ? TelephoneMaroc.affichage(portable.get())
                : r.telephone() == null || r.telephone().isBlank() ? "—" : r.telephone().strip();
        return new RendezVousRappelDto(r.idRdv(), r.debut(), r.nomPatient(), affiche, valide, r.nomMedecin(),
                r.motif(), r.statut(), dernier);
    }

    private static String tronquer(String texte) {
        return texte == null || texte.length() <= 255 ? texte : texte.substring(0, 252) + "…";
    }

    private static String valeur(Properties p, String cle, String defaut) {
        String v = p == null ? null : p.getProperty(cle);
        return v == null || v.isBlank() ? defaut : v.strip();
    }
}
