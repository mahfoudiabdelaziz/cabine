package ma.emsi.cabinet.dto.response.certificat;

/** En-tête imprimé sur les certificats (clés cabinet.* de application.properties). */
public record EnteteCabinetDto(String nom, String adresse, String telephone, String ville) {
}
