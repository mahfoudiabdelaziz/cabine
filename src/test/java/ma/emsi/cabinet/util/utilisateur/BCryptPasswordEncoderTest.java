package ma.emsi.cabinet.util.utilisateur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Le vrai hachage BCrypt (bibliothèque jbcrypt). */
class BCryptPasswordEncoderTest {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Test
    void hachageVerifiableEtSale() {
        String h1 = encoder.hacher("Admin@2026");
        String h2 = encoder.hacher("Admin@2026");
        assertEquals(60, h1.length());
        assertNotEquals(h1, h2);                         // sel aléatoire : deux hachages différents
        assertTrue(encoder.verifier("Admin@2026", h1));
        assertFalse(encoder.verifier("admin@2026", h1));
    }

    @Test
    void hachageDuCompteDeDemonstration() {
        assertTrue(encoder.verifier("Admin@2026", "$2a$10$bXpRJLb50XCZplFpsl/6se5kOv2Rv8Cp9mhBwIvjSAnsj6ib0dbVe"));
    }

    @Test
    void hachageMalFormeNePlantePas() {
        assertFalse(encoder.verifier("x", "pas-un-hachage"));
        assertFalse(encoder.verifier("x", null));
    }
}
