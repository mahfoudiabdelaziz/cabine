package ma.emsi.cabinet.service.impl.certificat;

import ma.emsi.cabinet.dto.response.certificat.CertificatDto;
import ma.emsi.cabinet.dto.response.certificat.ConsultationOptionDto;
import ma.emsi.cabinet.dto.response.certificat.PatientOptionDto;
import ma.emsi.cabinet.model.entity.certificat.Certificat;
import ma.emsi.cabinet.model.entity.certificat.CertificatDetaille;
import ma.emsi.cabinet.model.entity.certificat.ConsultationReference;
import ma.emsi.cabinet.model.entity.certificat.PatientReference;

/** Conversions entité vers DTO du module Certificats. */
final class CertificatMapper {

    private CertificatMapper() {
    }

    static CertificatDto versDto(CertificatDetaille d) {
        Certificat c = d.certificat();
        PatientReference p = d.patient();
        return new CertificatDto(c.getId(), c.getNumero(), c.getType(), c.getType().libelle(),
                p.id(), p.nomComplet(), p.cin(), p.dateNaissance(), p.sexe(), d.nomMedecin(),
                c.getIdConsultation(), d.dateConsultation(), c.getDateEmission(), c.getDateDebut(), c.getDateFin(),
                c.getNombreJours(), c.getObservations(), c.getStatut(), c.getMotifAnnulation());
    }

    static PatientOptionDto versOption(PatientReference p) {
        return new PatientOptionDto(p.id(), p.nomComplet(), p.cin(), p.dateNaissance());
    }

    static ConsultationOptionDto versOption(ConsultationReference c) {
        return new ConsultationOptionDto(c.id(), c.date(), c.statut());
    }
}
