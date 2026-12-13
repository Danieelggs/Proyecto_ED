package unal.graduacion.interfaz;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.CubicCurve2D;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import unal.graduacion.estructuras.GrafoDirigido;
import unal.graduacion.estructuras.ListaEnlazada;
import unal.graduacion.modelo.Asignatura;
import unal.graduacion.modelo.RegistroAsignaturas;
import unal.graduacion.planificador.Analisis;
import unal.graduacion.planificador.ComponentesMalla;
import unal.graduacion.planificador.Semestre;

/**
 * Pestaña del grafo de la malla (RF3): cada asignatura es un nodo en la
 * columna de su semestre y cada prerrequisito una flecha. El color de fondo
 * es el bloque que calculan los conjuntos disjuntos. Al pasar el mouse por una
 * asignatura se resalta en naranja todo lo que hay que aprobar antes y en
 * verde todo lo que desbloquea (BFS sobre el grafo).
 */
final class PanelGrafo extends JPanel {

    private static final int MAX_NODOS = 400;

    private final AlSeleccionar alSeleccionar;
    private final Lienzo lienzo = new Lienzo();
    private final JEditorPane informacion = new JEditorPane("text/html", "");

    PanelGrafo(AlSeleccionar alSeleccionar) {
        super(new BorderLayout(10, 0));
        this.alSeleccionar = alSeleccionar;
        setBackground(Estilo.FONDO);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JScrollPane desplazamiento = new JScrollPane(lienzo);
        desplazamiento.setBorder(BorderFactory.createLineBorder(Estilo.BORDE));
        desplazamiento.getVerticalScrollBar().setUnitIncrement(24);
        desplazamiento.getHorizontalScrollBar().setUnitIncrement(24);
        add(desplazamiento, BorderLayout.CENTER);
        JPanel lateral = Estilo.tarjeta();
        lateral.setLayout(new BorderLayout());
        informacion.setEditable(false);
        informacion.setOpaque(false);
        lateral.add(informacion, BorderLayout.CENTER);
        lateral.setPreferredSize(new Dimension(270, 300));
        desplazamiento.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                lienzo.revalidate();
                lienzo.repaint();
            }
        });
        add(lateral, BorderLayout.EAST);
    }

    /** Resalta una asignatura como si el mouse estuviera encima (para las capturas automáticas). */
    void resaltar(Asignatura asignatura) {
        lienzo.resaltar(asignatura.indice());
    }

    /** Dibuja el grafo de un análisis. */
    void mostrar(Analisis analisis) {
        lienzo.preparar(analisis);
        informacion.setText(textoLateral(analisis));
        revalidate();
        repaint();
    }

    private static String textoLateral(Analisis analisis) {
        RegistroAsignaturas r = analisis.registro();
        GrafoDirigido g = analisis.grafo().grafo();
        ComponentesMalla bloques = analisis.componentes();
        StringBuilder h = new StringBuilder("<html><body style=\"font-family:'Segoe UI',sans-serif;font-size:11pt;color:#1B1F24\">");
        h.append("<b style='color:#1F4E79;font-size:13pt'>Grafo de la malla</b><br>");
        h.append(g.cantidadVertices()).append(" vértices (asignaturas)<br>").append(g.cantidadAristas()).append(" aristas (prerrequisitos)<br>");
        h.append("Listas de adyacencia: O(n + e) de memoria.<br><br>");
        h.append("<b>Ciclos</b><br>");
        if (analisis.hayPlan()) {
            h.append("Ninguno: Kahn ordena las ").append(r.cantidad()).append(" asignaturas y la DFS no encuentra aristas de retorno.<br><br>");
        } else {
            h.append("<span style='color:#B3261E'>Hay un ciclo de ").append(analisis.validacion().ciclo().tamano())
                    .append(" asignaturas</span> (borde rojo). Kahn y la DFS lo detectan.<br><br>");
        }
        h.append("<b>Bloques (conjuntos disjuntos)</b><br>");
        h.append(bloques.cantidad()).append(" bloque(s). El principal reúne ").append(bloques.tamanoBloque(1))
                .append(" asignaturas conectadas por prerrequisitos");
        if (bloques.sueltas() > 0) {
            h.append("; ").append(bloques.sueltas()).append(" están sueltas (fondo gris) y pueden ir en cualquier semestre con cupo");
        }
        h.append(".<br><br>");
        h.append("<b>Al pasar el mouse</b><br>");
        h.append("<span style='color:#C55A11'>■</span> todo lo que hay que aprobar antes<br>");
        h.append("<span style='color:#2E7D32'>■</span> todo lo que desbloquea<br>");
        h.append("Borde grueso: asignatura crítica.<br>Clic: abre su ficha.");
        h.append("</body></html>");
        return h.toString();
    }

    /** Área de dibujo del grafo. */
    private final class Lienzo extends JComponent {
        private static final int ANCHO_COLUMNA = 180;
        private static final int ANCHO_NODO = 152;
        private static final int ALTO_NODO = 42;
        private static final int ALTO_FILA = 56;
        private static final int MARGEN = 24;
        private static final int CABECERA = 34;

        private Analisis analisis;
        private int[] x = new int[0];
        private int[] y = new int[0];
        private int columnasUsadas;
        private String[] titulos = new String[0];
        private int encima = -1;
        private boolean[] antes;
        private boolean[] despues;
        private boolean[] enCiclo;
        private boolean demasiados;
        private int anchoNatural = 700;
        private int altoNatural = 200;

        Lienzo() {
            setBackground(Estilo.PANEL);
            setOpaque(true);
            MouseAdapter raton = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int nodo = nodoEn(e.getX(), e.getY());
                    if (nodo != encima) {
                        resaltar(nodo);
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    resaltar(-1);
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    int nodo = nodoEn(e.getX(), e.getY());
                    if (nodo >= 0) {
                        alSeleccionar.asignatura(analisis.registro().obtener(nodo));
                    }
                }
            };
            addMouseListener(raton);
            addMouseMotionListener(raton);
        }

        void preparar(Analisis nuevo) {
            analisis = nuevo;
            encima = -1;
            antes = null;
            despues = null;
            RegistroAsignaturas r = nuevo.registro();
            int n = r.cantidad();
            demasiados = n > MAX_NODOS;
            enCiclo = new boolean[n];
            for (ListaEnlazada.Nodo<Asignatura> nodo = nuevo.validacion().ciclo().primero(); nodo != null; nodo = nodo.siguiente()) {
                enCiclo[nodo.dato().indice()] = true;
            }
            if (demasiados) {
                anchoNatural = 700;
                altoNatural = 200;
                return;
            }
            x = new int[n];
            y = new int[n];
            int[] filaEnColumna;
            if (nuevo.hayPlan()) {
                columnasUsadas = nuevo.plan().cantidadSemestres();
                titulos = new String[columnasUsadas];
                filaEnColumna = new int[columnasUsadas];
                int c = 0;
                for (ListaEnlazada.Nodo<Semestre> s = nuevo.plan().semestres().primero(); s != null; s = s.siguiente(), c++) {
                    titulos[c] = "Semestre " + s.dato().numero();
                    for (ListaEnlazada.Nodo<Asignatura> a = s.dato().asignaturas().primero(); a != null; a = a.siguiente()) {
                        ubicar(a.dato().indice(), c, filaEnColumna[c]++);
                    }
                }
            } else {
                // Sin plan: columnas por nivel de Kahn; las bloqueadas van al final.
                int[] nivel = nuevo.validacion().nivel();
                int maximo = 0;
                for (int i = 0; i < n; i++) {
                    maximo = Math.max(maximo, nivel[i]);
                }
                columnasUsadas = maximo + 1;
                titulos = new String[columnasUsadas];
                filaEnColumna = new int[columnasUsadas];
                for (int c = 0; c < maximo; c++) {
                    titulos[c] = "Nivel " + (c + 1);
                }
                titulos[maximo] = "Bloqueadas";
                for (int i = 0; i < n; i++) {
                    int c = nivel[i] == 0 ? maximo : nivel[i] - 1;
                    ubicar(i, c, filaEnColumna[c]++);
                }
            }
            int filas = 0;
            for (int f : filaEnColumna) {
                filas = Math.max(filas, f);
            }
            anchoNatural = MARGEN * 2 + columnasUsadas * ANCHO_COLUMNA;
            altoNatural = CABECERA + MARGEN + filas * ALTO_FILA + MARGEN;
        }

        /** Escala para que el grafo quepa a lo ancho de la vista, entre 0,8 (sigue legible) y 1. */
        private double escala() {
            if (demasiados || getParent() == null) {
                return 1;
            }
            double disponible = getParent().getWidth();
            if (disponible <= 0) {
                return 1;
            }
            return Math.max(0.8, Math.min(1, disponible / anchoNatural));
        }

        @Override
        public Dimension getPreferredSize() {
            double e = escala();
            return new Dimension((int) (anchoNatural * e), (int) (altoNatural * e));
        }

        private void ubicar(int indice, int columna, int fila) {
            x[indice] = MARGEN + columna * ANCHO_COLUMNA;
            y[indice] = CABECERA + MARGEN + fila * ALTO_FILA;
        }

        private int nodoEn(int pxPantalla, int pyPantalla) {
            if (analisis == null || demasiados) {
                setCursor(Cursor.getDefaultCursor());
                return -1;
            }
            double e = escala();
            int px = (int) (pxPantalla / e);
            int py = (int) (pyPantalla / e);
            for (int i = 0; i < x.length; i++) {
                if (px >= x[i] && px <= x[i] + ANCHO_NODO && py >= y[i] && py <= y[i] + ALTO_NODO) {
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    setToolTipText(analisis.registro().obtener(i).nombre() + " [" + analisis.registro().obtener(i).id() + "]");
                    return i;
                }
            }
            setCursor(Cursor.getDefaultCursor());
            setToolTipText(null);
            return -1;
        }

        private void resaltar(int nodo) {
            encima = nodo;
            if (nodo < 0) {
                antes = null;
                despues = null;
            } else {
                GrafoDirigido g = analisis.grafo().grafo();
                antes = marcar(g.alcanzables(nodo, true), g.cantidadVertices());
                despues = marcar(g.alcanzables(nodo, false), g.cantidadVertices());
            }
            repaint();
        }

        private boolean[] marcar(int[] indices, int n) {
            boolean[] marca = new boolean[n];
            for (int i : indices) {
                marca[i] = true;
            }
            return marca;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
            if (analisis == null) {
                g.dispose();
                return;
            }
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (demasiados) {
                g.setColor(Estilo.TEXTO_SUAVE);
                g.setFont(Estilo.fuente(Font.PLAIN, 14));
                g.drawString("El plan tiene " + analisis.registro().cantidad() + " asignaturas: el grafo se dibuja solo hasta "
                        + MAX_NODOS + ".", 24, 40);
                g.drawString("Los datos del grafo y de los bloques están en el panel de la derecha.", 24, 64);
                g.dispose();
                return;
            }
            g.scale(escala(), escala());
            g.setFont(Estilo.fuente(Font.BOLD, 13));
            g.setColor(Estilo.AZUL);
            for (int c = 0; c < columnasUsadas; c++) {
                g.drawString(titulos[c], MARGEN + c * ANCHO_COLUMNA, CABECERA);
            }
            dibujarAristas(g);
            for (int i = 0; i < x.length; i++) {
                dibujarNodo(g, i);
            }
            g.dispose();
        }

        private void dibujarAristas(Graphics2D g) {
            RegistroAsignaturas r = analisis.registro();
            for (int v = 0; v < x.length; v++) {
                for (ListaEnlazada.Nodo<Asignatura> nodo = r.obtener(v).prerrequisitos().primero(); nodo != null; nodo = nodo.siguiente()) {
                    int u = nodo.dato().indice();
                    Color color = new Color(0x9AA5B1);
                    float grosor = 1.2f;
                    float alfa = encima < 0 ? 0.85f : 0.15f;
                    if (encima >= 0) {
                        // Una arista está en la zona naranja si sus dos extremos están antes de la asignatura (o son ella),
                        // y en la verde si los dos están después.
                        boolean enAntes = (u == encima || antes[u]) && (v == encima || antes[v]);
                        boolean enDespues = (u == encima || despues[u]) && (v == encima || despues[v]);
                        if (enAntes) {
                            color = Estilo.NARANJA;
                            grosor = 2f;
                            alfa = 1f;
                        } else if (enDespues) {
                            color = Estilo.VERDE;
                            grosor = 2f;
                            alfa = 1f;
                        }
                    }
                    if (enCiclo[u] && enCiclo[v]) {
                        color = Estilo.ROJO;
                        grosor = 2f;
                        alfa = 1f;
                    }
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alfa));
                    g.setColor(color);
                    g.setStroke(new BasicStroke(grosor));
                    double x1 = x[u] + ANCHO_NODO;
                    double y1 = y[u] + ALTO_NODO / 2.0;
                    double x2 = x[v];
                    double y2 = y[v] + ALTO_NODO / 2.0;
                    if (x2 <= x1) {
                        // Dentro de la misma columna (solo pasa con ciclos): una curva por la derecha.
                        x2 = x[v] + ANCHO_NODO;
                        double salida = Math.max(x1, x2) + 40;
                        g.draw(new CubicCurve2D.Double(x1, y1, salida, y1, salida, y2, x2, y2));
                    } else {
                        double medio = (x1 + x2) / 2;
                        g.draw(new CubicCurve2D.Double(x1, y1, medio, y1, medio, y2, x2, y2));
                        flecha(g, x2, y2);
                    }
                }
            }
            g.setComposite(AlphaComposite.SrcOver);
        }

        private void flecha(Graphics2D g, double xf, double yf) {
            int[] px = {(int) xf, (int) xf - 7, (int) xf - 7};
            int[] py = {(int) yf, (int) yf - 4, (int) yf + 4};
            g.fillPolygon(px, py, 3);
        }

        private void dibujarNodo(Graphics2D g, int i) {
            Asignatura a = analisis.registro().obtener(i);
            ComponentesMalla bloques = analisis.componentes();
            int bloque = bloques.bloqueDe(i);
            Color fondo = Estilo.colorBloque(bloque, bloques.tamanoBloque(bloque));
            Color borde = Estilo.BORDE;
            Color texto = Estilo.TEXTO;
            float grosor = 1f;
            float alfa = 1f;
            if (analisis.hayPlan() && analisis.esCritica(i)) {
                borde = Estilo.AZUL;
                grosor = 2.2f;
            }
            if (encima >= 0) {
                if (i == encima) {
                    fondo = Estilo.AZUL;
                    texto = Color.WHITE;
                    borde = Estilo.AZUL;
                } else if (antes[i]) {
                    fondo = Estilo.NARANJA_CLARO;
                    borde = Estilo.NARANJA;
                    grosor = 2f;
                } else if (despues[i]) {
                    fondo = Estilo.VERDE_CLARO;
                    borde = Estilo.VERDE;
                    grosor = 2f;
                } else {
                    alfa = 0.35f;
                }
            }
            if (enCiclo[i]) {
                borde = Estilo.ROJO;
                grosor = 2.5f;
            }
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alfa));
            g.setColor(fondo);
            g.fillRoundRect(x[i], y[i], ANCHO_NODO, ALTO_NODO, 10, 10);
            g.setColor(borde);
            g.setStroke(new BasicStroke(grosor));
            g.drawRoundRect(x[i], y[i], ANCHO_NODO, ALTO_NODO, 10, 10);
            g.setColor(texto);
            g.setFont(Estilo.fuente(Font.PLAIN, 11));
            FontMetrics fm = g.getFontMetrics();
            String[] lineas = PanelPlan.partir(a.nombre(), fm, ANCHO_NODO - 12, 2);
            int ty = y[i] + 4 + fm.getAscent();
            if (lineas[1] == null) {
                ty += fm.getHeight() / 2;
            }
            for (String linea : lineas) {
                if (linea != null) {
                    g.drawString(linea, x[i] + 6, ty);
                    ty += fm.getHeight() - 1;
                }
            }
            g.setComposite(AlphaComposite.SrcOver);
        }
    }
}
