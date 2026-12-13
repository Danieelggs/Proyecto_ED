package unal.graduacion.interfaz;

import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;

import unal.graduacion.estructuras.ListaEnlazada;
import unal.graduacion.io.CargadorPlan;
import unal.graduacion.io.ExportadorHTML;
import unal.graduacion.medicion.GeneradorPlanes;
import unal.graduacion.modelo.Asignatura;
import unal.graduacion.modelo.RegistroAsignaturas;
import unal.graduacion.planificador.Analisis;

/**
 * Ventana principal de Graduación UNAL.
 *
 * <p>Arriba, la barra para cargar un plan (RF1), cambiar k y recalcular. Las
 * pestañas muestran las asignaturas con la consulta por código (RF2), el plan
 * por semestres con su certificado (RF4 a RF6), el grafo de la malla con sus
 * bloques y ciclos (RF3) y la comparación de rendimiento (RF7).</p>
 */
public final class VentanaPrincipal extends JFrame {

    private static final String MALLA = "datos/plan_2A74.txt";

    private final JSpinner selectorK = new JSpinner(new SpinnerNumberModel(6, 1, 60, 1));
    private final JLabel estado = Estilo.etiqueta("Cargue un plan para empezar.", Font.PLAIN, 13, Estilo.TEXTO_SUAVE);
    private final JTabbedPane pestanas = new JTabbedPane();
    private final PanelAsignaturas panelAsignaturas = new PanelAsignaturas();
    private final PanelPlan panelPlan;
    private final PanelGrafo panelGrafo;
    private final PanelRendimiento panelRendimiento = new PanelRendimiento();

    private RegistroAsignaturas registro;
    private String fuente;
    private Analisis analisis;
    private boolean dialogos = true;

    private VentanaPrincipal() {
        super("Graduación UNAL · planificador del mínimo número de semestres");
        panelPlan = new PanelPlan(this::irAAsignatura);
        panelGrafo = new PanelGrafo(this::irAAsignatura);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setSize(new Dimension(1360, 820));
        setLocationRelativeTo(null);

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(Estilo.FONDO);
        raiz.add(crearBarra(), BorderLayout.NORTH);

        pestanas.setFont(Estilo.fuente(Font.PLAIN, 14));
        pestanas.addTab("Asignaturas", panelAsignaturas);
        pestanas.addTab("Plan por semestres", panelPlan);
        pestanas.addTab("Grafo de la malla", panelGrafo);
        pestanas.addTab("Rendimiento", panelRendimiento);
        JPanel centro = new JPanel(new BorderLayout());
        centro.setBackground(Estilo.FONDO);
        centro.setBorder(BorderFactory.createEmptyBorder(8, 12, 4, 12));
        centro.add(pestanas, BorderLayout.CENTER);
        raiz.add(centro, BorderLayout.CENTER);

        JPanel pie = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 6));
        pie.setBackground(Estilo.FONDO);
        pie.add(estado);
        raiz.add(pie, BorderLayout.SOUTH);
        setContentPane(raiz);
    }

    private JPanel crearBarra() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(Estilo.PANEL);
        barra.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Estilo.BORDE),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)));

        JPanel titulo = new JPanel(new GridLayout(2, 1));
        titulo.setOpaque(false);
        titulo.add(Estilo.etiqueta("Graduación UNAL", Font.BOLD, 20, Estilo.AZUL));
        titulo.add(Estilo.etiqueta("¿Cuántos semestres como mínimo y qué cursar en cada uno?", Font.PLAIN, 13, Estilo.TEXTO_SUAVE));
        barra.add(titulo, BorderLayout.WEST);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        acciones.setOpaque(false);
        JButton malla = boton("Malla 2A74");
        malla.setToolTipText("Carga datos/plan_2A74.txt, la malla de Ingeniería de Sistemas y Computación");
        malla.addActionListener(e -> cargarArchivo(new File(MALLA), true));
        JButton abrir = boton("Abrir plan…");
        abrir.addActionListener(e -> elegirArchivo());
        JButton aleatorio = boton("Plan aleatorio…");
        aleatorio.addActionListener(e -> generarAleatorio());
        JButton calcular = boton("Calcular");
        calcular.setFont(Estilo.fuente(Font.BOLD, 14));
        calcular.addActionListener(e -> recalcular());
        JButton exportar = boton("Exportar HTML…");
        exportar.addActionListener(e -> exportarHtml());
        selectorK.setFont(Estilo.fuente(Font.PLAIN, 14));
        selectorK.setPreferredSize(new Dimension(64, 30));
        selectorK.setToolTipText("Máximo de asignaturas por semestre");

        acciones.add(malla);
        acciones.add(abrir);
        acciones.add(aleatorio);
        acciones.add(Estilo.etiqueta("   k =", Font.PLAIN, 14, Estilo.TEXTO));
        acciones.add(selectorK);
        acciones.add(calcular);
        acciones.add(exportar);
        barra.add(acciones, BorderLayout.EAST);
        return barra;
    }

    private static JButton boton(String texto) {
        JButton boton = new JButton(texto);
        boton.setFont(Estilo.fuente(Font.PLAIN, 14));
        boton.setFocusPainted(false);
        return boton;
    }

    // ------------------------------------------------------------------ acciones

    private void elegirArchivo() {
        JFileChooser selector = new JFileChooser(new File("datos").exists() ? new File("datos") : new File("."));
        selector.setFileFilter(new FileNameExtensionFilter("Planes de estudio (*.txt)", "txt"));
        if (selector.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            cargarArchivo(selector.getSelectedFile(), true);
        }
    }

    /**
     * Carga un plan desde archivo (RF1) y lo analiza con el k del archivo.
     *
     * @param archivo       plan de estudios
     * @param avisarErrores si se muestra un diálogo cuando falla
     */
    void cargarArchivo(File archivo, boolean avisarErrores) {
        CargadorPlan.Resultado carga;
        try {
            carga = CargadorPlan.cargarArchivo(archivo.getPath());
        } catch (IOException e) {
            if (avisarErrores) {
                JOptionPane.showMessageDialog(this, "No se pudo leer " + archivo.getPath() + ":\n" + e.getMessage(),
                        "Error de lectura", JOptionPane.ERROR_MESSAGE);
            }
            return;
        }
        if (!carga.exitoso()) {
            mostrarErrores(archivo.getName(), carga.errores());
            return;
        }
        registro = carga.registro();
        fuente = archivo.getPath().replace('\\', '/');
        selectorK.setValue(carga.k());
        analizar();
    }

    private void mostrarErrores(String nombre, ListaEnlazada<String> errores) {
        StringBuilder texto = new StringBuilder("<html><body style='width:520px'><b>El archivo " + Estilo.html(nombre)
                + " tiene errores y no se cargó:</b><ul>");
        int mostrados = 0;
        for (ListaEnlazada.Nodo<String> nodo = errores.primero(); nodo != null && mostrados < 15; nodo = nodo.siguiente(), mostrados++) {
            texto.append("<li>").append(Estilo.html(nodo.dato())).append("</li>");
        }
        if (errores.tamano() > mostrados) {
            texto.append("<li>… y ").append(errores.tamano() - mostrados).append(" más</li>");
        }
        texto.append("</ul></body></html>");
        JOptionPane.showMessageDialog(this, texto.toString(), "Plan con errores", JOptionPane.ERROR_MESSAGE);
    }

    private void generarAleatorio() {
        JSpinner n = new JSpinner(new SpinnerNumberModel(60, 5, 200_000, 5));
        JSpinner k = new JSpinner(new SpinnerNumberModel(4, 1, 60, 1));
        JSpinner semilla = new JSpinner(new SpinnerNumberModel(2026, 1, Integer.MAX_VALUE, 1));
        JPanel formulario = new JPanel(new GridLayout(3, 2, 8, 8));
        formulario.add(new JLabel("Asignaturas (n):"));
        formulario.add(n);
        formulario.add(new JLabel("Máximo por semestre (k):"));
        formulario.add(k);
        formulario.add(new JLabel("Semilla:"));
        formulario.add(semilla);
        int opcion = JOptionPane.showConfirmDialog(this, formulario, "Plan aleatorio de prueba", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (opcion != JOptionPane.OK_OPTION) {
            return;
        }
        int tamano = (Integer) n.getValue();
        int maximo = (Integer) k.getValue();
        long s = ((Integer) semilla.getValue()).longValue();
        GeneradorPlanes.PlanCrudo crudo = GeneradorPlanes.generar(tamano, maximo, 3, Math.min(100, tamano), s);
        registro = GeneradorPlanes.registrar(crudo);
        fuente = "plan aleatorio (n = " + tamano + ", semilla " + s + ")";
        selectorK.setValue(maximo);
        analizar();
    }

    private void recalcular() {
        if (registro == null) {
            cargarArchivo(new File(MALLA), true);
            return;
        }
        analizar();
    }

    private void analizar() {
        int k = (Integer) selectorK.getValue();
        analisis = Analisis.ejecutar(registro, k);
        panelAsignaturas.mostrar(analisis);
        panelPlan.mostrar(analisis, fuente);
        panelGrafo.mostrar(analisis);
        estado.setText(resumen());
        if (!analisis.hayPlan()) {
            pestanas.setSelectedComponent(panelGrafo);
            if (!dialogos) {
                return;
            }
            JOptionPane.showMessageDialog(this, "<html><body style='width:460px'>" + PanelPlan.textoCiclo(analisis) + "</body></html>",
                    "El plan tiene un ciclo de prerrequisitos", JOptionPane.WARNING_MESSAGE);
        }
    }

    private String resumen() {
        RegistroAsignaturas r = analisis.registro();
        StringBuilder sb = new StringBuilder(Estilo.html(fuente)).append("  ·  ")
                .append(r.cantidad()).append(" asignaturas  ·  ")
                .append(r.cantidadPrerrequisitos()).append(" prerrequisitos  ·  ")
                .append(r.creditosTotales()).append(" créditos  ·  k = ").append(analisis.k());
        if (analisis.hayPlan()) {
            sb.append("  ·  ").append(analisis.plan().cantidadSemestres()).append(" semestres");
            sb.append(analisis.esOptimoGarantizado() ? " (óptimo garantizado)" : " (cota " + analisis.cota().reforzada() + ")");
        } else {
            sb.append("  ·  tiene un ciclo");
        }
        return sb.toString();
    }

    private void exportarHtml() {
        if (analisis == null || !analisis.hayPlan()) {
            JOptionPane.showMessageDialog(this, "Primero cargue un plan sin ciclos.", "Exportar HTML", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JFileChooser selector = new JFileChooser(new File("resultados").exists() ? new File("resultados") : new File("."));
        selector.setSelectedFile(new File(selector.getCurrentDirectory(), "plan.html"));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File destino = selector.getSelectedFile();
        try {
            ExportadorHTML.exportar(analisis, fuente, destino.getPath());
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(destino.toURI());
            } else {
                JOptionPane.showMessageDialog(this, "Vista guardada en " + destino.getPath());
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar: " + e.getMessage(), "Exportar HTML", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void irAAsignatura(Asignatura asignatura) {
        pestanas.setSelectedComponent(panelAsignaturas);
        panelAsignaturas.seleccionar(asignatura);
    }

    // ------------------------------------------------------------------ inicio

    /**
     * Abre la ventana y carga la malla 2A74 si está en {@code datos/}.
     *
     * @param planInicial plan a cargar al abrir, o {@code null} para la malla 2A74
     */
    public static void abrir(String planInicial) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Si no se puede, Swing usa su apariencia por defecto.
        }
        SwingUtilities.invokeLater(() -> {
            VentanaPrincipal ventana = new VentanaPrincipal();
            ventana.setVisible(true);
            File inicial = new File(planInicial != null ? planInicial : MALLA);
            if (inicial.isFile()) {
                ventana.cargarArchivo(inicial, planInicial != null);
            }
        });
    }

    /** Para las capturas de pantalla automáticas: crea la ventana sin mostrarla. */
    static VentanaPrincipal crearParaCaptura(String plan) {
        VentanaPrincipal ventana = new VentanaPrincipal();
        ventana.dialogos = false;
        ventana.cargarArchivo(new File(plan), false);
        return ventana;
    }

    PanelGrafo panelGrafo() {
        return panelGrafo;
    }

    JTabbedPane pestanas() {
        return pestanas;
    }

    PanelAsignaturas panelAsignaturas() {
        return panelAsignaturas;
    }

    PanelRendimiento panelRendimiento() {
        return panelRendimiento;
    }
}
