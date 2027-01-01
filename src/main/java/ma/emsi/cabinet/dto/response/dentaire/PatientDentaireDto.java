package ma.emsi.cabinet.dto.response.dentaire;

/** Patient proposé dans la recherche du schéma dentaire. */
public record PatientDentaireDto(long id, String nomComplet, String cin, Integer age) {

    @Override
    public String toString() {
        StringBuilder s = new StringBuilder(nomComplet);
        if (cin != null && !cin.isBlank()) {
            s.append("  ·  ").append(cin);
        }
        if (age != null) {
            s.append("  ·  ").append(age).append(" ans");
        }
        return s.toString();
    }
}
