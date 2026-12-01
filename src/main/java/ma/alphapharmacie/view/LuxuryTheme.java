package ma.alphapharmacie.view;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

/** Palette Swing inspiree du prototype web fourni. */
public final class LuxuryTheme {
    public static final Color PURPLE = new Color(73, 57, 113);
    public static final Color PURPLE_HOVER = new Color(89, 71, 133);
    public static final Color PURPLE_LIGHT = new Color(243, 240, 248);
    public static final Color BACKGROUND = new Color(244, 243, 247);
    public static final Color TEXT = new Color(40, 37, 54);
    public static final Color MUTED = new Color(146, 141, 160);
    public static final Color GREEN = new Color(39, 132, 91);
    public static final Color ORANGE = new Color(209, 138, 52);
    public static final Color RED = new Color(199, 79, 97);
    public static final Color BLUE = new Color(70, 120, 200);

    private LuxuryTheme() { }

    public static void apply() {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception ignored) {
            // Garde le Look and Feel fourni par le systeme si Nimbus n'est pas disponible.
        }
        UIManager.put("control", BACKGROUND);
        UIManager.put("text", TEXT);
        UIManager.put("controlText", TEXT);
        UIManager.put("nimbusBase", PURPLE);
        UIManager.put("nimbusBlueGrey", new Color(220, 215, 229));
        UIManager.put("nimbusLightBackground", Color.WHITE);
        UIManager.put("nimbusFocus", new Color(136, 116, 181));
        UIManager.put("Button.background", PURPLE_LIGHT);
        UIManager.put("Button.foreground", PURPLE);
        UIManager.put("TextField.background", Color.WHITE);
        UIManager.put("TextArea.background", Color.WHITE);
        UIManager.put("Table.background", Color.WHITE);
        UIManager.put("Table.alternateRowColor", new Color(249, 247, 251));
        UIManager.put("Table.selectionBackground", new Color(225, 217, 239));
        UIManager.put("Table.selectionForeground", PURPLE);
        UIManager.put("TableHeader.background", PURPLE_LIGHT);
        UIManager.put("TableHeader.foreground", PURPLE);
        UIManager.put("defaultFont", new Font("Nunito", Font.PLAIN, 13));
    }
}
