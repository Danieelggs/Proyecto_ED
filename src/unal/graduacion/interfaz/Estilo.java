package unal.graduacion.interfaz;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.Border;

/** Colores, fuentes y bordes comunes de la interfaz. */
final class Estilo {

    static final Color FONDO = new Color(0xF3F5F8);
    static final Color PANEL = Color.WHITE;
    static final Color BORDE = new Color(0xD5DBE1);
    static final Color TEXTO = new Color(0x1B1F24);
    static final Color TEXTO_SUAVE = new Color(0x5F6B76);
    static final Color AZUL = new Color(0x1F4E79);
    static final Color AZUL_CLARO = new Color(0xE3ECF5);
    static final Color NARANJA = new Color(0xC55A11);
    static final Color NARANJA_CLARO = new Color(0xFBE3D3);
    static final Color VERDE = new Color(0x2E7D32);
    static final Color VERDE_CLARO = new Color(0xDDEFE0);
    static final Color ROJO = new Color(0xB3261E);
    static final Color GRIS_CLARO = new Color(0xEEF0F2);

    /** Fondos para los bloques de la malla que no son el principal ni sueltos. */
    private static final Color[] BLOQUES = {
        new Color(0xEDE7F6), new Color(0xFFF3E0), new Color(0xE0F2F1), new Color(0xFCE4EC), new Color(0xF1F8E9)
    };

    private static final String FAMILIA = elegirFamilia();

    private Estilo() {
    }

    private static String elegirFamilia() {
        String[] preferidas = {"Segoe UI", "Inter", "Noto Sans", "DejaVu Sans"};
        String[] disponibles = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String preferida : preferidas) {
            for (String disponible : disponibles) {
                if (disponible.equals(preferida)) {
                    return preferida;
                }
            }
        }
        return Font.SANS_SERIF;
    }

    static Font fuente(int estilo, float tamano) {
        return new Font(FAMILIA, estilo, Math.round(tamano));
    }

    static JLabel etiqueta(String texto, int estilo, float tamano, Color color) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(fuente(estilo, tamano));
        etiqueta.setForeground(color);
        return etiqueta;
    }

    static Border bordeTarjeta() {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDE), BorderFactory.createEmptyBorder(10, 12, 10, 12));
    }

    static JPanel tarjeta() {
        JPanel panel = new JPanel();
        panel.setBackground(PANEL);
        panel.setBorder(bordeTarjeta());
        return panel;
    }

    /**
     * @param bloque número de bloque (1 es el más grande)
     * @param tamano asignaturas del bloque
     * @return color de fondo del nodo en el grafo
     */
    static Color colorBloque(int bloque, int tamano) {
        if (tamano == 1) {
            return GRIS_CLARO;
        }
        if (bloque == 1) {
            return AZUL_CLARO;
        }
        return BLOQUES[(bloque - 2) % BLOQUES.length];
    }

    /** Escapa un texto para meterlo en el HTML de una etiqueta de Swing. */
    static String html(String texto) {
        StringBuilder sb = new StringBuilder(texto.length());
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '&': sb.append("&amp;"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }
}
