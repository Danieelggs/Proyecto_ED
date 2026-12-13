package unal.graduacion.interfaz;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import unal.graduacion.estructuras.ListaEnlazada;
import unal.graduacion.io.ImpresorPlan;
import unal.graduacion.modelo.Asignatura;
import unal.graduacion.planificador.Analisis;
import unal.graduacion.planificador.CotaInferior;
import unal.graduacion.planificador.Plan;
import unal.graduacion.planificador.Semestre;

/**
 * Pestaña del plan por semestres (RF4, RF5) con su certificado (RF6): cuántos
 * semestres, la cota inferior y si el plan es óptimo garantizado. Cada
 * semestre es una columna y cada asignatura una tarjeta; las críticas llevan
 * una franja azul.
 */
final class PanelPlan extends JPanel {

    private static final int MAX_SEMESTRES = 60;
    private static final int MAX_TARJETAS = 40;

    private final AlSeleccionar alSeleccionar;
    private final JPanel metricas = new JPanel(new GridLayout(1, 4, 10, 0));
    private final JPanel columnas = new JPanel();
    private final JLabel leyenda = Estilo.etiqueta("", Font.PLAIN, 12, Estilo.TEXTO_SUAVE);

    PanelPlan(AlSeleccionar alSeleccionar) {
        super(new BorderLayout(0, 10));
        this.alSeleccionar = alSeleccionar;
        setBackground(Estilo.FONDO);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        metricas.setOpaque(false);
        add(metricas, BorderLayout.NORTH);

        columnas.setLayout(new BoxLayout(columnas, BoxLayout.X_AXIS));
        columnas.setBackground(Estilo.FONDO);
        JScrollPane desplazamiento = new JScrollPane(columnas);
        desplazamiento.setBorder(BorderFactory.createLineBorder(Estilo.BORDE));
        desplazamiento.getViewport().setBackground(Estilo.FONDO);
        desplazamiento.getHorizontalScrollBar().setUnitIncrement(24);
        desplazamiento.getVerticalScrollBar().setUnitIncrement(24);
        add(desplazamiento, BorderLayout.CENTER);
        add(leyenda, BorderLayout.SOUTH);
    }

    /** Muestra el plan de un análisis. */
    void mostrar(Analisis analisis, String fuente) {
        metricas.removeAll();
        columnas.removeAll();
        if (!analisis.hayPlan()) {
            metricas.add(metrica("Semestres necesarios", "—", "no se puede planificar", Estilo.ROJO));
            metricas.add(metrica("Ciclo de prerrequisitos", String.valueOf(analisis.validacion().ciclo().tamano()),
                    "asignaturas en el ciclo", Estilo.ROJO));
            metricas.add(metrica("Bloqueadas por Kahn", String.valueOf(analisis.validacion().bloqueadas().tamano()),
                    "en el ciclo o detrás de él", Estilo.TEXTO));
            metricas.add(metrica("Verificación con DFS", analisis.grafo().cicloDFS().estaVacia() ? "sin ciclo" : "confirma",
                    "segunda búsqueda, independiente de Kahn", Estilo.TEXTO));
            JPanel aviso = Estilo.tarjeta();
            aviso.setLayout(new BorderLayout());
            JLabel texto = new JLabel("<html><body style='width:760px'>" + textoCiclo(analisis) + "</body></html>");
            texto.setFont(Estilo.fuente(Font.PLAIN, 15));
            aviso.add(texto);
            JPanel arriba = new JPanel(new BorderLayout());
            arriba.setOpaque(false);
            arriba.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
            arriba.add(aviso, BorderLayout.NORTH);
            columnas.add(arriba);
            leyenda.setText("Corrija el archivo del plan para quitar el ciclo y vuelva a cargarlo.");
            revalidate();
            repaint();
            return;
        }

        Plan plan = analisis.plan();
        CotaInferior cota = analisis.cota();
        int n = analisis.registro().cantidad();
        metricas.add(metrica("Semestres necesarios", String.valueOf(plan.cantidadSemestres()),
                "con máximo k = " + analisis.k() + " por semestre", Estilo.AZUL));
        metricas.add(metrica("Cota inferior", String.valueOf(cota.reforzada()),
                "ningún plan puede bajar de aquí · " + ImpresorPlan.detalleCota(n, analisis.k(), cota), Estilo.TEXTO));
        if (analisis.esOptimoGarantizado()) {
            metricas.add(metrica("Resultado", "Óptimo garantizado", "el plan iguala la cota inferior", Estilo.VERDE));
        } else if (plan.esCompleto()) {
            metricas.add(metrica("Resultado", "Sin certificar", "a lo más " + (plan.cantidadSemestres() - cota.reforzada())
                    + " semestre(s) por encima del mínimo", Estilo.NARANJA));
        } else {
            metricas.add(metrica("Resultado", "Incompleto", plan.problema(), Estilo.ROJO));
        }
        metricas.add(metrica("Estructura del planificador", "Montículo", "algoritmo de Hu: cada semestre, las k de mayor altura", Estilo.TEXTO));

        int mostrados = 0;
        for (ListaEnlazada.Nodo<Semestre> nodo = plan.semestres().primero(); nodo != null && mostrados < MAX_SEMESTRES; nodo = nodo.siguiente()) {
            columnas.add(columna(nodo.dato(), analisis));
            columnas.add(Box.createHorizontalStrut(10));
            mostrados++;
        }
        if (plan.cantidadSemestres() > mostrados) {
            columnas.add(Estilo.etiqueta("  … y " + (plan.cantidadSemestres() - mostrados) + " semestres más", Font.ITALIC, 13, Estilo.TEXTO_SUAVE));
        }
        columnas.add(Box.createHorizontalGlue());
        leyenda.setText("<html>Franja azul: asignatura <b>crítica</b> (sin holgura: si se atrasa, se atrasa la graduación).  "
                + "h = altura, cuántas asignaturas tiene la cadena más larga que abre.  Clic en una tarjeta para ver su ficha.</html>");
        revalidate();
        repaint();
    }

    static String textoCiclo(Analisis analisis) {
        StringBuilder sb = new StringBuilder("<b>El plan tiene un ciclo de prerrequisitos:</b><br>");
        ListaEnlazada<Asignatura> ciclo = analisis.validacion().ciclo();
        for (ListaEnlazada.Nodo<Asignatura> nodo = ciclo.primero(); nodo != null; nodo = nodo.siguiente()) {
            sb.append(Estilo.html(nodo.dato().nombre())).append(" [").append(nodo.dato().id()).append("] &rarr; ");
        }
        if (!ciclo.estaVacia()) {
            sb.append(Estilo.html(ciclo.obtenerPrimero().nombre()));
        }
        sb.append("<br><br>Cada una exige aprobar antes la siguiente, así que ninguna se puede cursar. El algoritmo de Kahn deja ")
                .append(analisis.validacion().bloqueadas().tamano())
                .append(" asignatura(s) bloqueadas y la búsqueda en profundidad (DFS) sobre el grafo confirma el ciclo.");
        return sb.toString();
    }

    private static JPanel metrica(String titulo, String valor, String detalle, Color color) {
        JPanel tarjeta = Estilo.tarjeta();
        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        tarjeta.add(Estilo.etiqueta(titulo, Font.PLAIN, 13, Estilo.TEXTO_SUAVE));
        tarjeta.add(Box.createVerticalStrut(2));
        tarjeta.add(Estilo.etiqueta(valor, Font.BOLD, 24, color));
        JLabel det = Estilo.etiqueta("<html>" + Estilo.html(detalle) + "</html>", Font.PLAIN, 12, Estilo.TEXTO_SUAVE);
        tarjeta.add(det);
        return tarjeta;
    }

    private JPanel columna(Semestre semestre, Analisis analisis) {
        JPanel col = new JPanel();
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setBackground(Estilo.FONDO);
        col.setBorder(BorderFactory.createEmptyBorder(10, 4, 10, 4));
        JLabel cabecera = Estilo.etiqueta("Semestre " + semestre.numero(), Font.BOLD, 15, Estilo.AZUL);
        cabecera.setAlignmentX(LEFT_ALIGNMENT);
        col.add(cabecera);
        JLabel creditos = Estilo.etiqueta(semestre.creditos() + " cr · acumulados " + semestre.creditosAcumulados(), Font.PLAIN, 12, Estilo.TEXTO_SUAVE);
        creditos.setAlignmentX(LEFT_ALIGNMENT);
        col.add(creditos);
        col.add(Box.createVerticalStrut(8));
        int mostradas = 0;
        for (ListaEnlazada.Nodo<Asignatura> nodo = semestre.asignaturas().primero(); nodo != null && mostradas < MAX_TARJETAS; nodo = nodo.siguiente()) {
            Asignatura a = nodo.dato();
            TarjetaAsignatura tarjeta = new TarjetaAsignatura(a, analisis.altura()[a.indice()], analisis.esCritica(a.indice()));
            tarjeta.setAlignmentX(LEFT_ALIGNMENT);
            col.add(tarjeta);
            col.add(Box.createVerticalStrut(6));
            mostradas++;
        }
        if (semestre.asignaturas().tamano() > mostradas) {
            JLabel mas = Estilo.etiqueta("… y " + (semestre.asignaturas().tamano() - mostradas) + " más", Font.ITALIC, 12, Estilo.TEXTO_SUAVE);
            mas.setAlignmentX(LEFT_ALIGNMENT);
            col.add(mas);
        }
        col.add(Box.createVerticalGlue());
        return col;
    }

    /** Tarjeta de una asignatura en el plan. */
    private final class TarjetaAsignatura extends JComponent {
        private static final int ANCHO = 200;
        private static final int ALTO = 64;
        private final Asignatura asignatura;
        private final int altura;
        private final boolean critica;
        private boolean encima;

        TarjetaAsignatura(Asignatura asignatura, int altura, boolean critica) {
            this.asignatura = asignatura;
            this.altura = altura;
            this.critica = critica;
            Dimension d = new Dimension(ANCHO, ALTO);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
            setToolTipText(asignatura.nombre() + " [" + asignatura.id() + "]");
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { alSeleccionar.asignatura(asignatura); }
                @Override public void mouseEntered(MouseEvent e) { encima = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { encima = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth() - 1;
            int h = getHeight() - 1;
            g.setColor(encima ? Estilo.AZUL_CLARO : Estilo.PANEL);
            g.fillRoundRect(0, 0, w, h, 10, 10);
            g.setColor(Estilo.BORDE);
            g.setStroke(new BasicStroke(1f));
            g.drawRoundRect(0, 0, w, h, 10, 10);
            int x = 12;
            if (critica) {
                g.setColor(Estilo.AZUL);
                g.fillRoundRect(0, 0, 6, h + 1, 6, 6);
                x = 14;
            }
            g.setColor(Estilo.TEXTO);
            g.setFont(Estilo.fuente(Font.BOLD, 13));
            FontMetrics fm = g.getFontMetrics();
            String[] lineas = partir(asignatura.nombre(), fm, w - x - 8, 2);
            int y = 6 + fm.getAscent();
            for (String linea : lineas) {
                if (linea != null) {
                    g.drawString(linea, x, y);
                    y += fm.getHeight() - 2;
                }
            }
            g.setFont(Estilo.fuente(Font.PLAIN, 12));
            g.setColor(Estilo.TEXTO_SUAVE);
            String pie = asignatura.id() + " · " + asignatura.creditos() + " cr · h" + altura + (critica ? " · crítica" : "");
            g.drawString(pie, x, h - 8);
            g.dispose();
        }
    }

    /** Parte un texto en a lo más {@code maxLineas} líneas que quepan en {@code ancho}. */
    static String[] partir(String texto, FontMetrics fm, int ancho, int maxLineas) {
        String[] lineas = new String[maxLineas];
        String[] palabras = texto.split(" ");
        int linea = 0;
        StringBuilder actual = new StringBuilder();
        for (int i = 0; i < palabras.length; i++) {
            String prueba = actual.length() == 0 ? palabras[i] : actual + " " + palabras[i];
            if (fm.stringWidth(prueba) <= ancho || actual.length() == 0) {
                actual = new StringBuilder(prueba);
            } else {
                lineas[linea++] = actual.toString();
                actual = new StringBuilder(palabras[i]);
                if (linea == maxLineas - 1) {
                    StringBuilder resto = new StringBuilder(palabras[i]);
                    for (int j = i + 1; j < palabras.length; j++) {
                        resto.append(' ').append(palabras[j]);
                    }
                    actual = resto;
                    break;
                }
            }
        }
        String ultima = actual.toString();
        while (fm.stringWidth(ultima) > ancho && ultima.length() > 1) {
            ultima = ultima.substring(0, ultima.length() - 2) + "…";
        }
        lineas[linea] = ultima;
        return lineas;
    }
}
