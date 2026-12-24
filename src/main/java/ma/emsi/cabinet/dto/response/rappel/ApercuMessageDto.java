package ma.emsi.cabinet.dto.response.rappel;

/** Message tel que le patient le recevra, avec sa longueur et le nombre de SMS qu'il occupe. */
public record ApercuMessageDto(String texte, int caracteres, int sms) {
}
