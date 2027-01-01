package ma.emsi.cabinet.service.impl;

import ma.emsi.cabinet.dto.response.ChargeDto;
import ma.emsi.cabinet.model.entity.Charge;

/**
 * Conversions entité -> DTO.
 * Chaque module ajoute ici (ou dans son propre mapper, ex. dto/mapper/utilisateur) les conversions de ses entités.
 * Le mot de passe haché n'est jamais recopié dans un DTO. */
final class Mapper {

    private Mapper() {
    }

    static ChargeDto versDto(Charge charge) {
        return new ChargeDto(charge.getId(), charge.getDateCharge().toLocalDate(), charge.getTitre(),
                charge.getDescription(), charge.getMontant());
    }
}
