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

/** Génère une facture A4 lisible, structurée et aux couleurs d'Alpha Pharmacy. */
public final class FacturePdf {
    private static final int LIGNES_PAR_PAGE = 12;
    private static final String ORANGE = "0.96 0.34 0.12";
    private static final String CHARBON = "0.15 0.14 0.13";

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
                if (red < 112 && green < 112 && blue < 112) { red = 35; green = 32; blue = 30; }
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
        // En-tête d'identité et référence, inspirés de la facture partagée.
        texte(out, 63, 805, 8, "ALPHA PHARMACIE  ·  FACTURE CLIENT", "0.40 0.37 0.34", true);
        out.append("q 174 0 0 60 63 726 cm /Logo Do Q\n");
        texte(out, 399, 789, 23, "FACTURE", ORANGE, true);
        texte(out, 402, 766, 10, "N° VTE-" + vente.id(), CHARBON, true);
        rectangleRempli(out, 63, 710, 469, 5, ORANGE);

        String date = vente.date() == null ? "—" : vente.date().format(DateTimeFormatter.ofPattern("dd/MM/yyyy  ·  HH:mm"));
        rectangleRempli(out, 63, 610, 220, 76, "0.97 0.96 0.95");
        rectangleRempli(out, 302, 610, 230, 76, "0.97 0.96 0.95");
        texte(out, 77, 665, 8, "ÉMETTEUR", ORANGE, true);
        texte(out, 77, 646, 12, "Alpha Pharmacy", CHARBON, true);
        texte(out, 77, 628, 8, "Gestion de pharmacie", "0.42 0.39 0.36", false);
        texte(out, 316, 665, 8, "FACTURER À", ORANGE, true);
        texte(out, 316, 646, 11, limiter(vente.nomClient() == null ? "Client comptoir" : vente.nomClient(), 30), CHARBON, true);
        texte(out, 316, 628, 8, "Date : " + date, "0.42 0.39 0.36", false);

        int tableTop = 578;
        rectangleRempli(out, 63, tableTop - 30, 469, 30, CHARBON);
        texte(out, 75, tableTop - 19, 8, "N°", "1 1 1", true);
        texte(out, 111, tableTop - 19, 8, "DÉSIGNATION", "1 1 1", true);
        texte(out, 342, tableTop - 19, 8, "PRIX UNIT. (DH)", "1 1 1", true);
        texte(out, 431, tableTop - 19, 8, "QTÉ", "1 1 1", true);
        texte(out, 468, tableTop - 19, 8, "TOTAL (DH)", "1 1 1", true);
        int y = tableTop - 52;
        for (int i = 0; i < lignes.size(); i++) {
            LigneVente ligne = lignes.get(i);
            if (i % 2 == 0) rectangleRempli(out, 63, y - 9, 469, 24, "0.98 0.97 0.96");
            texte(out, 77, y, 8, Integer.toString(i + 1), "0.48 0.44 0.40", false);
            texte(out, 111, y, 8, limiter(ligne.nomMedicament(), 37), CHARBON, false);
            alignerDroite(out, 412, y, 8, montant(ligne.prixUnitaire()), CHARBON, false);
            alignerDroite(out, 452, y, 8, Integer.toString(ligne.quantite()), CHARBON, false);
            alignerDroite(out, 519, y, 8, montant(ligne.sousTotal()), CHARBON, true);
            out.append("0.88 0.85 0.82 RG 63 ").append(y - 10).append(" m 532 ").append(y - 10).append(" l S\n");
            y -= 24;
        }

        if (numeroPage == nombrePages - 1) {
            int totalTop = Math.max(220, y - 7);
            texte(out, 321, totalTop, 8, "Sous-total", "0.42 0.39 0.36", false);
            alignerDroite(out, 519, totalTop, 9, montant(vente.montantTotal()) + " DH", CHARBON, true);
            rectangleRempli(out, 302, totalTop - 52, 230, 36, ORANGE);
            texte(out, 316, totalTop - 38, 9, "TOTAL À PAYER", "1 1 1", true);
            alignerDroite(out, 519, totalTop - 38, 12, montant(vente.montantTotal()) + " DH", "1 1 1", true);
        }
        rectangleRempli(out, 63, 55, 469, 2, ORANGE);
        texte(out, 63, 38, 8, "Merci de votre confiance.", CHARBON, true);
        texte(out, 385, 38, 7, "ALPHA PHARMACY  ·  Votre santé, notre priorité", "0.48 0.44 0.40", false);
        if (nombrePages > 1) alignerDroite(out, 530, 23, 7, "Page " + (numeroPage + 1) + "/" + nombrePages, "0.48 0.46 0.50", false);
        return out.toString();
    }

    private static void decorations(StringBuilder out) {
        rectangleRempli(out, 0, 834, 595, 8, ORANGE);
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
