package ma.emsi.cabinet.util;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

/**
 * Écrit un fichier PDF A4 sans bibliothèque : chaque page est une image JPEG de la page imprimée.
 * Sert au bouton « Enregistrer en PDF », quand le poste n'a pas d'imprimante PDF.
 */
public final class PdfImages {

    public static final double LARGEUR_A4 = 595.28;            // en points (1/72 de pouce)
    public static final double HAUTEUR_A4 = 841.89;

    private PdfImages() {
    }

    public static void ecrire(Path fichier, List<BufferedImage> pages) throws IOException {
        if (pages.isEmpty()) {
            throw new IOException("Document vide");
        }
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> positions = new ArrayList<>();
        texte(pdf, "%PDF-1.4\n%\u00e2\u00e3\u00cf\u00d3\n");
        StringBuilder enfants = new StringBuilder();
        for (int i = 0; i < pages.size(); i++) {
            enfants.append(3 + 3 * i).append(" 0 R ");
        }
        objet(pdf, positions, "<< /Type /Catalog /Pages 2 0 R >>");
        objet(pdf, positions, "<< /Type /Pages /Count " + pages.size() + " /Kids [ " + enfants + "] >>");
        for (int i = 0; i < pages.size(); i++) {
            int page = 3 + 3 * i;
            objet(pdf, positions, "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + LARGEUR_A4 + " " + HAUTEUR_A4
                    + "] /Resources << /XObject << /P " + (page + 2) + " 0 R >> >> /Contents " + (page + 1) + " 0 R >>");
            String dessin = "q " + LARGEUR_A4 + " 0 0 " + HAUTEUR_A4 + " 0 0 cm /P Do Q";
            flux(pdf, positions, "", dessin.getBytes(StandardCharsets.ISO_8859_1));
            BufferedImage image = pages.get(i);
            flux(pdf, positions, "/Type /XObject /Subtype /Image /Width " + image.getWidth() + " /Height "
                    + image.getHeight() + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode", jpeg(image));
        }
        int table = pdf.size();
        texte(pdf, "xref\n0 " + (positions.size() + 1) + "\n0000000000 65535 f \n");
        for (int position : positions) {
            texte(pdf, String.format("%010d 00000 n \n", position));
        }
        texte(pdf, "trailer\n<< /Size " + (positions.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + table + "\n%%EOF\n");
        Files.write(fichier, pdf.toByteArray());
    }

    private static void objet(ByteArrayOutputStream pdf, List<Integer> positions, String contenu) throws IOException {
        positions.add(pdf.size());
        texte(pdf, positions.size() + " 0 obj\n" + contenu + "\nendobj\n");
    }

    private static void flux(ByteArrayOutputStream pdf, List<Integer> positions, String entete, byte[] donnees)
            throws IOException {
        positions.add(pdf.size());
        texte(pdf, positions.size() + " 0 obj\n<< " + entete + " /Length " + donnees.length + " >>\nstream\n");
        pdf.write(donnees);
        texte(pdf, "\nendstream\nendobj\n");
    }

    private static byte[] jpeg(BufferedImage image) throws IOException {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        ImageWriter ecrivain = ImageIO.getImageWritersByFormatName("jpeg").next();
        try (ImageOutputStream flux = ImageIO.createImageOutputStream(sortie)) {
            ImageWriteParam reglages = ecrivain.getDefaultWriteParam();
            reglages.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            reglages.setCompressionQuality(0.92f);
            ecrivain.setOutput(flux);
            ecrivain.write(null, new IIOImage(image, null, null), reglages);
        } finally {
            ecrivain.dispose();
        }
        return sortie.toByteArray();
    }

    private static void texte(OutputStream sortie, String texte) throws IOException {
        sortie.write(texte.getBytes(StandardCharsets.ISO_8859_1));
    }
}
