package ma.alphapharmacie.utils;

import ma.alphapharmacie.model.LigneVente;
import ma.alphapharmacie.model.Vente;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.DeflaterOutputStream;

/** Produit une facture A4 et reprend la composition orange/violette du modèle fourni. */
public final class FacturePdf {
    private static final int LIGNES_PAR_PAGE = 12;
    private static final String ORANGE = "1 0.55 0 rg";
    private static final String VIOLET = "0.42 0.18 0.63 rg";

    private FacturePdf() { }

    public static void enregistrer(Path destination, Vente vente, List<LigneVente> lignes) throws IOException {
        List<List<LigneVente>> pages = new ArrayList<>();
        for (int i = 0; i < lignes.size(); i += LIGNES_PAR_PAGE) {
            pages.add(lignes.subList(i, Math.min(lignes.size(), i + LIGNES_PAR_PAGE)));
        }
        if (pages.isEmpty()) pages.add(List.of());

        byte[] logo = imageLogoPdf();
        List<byte[]> fluxPages = new ArrayList<>();
        for (int page = 0; page < pages.size(); page++) {
            fluxPages.add(contenu(vente, pages.get(page), page, pages.size()).getBytes(StandardCharsets.ISO_8859_1));
        }

        // Objets PDF : catalogue, pages, Helvetica, logo, puis une page et son flux par feuille.
        int nombreObjets = 5 + pages.size() * 2;
        List<byte[]> objets = new ArrayList<>();
        objets.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
        StringBuilder kids = new StringBuilder("<< /Type /Pages /Count ").append(pages.size()).append(" /Kids [");
        for (int i = 0; i < pages.size(); i++) kids.append(6 + i * 2).append(" 0 R ");
        kids.append("] >>");
        objets.add(ascii(kids.toString()));
        objets.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"));
        objets.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>"));
        objets.add(objetImage(logo, 1023, 351));

        for (int i = 0; i < pages.size(); i++) {
            int pageId = 6 + i * 2;
            int streamId = pageId + 1;
            objets.add(ascii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                    + "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> /XObject << /Logo 5 0 R >> >> "
                    + "/Contents " + streamId + " 0 R >>"));
            byte[] stream = fluxPages.get(i);
            ByteArrayOutputStream wrapped = new ByteArrayOutputStream();
            wrapped.writeBytes(ascii("<< /Length " + stream.length + " >>\nstream\n"));
            wrapped.writeBytes(stream);
            wrapped.writeBytes(ascii("\nendstream"));
            objets.add(wrapped.toByteArray());
        }

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        pdf.writeBytes(ascii("%PDF-1.4\n% Alpha Pharmacy invoice\n"));
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);
        for (int i = 0; i < objets.size(); i++) {
            offsets.add(pdf.size());
            pdf.writeBytes(ascii((i + 1) + " 0 obj\n"));
            pdf.writeBytes(objets.get(i));
            pdf.writeBytes(ascii("\nendobj\n"));
        }
        int xref = pdf.size();
        pdf.writeBytes(ascii("xref\n0 " + (nombreObjets + 1) + "\n0000000000 65535 f \n"));
        for (int i = 1; i < offsets.size(); i++) {
            pdf.writeBytes(ascii(String.format(Locale.ROOT, "%010d 00000 n \n", offsets.get(i))));
        }
        pdf.writeBytes(ascii("trailer\n<< /Size " + (nombreObjets + 1)
                + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF"));
        Files.write(destination, pdf.toByteArray());
    }

    private static byte[] imageLogoPdf() throws IOException {
        String resource = "/ma/alphapharmacie/view/assets/alpha-pharmacy-logo-dark.png";
        BufferedImage source;
        try (InputStream input = FacturePdf.class.getResourceAsStream(resource)) {
            if (input == null) throw new IOException("Le logo Alpha Pharmacy est introuvable.");
            source = ImageIO.read(input);
        }
        ByteArrayOutputStream raw = new ByteArrayOutputStream(source.getWidth() * source.getHeight() * 3);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int pixel = source.getRGB(x, y);
                int alpha = pixel >>> 24;
                int red = compositer(pixel >>> 16 & 0xff, alpha);
                int green = compositer(pixel >>> 8 & 0xff, alpha);
                int blue = compositer(pixel & 0xff, alpha);
                if (red < 112 && green < 112 && blue < 112) {
                    red = 107; green = 47; blue = 160; // Violet du modèle de facture.
                }
                raw.write(red); raw.write(green); raw.write(blue);
            }
        }
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(compressed)) {
            raw.writeTo(deflater);
        }
        return compressed.toByteArray();
    }

    private static int compositer(int couleur, int alpha) {
        return (couleur * alpha + 255 * (255 - alpha)) / 255;
    }

    private static byte[] objetImage(byte[] compressed, int width, int height) {
        ByteArrayOutputStream object = new ByteArrayOutputStream();
        object.writeBytes(ascii("<< /Type /XObject /Subtype /Image /Width " + width + " /Height " + height
                + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /FlateDecode /Length "
                + compressed.length + " >>\nstream\n"));
        object.writeBytes(compressed);
        object.writeBytes(ascii("\nendstream"));
        return object.toByteArray();
    }

    private static String contenu(Vente vente, List<LigneVente> lignes, int numeroPage, int nombrePages) {
        StringBuilder out = new StringBuilder();
        decorations(out);

        texte(out, 372, 794, 22, "FACTURE", "0.42 0.18 0.63", true);
        texte(out, 413, 775, 10, "VTE-" + vente.id(), "0.42 0.18 0.63", true);
        out.append("q 190 0 0 65 328 635 cm /Logo Do Q\n");

        rectangle(out, 371, 577, 158, 38, "0.78 0.76 0.80 RG");
        rectangle(out, 371, 539, 158, 38, "0.78 0.76 0.80 RG");
        texte(out, 376, 598, 8, "N° facture :", "0.43 0.40 0.45", false);
        texte(out, 438, 598, 9, "VTE-" + vente.id(), "0.20 0.18 0.22", true);
        texte(out, 376, 560, 8, "Date :", "0.43 0.40 0.45", false);
        String date = vente.date() == null ? "—" : vente.date().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        texte(out, 438, 560, 8, date, "0.20 0.18 0.22", false);

        texte(out, 65, 545, 9, "CLIENT", "0.42 0.18 0.63", true);
        texte(out, 69, 512, 8, "Client", "0.47 0.44 0.49", true);
        texte(out, 69, 496, 9, vente.nomClient() == null ? "CLIENT comptoir" : vente.nomClient(), "0.18 0.16 0.19", true);
        texte(out, 69, 473, 8, "Enregistrée par", "0.47 0.44 0.49", true);
        texte(out, 69, 457, 9, vente.loginUtilisateur(), "0.18 0.16 0.19", false);

        int tableTop = 435;
        rectangleRempli(out, 65, tableTop - 28, 465, 28, "1 0.55 0");
        texte(out, 72, tableTop - 18, 8, "MÉDICAMENT", "1 1 1", true);
        texte(out, 304, tableTop - 18, 8, "PRIX", "1 1 1", true);
        texte(out, 381, tableTop - 18, 8, "QTÉ", "1 1 1", true);
        texte(out, 445, tableTop - 18, 8, "TOTAL", "1 1 1", true);
        int y = tableTop - 49;
        for (int i = 0; i < lignes.size(); i++) {
            LigneVente ligne = lignes.get(i);
            if (i % 2 == 0) rectangleRempli(out, 65, y - 9, 465, 21, "0.97 0.96 0.98");
            texte(out, 72, y, 8, limiter(ligne.nomMedicament(), 38), "0.17 0.16 0.18", false);
            texte(out, 304, y, 8, montant(ligne.prixUnitaire()), "0.17 0.16 0.18", false);
            texte(out, 385, y, 8, Integer.toString(ligne.quantite()), "0.17 0.16 0.18", false);
            texte(out, 445, y, 8, montant(ligne.sousTotal()), "0.17 0.16 0.18", false);
            out.append("0.84 0.83 0.86 RG 65 ").append(y - 10).append(" m 530 ").append(y - 10).append(" l S\n");
            y -= 21;
        }

        if (numeroPage == nombrePages - 1) {
            int totalTop = Math.max(133, y - 13);
            rectangleRempli(out, 325, totalTop - 23, 205, 21, "0.96 0.95 0.97");
            texte(out, 331, totalTop - 9, 7, "SOUS-TOTAL", "0.46 0.43 0.48", false);
            alignerDroite(out, 521, totalTop - 9, 8, montant(vente.montantTotal()) + " DH", "0.22 0.20 0.24", false);
            rectangleRempli(out, 325, totalTop - 62, 100, 37, "0.42 0.18 0.63");
            rectangleRempli(out, 425, totalTop - 62, 105, 37, "1 0.55 0");
            texte(out, 332, totalTop - 47, 8, "TOTAL À PAYER", "1 1 1", true);
            alignerDroite(out, 521, totalTop - 48, 12, montant(vente.montantTotal()) + " DH", "1 1 1", true);
        }

        out.append("0.82 0.80 0.84 RG 65 150 m 530 150 l S\n");
        texte(out, 69, 132, 9, "Merci de votre confiance.", "0.42 0.18 0.63", true);
        if (nombrePages > 1) alignerDroite(out, 529, 131, 7, "Page " + (numeroPage + 1) + "/" + nombrePages, "0.48 0.46 0.50", false);
        return out.toString();
    }

    private static void decorations(StringBuilder out) {
        out.append("q 0.42 0.18 0.63 rg 0 842 m 87 842 l 63 777 24 814 0 779 c h f Q\n");
        out.append("q 1 0.55 0 rg 0 842 m 87 842 l 190 721 l 80 824 l 0 842 l h f Q\n");
        out.append("q 0.42 0.18 0.63 rg 0 0 m 88 0 l 68 52 36 93 0 99 c h f Q\n");
        out.append("q 1 0.55 0 rg 0 0 m 87 0 l 192 0 l 80 123 l 0 0 l h f Q\n");
        rectangleRempli(out, 90, 0, 505, 6, "0.42 0.18 0.63");
    }

    private static void rectangle(StringBuilder out, int x, int y, int width, int height, String stroke) {
        out.append(stroke).append(" ").append(x).append(' ').append(y).append(' ').append(width).append(' ')
                .append(height).append(" re S\n");
    }

    private static void rectangleRempli(StringBuilder out, int x, int y, int width, int height, String color) {
        out.append(color).append(" rg ").append(x).append(' ').append(y).append(' ').append(width).append(' ')
                .append(height).append(" re f\n");
    }

    private static void texte(StringBuilder out, int x, int y, int size, String value, String rgb, boolean bold) {
        out.append(rgb).append(" rg BT /").append(bold ? "F2" : "F1").append(' ').append(size).append(" Tf ")
                .append(x).append(' ').append(y).append(" Td (").append(pdfText(value)).append(") Tj ET\n");
    }

    private static void alignerDroite(StringBuilder out, int right, int y, int size,
                                     String value, String color, boolean bold) {
        String text = pdfText(value);
        int estimatedWidth = (int) (text.length() * size * (bold ? 0.57 : 0.52));
        texte(out, right - estimatedWidth, y, size, value, color, bold);
    }

    private static String pdfText(String value) {
        String plain = (value == null ? "" : value).replace("€", "EUR")
                .replace("’", "'").replace("—", "-").replace("–", "-");
        StringBuilder escaped = new StringBuilder();
        for (char c : plain.toCharArray()) {
            if (c == '(' || c == ')' || c == '\\') escaped.append('\\');
            escaped.append(c >= 32 && c <= 255 ? c : '?');
        }
        return escaped.toString();
    }

    private static String limiter(String text, int max) {
        if (text == null) return "-";
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }

    private static String montant(BigDecimal value) {
        return (value == null ? "0.00" : value.setScale(2).toPlainString()).replace('.', ',');
    }

    private static byte[] ascii(String value) { return value.getBytes(StandardCharsets.ISO_8859_1); }
}
