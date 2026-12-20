package ma.emsi.cabinet.dto.response;

public record PersonneOptionDTO(
        long id,
        String nomComplet
) {
    @Override
    public String toString() {
        return nomComplet;
    }
}
