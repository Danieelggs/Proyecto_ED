package unal.graduacion.interfaz;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.io.File;
import java.io.IOException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;

import unal.graduacion.medicion.ComparacionEstructuras;

/**
 * Pestaña de rendimiento (RF7): mide cada estructura de la entrega final
 * frente a la que reemplaza, con planes aleatorios de 10³ a 10⁶ asignaturas,
 * y grafica los tiempos en escala log-log.
 */
final class PanelRendimiento extends JPanel {

    private static final int[] TAMANOS = {1_000, 10_000, 100_000, 1_000_000};
    private static final String[] NOMBRES_TAMANOS = {"10³", "10⁴", "10⁵", "10⁶"};

    private final JCheckBox[] casillas = new JCheckBox[TAMANOS.length];
    private final JSpinner repeticiones = new JSpinner(new SpinnerNumberModel(3, 1, 9, 1));
    private final JButton medir = new JButton("Medir");
    private final JButton guardar = new JButton("Guardar CSV…");
    private final JLabel progreso = Estilo.etiqueta("Elija los tamaños y pulse Medir. Con 10⁶ tarda cerca de un minuto.",
            Font.PLAIN, 13, Estilo.TEXTO_SUAVE);
    private final Modelo modelo = new Modelo();
    private final Grafica busqueda = new Grafica("Buscar n códigos", "Tabla hash", "AVL",
            "hash O(1) por búsqueda, AVL O(log n)");
    private final Grafica planificacion = new Grafica("Planificar (algoritmo de Hu)", "Montículo", "AVL de prioridad",
            "ambos O(n log n + e); el montículo es un arreglo");
    private final Grafica bloques = new Grafica("Bloques de la malla", "Conjuntos disjuntos", "BFS en el grafo",
            "O((n + e)·α(n)) frente a O(n + e)");
    private final JLabel conclusion = Estilo.etiqueta(" ", Font.PLAIN, 13, Estilo.TEXTO);

    private ComparacionEstructuras.Resultado[] resultados = new ComparacionEstructuras.Resultado[0];

    PanelRendimiento() {
        super(new BorderLayout(0, 10));
        setBackground(Estilo.FONDO);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel controles = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        controles.setOpaque(false);
        controles.add(Estilo.etiqueta("Tamaños (n):", Font.PLAIN, 14, Estilo.TEXTO));
        for (int i = 0; i < TAMANOS.length; i++) {
            casillas[i] = new JCheckBox(NOMBRES_TAMANOS[i], i < 3);
            casillas[i].setOpaque(false);
            casillas[i].setFont(Estilo.fuente(Font.PLAIN, 14));
            controles.add(casillas[i]);
        }
        controles.add(Estilo.etiqueta("   Repeticiones:", Font.PLAIN, 14, Estilo.TEXTO));
        controles.add(repeticiones);
        medir.setFont(Estilo.fuente(Font.BOLD, 14));
        medir.addActionListener(e -> iniciar());
        controles.add(medir);
        guardar.setFont(Estilo.fuente(Font.PLAIN, 14));
        guardar.setEnabled(false);
        guardar.addActionListener(e -> guardarCsv());
        controles.add(guardar);
        controles.add(progreso);
        add(controles, BorderLayout.NORTH);

        JPanel graficas = new JPanel(new GridLayout(1, 3, 10, 0));
        graficas.setOpaque(false);
        graficas.add(busqueda);
        graficas.add(planificacion);
        graficas.add(bloques);

        JTable tabla = new JTable(modelo);
        tabla.setFont(Estilo.fuente(Font.PLAIN, 13));
        tabla.getTableHeader().setFont(Estilo.fuente(Font.BOLD, 12));
        tabla.setRowHeight(22);
        JScrollPane desplazamiento = new JScrollPane(tabla);
        desplazamiento.setPreferredSize(new Dimension(400, 130));
        desplazamiento.setBorder(BorderFactory.createLineBorder(Estilo.BORDE));

        JPanel abajo = new JPanel(new BorderLayout(0, 6));
        abajo.setOpaque(false);
        abajo.add(desplazamiento, BorderLayout.CENTER);
        abajo.add(conclusion, BorderLayout.SOUTH);

        add(graficas, BorderLayout.CENTER);
        add(abajo, BorderLayout.SOUTH);
    }

    private void iniciar() {
        int cuantos = 0;
        for (JCheckBox casilla : casillas) {
            if (casilla.isSelected()) {
                cuantos++;
            }
        }
        if (cuantos == 0) {
            JOptionPane.showMessageDialog(this, "Elija al menos un tamaño.", "Rendimiento", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int[] elegidos = new int[cuantos];
        int j = 0;
        for (int i = 0; i < TAMANOS.length; i++) {
            if (casillas[i].isSelected()) {
                elegidos[j++] = TAMANOS[i];
            }
        }
        int reps = (Integer) repeticiones.getValue();
        resultados = new ComparacionEstructuras.Resultado[0];
        modelo.fireTableDataChanged();
        actualizarGraficas();
        medir.setEnabled(false);
        guardar.setEnabled(false);
        Thread hilo = new Thread(() -> {
            try {
                for (int n : elegidos) {
                    SwingUtilities.invokeLater(() -> progreso.setText("Midiendo n = " + n + " (" + reps + " repeticiones)…"));
                    ComparacionEstructuras.Resultado r = ComparacionEstructuras.medir(n, reps, 5, 2026);
                    SwingUtilities.invokeLater(() -> agregar(r));
                }
                SwingUtilities.invokeLater(() -> progreso.setText("Listo: mediana de " + reps + " repeticiones, en milisegundos."));
            } catch (OutOfMemoryError e) {
                SwingUtilities.invokeLater(() -> progreso.setText("Sin memoria suficiente para el último tamaño."));
            } finally {
                SwingUtilities.invokeLater(() -> {
                    medir.setEnabled(true);
                    guardar.setEnabled(resultados.length > 0);
                });
            }
        }, "medicion");
        hilo.setDaemon(true);
        hilo.start();
    }

    /** Agrega un resultado (también lo usan las capturas automáticas). */
    void agregar(ComparacionEstructuras.Resultado r) {
        ComparacionEstructuras.Resultado[] mas = new ComparacionEstructuras.Resultado[resultados.length + 1];
        for (int i = 0; i < resultados.length; i++) {
            mas[i] = resultados[i];
        }
        mas[resultados.length] = r;
        resultados = mas;
        modelo.fireTableDataChanged();
        actualizarGraficas();
        ComparacionEstructuras.Resultado ultimo = resultados[resultados.length - 1];
        conclusion.setText("<html>Con n = " + ultimo.n + ": buscar con la tabla hash es " + comparar(ultimo.buscarHash, ultimo.buscarAvl)
                + " que con el AVL; planificar con el montículo es " + comparar(ultimo.planMonticulo, ultimo.planAvl)
                + " que con el AVL (los dos dan el mismo plan); los conjuntos disjuntos son " + comparar(ultimo.bloquesConjuntos, ultimo.bloquesBfs)
                + " que la BFS (ambos son lineales).</html>");
    }

    /** "3,2 veces más rápido" o "1,6 veces más lento", según cuál de los dos tiempos es menor. */
    private static String comparar(double nuevo, double anterior) {
        if (nuevo <= 0 || anterior <= 0) {
            return "igual de rápido";
        }
        boolean masRapido = nuevo <= anterior;
        double v = masRapido ? anterior / nuevo : nuevo / anterior;
        String veces = (Math.round(v * 10) / 10.0 + "").replace('.', ',');
        return "<b>" + veces + " veces más " + (masRapido ? "rápido" : "lento") + "</b>";
    }

    private void actualizarGraficas() {
        int m = resultados.length;
        double[] n = new double[m];
        double[][] b = new double[2][m];
        double[][] p = new double[2][m];
        double[][] c = new double[2][m];
        for (int i = 0; i < m; i++) {
            n[i] = resultados[i].n;
            b[0][i] = resultados[i].buscarHash;
            b[1][i] = resultados[i].buscarAvl;
            p[0][i] = resultados[i].planMonticulo;
            p[1][i] = resultados[i].planAvl;
            c[0][i] = resultados[i].bloquesConjuntos;
            c[1][i] = resultados[i].bloquesBfs;
        }
        busqueda.datos(n, b[0], b[1]);
        planificacion.datos(n, p[0], p[1]);
        bloques.datos(n, c[0], c[1]);
    }

    private void guardarCsv() {
        JFileChooser selector = new JFileChooser(new File("resultados").exists() ? new File("resultados") : new File("."));
        selector.setSelectedFile(new File(selector.getCurrentDirectory(), "medicion_interfaz.csv"));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            ComparacionEstructuras.escribirCsv(resultados, selector.getSelectedFile());
            progreso.setText("Guardado en " + selector.getSelectedFile().getName() + ".");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar: " + e.getMessage(), "Rendimiento", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Tabla de resultados sobre un arreglo. */
    private final class Modelo extends AbstractTableModel {
        private final String[] columnas = {"n", "e", "Buscar: hash", "Buscar: AVL", "Planificar: montículo", "Planificar: AVL",
            "Bloques: conjuntos", "Bloques: BFS"};

        @Override public int getRowCount() { return resultados.length; }
        @Override public int getColumnCount() { return columnas.length; }
        @Override public String getColumnName(int c) { return columnas[c]; }

        @Override
        public Object getValueAt(int f, int c) {
            ComparacionEstructuras.Resultado r = resultados[f];
            switch (c) {
                case 0: return r.n;
                case 1: return r.aristas;
                case 2: return ms(r.buscarHash);
                case 3: return ms(r.buscarAvl);
                case 4: return ms(r.planMonticulo);
                case 5: return ms(r.planAvl);
                case 6: return ms(r.bloquesConjuntos);
                default: return ms(r.bloquesBfs);
            }
        }

        private String ms(double valor) {
            return ComparacionEstructuras.numero(valor).replace('.', ',') + " ms";
        }
    }

    /** Gráfica log-log de dos series contra n. */
    private static final class Grafica extends JComponent {
        private static final Color COLOR_A = Estilo.AZUL;
        private static final Color COLOR_B = Estilo.NARANJA;
        private final String titulo;
        private final String serieA;
        private final String serieB;
        private final String teoria;
        private double[] n = new double[0];
        private double[] a = new double[0];
        private double[] b = new double[0];

        Grafica(String titulo, String serieA, String serieB, String teoria) {
            this.titulo = titulo;
            this.serieA = serieA;
            this.serieB = serieB;
            this.teoria = teoria;
            setPreferredSize(new Dimension(360, 300));
            setBorder(BorderFactory.createLineBorder(Estilo.BORDE));
        }

        void datos(double[] n, double[] a, double[] b) {
            this.n = n;
            this.a = a;
            this.b = b;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g.setColor(Estilo.PANEL);
            g.fillRect(0, 0, w, h);
            g.setColor(Estilo.TEXTO);
            g.setFont(Estilo.fuente(Font.BOLD, 14));
            g.drawString(titulo, 14, 22);
            g.setFont(Estilo.fuente(Font.PLAIN, 11));
            g.setColor(Estilo.TEXTO_SUAVE);
            g.drawString(teoria, 14, 38);

            int izq = 62;
            int der = w - 14;
            int arriba = 72;
            int abajo = h - 38;
            leyenda(g, 14, 56);
            if (n.length == 0) {
                g.setColor(Estilo.TEXTO_SUAVE);
                g.setFont(Estilo.fuente(Font.ITALIC, 12));
                g.drawString("Sin datos todavía", izq + 10, (arriba + abajo) / 2);
                g.dispose();
                return;
            }
            double xMin = Math.floor(log(minimo(n)));
            double xMax = Math.ceil(log(maximo(n)));
            if (xMax == xMin) {
                xMin -= 0.5;
                xMax += 0.5;
            }
            double yMin = Math.floor(log(Math.min(minimo(a), minimo(b))));
            double yMax = Math.ceil(log(Math.max(maximo(a), maximo(b))));
            if (yMax == yMin) {
                yMax += 1;
            }
            // Rejilla por décadas
            g.setFont(Estilo.fuente(Font.PLAIN, 10));
            FontMetrics fm = g.getFontMetrics();
            for (double d = yMin; d <= yMax + 1e-9; d++) {
                int py = (int) (abajo - (d - yMin) / (yMax - yMin) * (abajo - arriba));
                g.setColor(Estilo.GRIS_CLARO);
                g.drawLine(izq, py, der, py);
                g.setColor(Estilo.TEXTO_SUAVE);
                String etiqueta = etiquetaMs(d);
                g.drawString(etiqueta, izq - 6 - fm.stringWidth(etiqueta), py + 4);
            }
            for (double d = xMin; d <= xMax + 1e-9; d++) {
                int px = (int) (izq + (d - xMin) / (xMax - xMin) * (der - izq));
                g.setColor(Estilo.GRIS_CLARO);
                g.drawLine(px, arriba, px, abajo);
                g.setColor(Estilo.TEXTO_SUAVE);
                String etiqueta = "10" + superindice((int) d);
                g.drawString(etiqueta, px - fm.stringWidth(etiqueta) / 2, abajo + 14);
            }
            g.setColor(Estilo.TEXTO_SUAVE);
            g.drawString("n (asignaturas)", (izq + der) / 2 - 36, h - 8);
            serie(g, a, COLOR_A, xMin, xMax, yMin, yMax, izq, der, arriba, abajo);
            serie(g, b, COLOR_B, xMin, xMax, yMin, yMax, izq, der, arriba, abajo);
            g.dispose();
        }

        private void leyenda(Graphics2D g, int x, int y) {
            g.setFont(Estilo.fuente(Font.PLAIN, 12));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(COLOR_A);
            g.fillOval(x, y - 8, 9, 9);
            g.setColor(Estilo.TEXTO);
            g.drawString(serieA, x + 14, y);
            int x2 = x + 30 + fm.stringWidth(serieA);
            g.setColor(COLOR_B);
            g.fillOval(x2, y - 8, 9, 9);
            g.setColor(Estilo.TEXTO);
            g.drawString(serieB, x2 + 14, y);
        }

        private void serie(Graphics2D g, double[] v, Color color, double xMin, double xMax, double yMin, double yMax,
                           int izq, int der, int arriba, int abajo) {
            g.setColor(color);
            g.setStroke(new BasicStroke(2.2f));
            int prevX = -1;
            int prevY = -1;
            for (int i = 0; i < v.length; i++) {
                int px = (int) (izq + (log(n[i]) - xMin) / (xMax - xMin) * (der - izq));
                int py = (int) (abajo - (log(Math.max(v[i], 1e-4)) - yMin) / (yMax - yMin) * (abajo - arriba));
                if (prevX >= 0) {
                    g.drawLine(prevX, prevY, px, py);
                }
                g.fillOval(px - 4, py - 4, 8, 8);
                prevX = px;
                prevY = py;
            }
        }

        private static double log(double v) {
            return Math.log10(Math.max(v, 1e-4));
        }

        private static double minimo(double[] v) {
            double m = Double.MAX_VALUE;
            for (double x : v) {
                m = Math.min(m, Math.max(x, 1e-4));
            }
            return m;
        }

        private static double maximo(double[] v) {
            double m = 1e-4;
            for (double x : v) {
                m = Math.max(m, x);
            }
            return m;
        }

        private static String etiquetaMs(double decada) {
            int d = (int) Math.round(decada);
            if (d >= 3) {
                return (int) Math.pow(10, d - 3) + " s";
            }
            if (d >= 0) {
                return (int) Math.pow(10, d) + " ms";
            }
            StringBuilder sb = new StringBuilder("0,");
            for (int i = -1; i > d; i--) {
                sb.append('0');
            }
            return sb.append("1 ms").toString();
        }

        private static String superindice(int exponente) {
            String digitos = "⁰¹²³⁴⁵⁶⁷⁸⁹";
            String texto = String.valueOf(exponente);
            StringBuilder sb = new StringBuilder();
            for (char c : texto.toCharArray()) {
                sb.append(c == '-' ? '⁻' : digitos.charAt(c - '0'));
            }
            return sb.toString();
        }
    }
}
