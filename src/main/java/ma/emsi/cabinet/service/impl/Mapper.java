package ma.emsi.cabinet.service.impl;

import ma.emsi.cabinet.dto.response.ChargeDto;
import ma.emsi.cabinet.dto.response.UtilisateurDetailsDto;
import ma.emsi.cabinet.model.entity.Charge;
import ma.emsi.cabinet.model.entity.Utilisateur;

/**
 * Conversions entité -> DTO.
 * Chaque module ajoute ici (ou dans son propre mapper) les conversions de ses entités.
 * Le mot de passe haché n'est jamais recopié dans un DTO. */
final class Mapper {

    private Mapper() {
    }

    static UtilisateurDetailsDto versDto(Utilisateur u) {
        return new UtilisateurDetailsDto(u.getId(), u.getLogin(), u.getNomComplet(), u.getRole(), u.isActif());
    }

    static ChargeDto versDto(Charge charge) {
        return new ChargeDto(charge.getId(), charge.getDateCharge().toLocalDate(), charge.getTitre(),
                charge.getDescription(), charge.getMontant());
    }
}
