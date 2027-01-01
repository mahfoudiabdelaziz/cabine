package ma.emsi.cabinet.service.impl;

import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.model.entity.utilisateur.Role;

import ma.emsi.cabinet.service.api.IRendezVousService;

import ma.emsi.cabinet.repository.api.IRendezVousRepository;
import ma.emsi.cabinet.model.entity.RendezVous;
import java.util.List;
import java.time.LocalDateTime;
import ma.emsi.cabinet.dto.response.RendezVousDTO;
import ma.emsi.cabinet.dto.response.RendezVousPatientDto;
import ma.emsi.cabinet.dto.response.SalleAttenteDto;
import ma.emsi.cabinet.service.impl.RendezVousMapper;

public class RendezVousServiceImpl
        implements IRendezVousService {

    private final IRendezVousRepository dao;
    private final SessionService session;
    public RendezVousServiceImpl(IRendezVousRepository dao, SessionService session) { this.dao = dao; this.session = session; }

    // Vérifier les dates
    private void verifierDates(LocalDateTime debut,
                               LocalDateTime fin) {

        if (debut == null || fin == null) {
            throw new IllegalArgumentException(
                    "Les dates sont obligatoires");
        }

        if (!fin.isAfter(debut)) {
            throw new IllegalArgumentException(
                    "La fin doit être après le début");
        }
    }

    // Vérifier la disponibilité
    @Override
    public boolean estDisponible(
            long idMedecin,
            LocalDateTime debut,
            LocalDateTime fin) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (idMedecin <= 0) {
            throw new IllegalArgumentException(
                    "Médecin invalide");
        }

        verifierDates(debut, fin);

        return !dao.existeChevauchement(
                idMedecin, debut, fin, 0);
    }

    // Planifier un rendez-vous
    @Override
    public void planifier(RendezVous rdv) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (rdv == null) {
            throw new IllegalArgumentException(
                    "Rendez-vous obligatoire");
        }

        if (rdv.getIdPatient() <= 0 ||
                rdv.getIdMedecin() <= 0) {

            throw new IllegalArgumentException(
                    "Patient ou médecin invalide");
        }

        verifierDates(rdv.getDebut(), rdv.getFin());

        if (rdv.getDebut().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Impossible de réserver dans le passé");
        }

        if (rdv.getMotif() != null && rdv.getMotif().length() > 255) {
            throw new IllegalArgumentException("Le motif dépasse 255 caractères.");
        }
        dao.ajouter(rdv);
    }

    @Override
    public boolean deplacer(
            long idRdv,
            LocalDateTime debut,
            LocalDateTime fin) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        verifierDates(debut, fin);

        if (debut.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Date passée interdite");
        }

        if (idRdv <= 0) throw new IllegalArgumentException("Rendez-vous invalide");
        return dao.deplacer(idRdv, debut, fin);
    }

    // ENREGISTRER L'ARRIVEE
    @Override
    public boolean enregistrerArrivee(long idRdv) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (idRdv <= 0) {
            throw new IllegalArgumentException(
                    "Rendez-vous invalide");
        }

        return dao.enregistrerArrivee(idRdv);
    }

    // AFFICHER LA FILE D'ATTENTE
    @Override
    public List<RendezVous> afficherFileAttente() {
        Long medecin = medecinDeLaSalle();
        return dao.afficherFileAttente().stream()
                .filter(r -> medecin == null || r.getIdMedecin() == medecin.longValue()).toList();
    }

    // La vue ne choisit jamais l'identité du médecin connecté.
    private Long medecinDeLaSalle() {
        var utilisateur = session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        return utilisateur.role() == Role.MEDECIN ? utilisateur.id() : null;
    }

    @Override
    public SalleAttenteDto lireSalle() {
        return dao.lireSalle(medecinDeLaSalle());
    }

    @Override
    public int compterEnAttente() {
        return dao.compterEnAttente(medecinDeLaSalle());
    }

    // COMMENCER UNE CONSULTATION
    @Override
    public boolean commencerConsultation(long idRdv) {
        long medecinConnecte = session.exigerRole(Role.MEDECIN).id();

        if (idRdv <= 0) {
            throw new IllegalArgumentException(
                    "Rendez-vous invalide");
        }

        return dao.commencerConsultation(idRdv, medecinConnecte);
    }

    // CONFIRMER UN RDV
    @Override
    public boolean confirmer(long idRdv) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (idRdv <= 0) {
            throw new IllegalArgumentException(
                    "Rendez-vous invalide");
        }

        return dao.confirmer(idRdv);
    }

    // ANNULER UN RDV
    @Override
    public boolean annuler(long idRdv) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (idRdv <= 0) {
            throw new IllegalArgumentException(
                    "Rendez-vous invalide");
        }

        return dao.annuler(idRdv);
    }

    // PLANIFIER A PARTIR DU DTO
    @Override
    public void planifierDTO(RendezVousDTO dto) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (dto == null) {
            throw new IllegalArgumentException(
                    "Rendez-vous obligatoire");
        }

        planifier(RendezVousMapper.versModel(dto));
    }

    // LISTER LES RENDEZ-VOUS
    @Override
    public List<RendezVousDTO> listerRendezVous() {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        return dao.afficherTous()
                .stream()
                .map(RendezVousMapper::versDTO)
                .toList();
    }

    @Override
    public List<RendezVousPatientDto> listerParPatient(long idPatient) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        if (idPatient <= 0) throw new IllegalArgumentException("Patient invalide.");
        return dao.listerParPatient(idPatient);
    }

    // LISTER LA FILE D'ATTENTE
    @Override
    public List<RendezVousDTO> listerFileAttente() {
        return afficherFileAttente()
                .stream()
                .map(RendezVousMapper::versDTO)
                .toList();
    }
    // MARQUER UN PATIENT ABSENT
    @Override
    public boolean marquerAbsent(long idRdv) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);

        if (idRdv <= 0) {
            throw new IllegalArgumentException(
                    "Rendez-vous invalide");
        }

        return dao.marquerAbsent(idRdv);
    }

    // TERMINER UNE CONSULTATION
    @Override
    public boolean terminerConsultation(long idRdv) {
        session.exigerRole(Role.MEDECIN);
        // Le module M3 clôture la consultation et son rendez-vous dans la même transaction.
        throw new IllegalArgumentException("Clôturez la consultation dans le module Consultations.");
    }

}
