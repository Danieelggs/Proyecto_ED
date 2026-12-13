package unal.graduacion.interfaz;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Rectangle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;

import unal.graduacion.estructuras.ListaEnlazada;
import unal.graduacion.modelo.Asignatura;
import unal.graduacion.modelo.RegistroAsignaturas;
import unal.graduacion.planificador.Analisis;
import unal.graduacion.planificador.ComponentesMalla;

/**
 * Pestaña de asignaturas: la tabla de todo lo registrado (RF1), ordenada por
 * código con el AVL, y la consulta por código con la tabla hash (RF2). La
 * ficha de la derecha usa el grafo para los prerrequisitos totales y los
 * conjuntos disjuntos para el bloque.
 */
final class PanelAsignaturas extends JPanel {

    private static final String[] COLUMNAS = {"Código", "Asignatura", "Créditos", "Comp.", "Semestre", "Altura", "Bloque"};

    private final JTextField campoCodigo = new JTextField(10);
    private final JTextField campoFiltro = new JTextField(16);
    private final Modelo modelo = new Modelo();
    private final JTable tabla = new JTable(modelo);
    private final JEditorPane ficha = new JEditorPane("text/html", "");

    private Analisis analisis;
    private Asignatura[] todas = new Asignatura[0];

    PanelAsignaturas() {
        super(new BorderLayout());
        setBackground(Estilo.FONDO);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel busqueda = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        busqueda.setOpaque(false);
        busqueda.add(Estilo.etiqueta("Buscar por código:", Font.PLAIN, 14, Estilo.TEXTO));
        campoCodigo.setFont(Estilo.fuente(Font.PLAIN, 14));
        busqueda.add(campoCodigo);
        JButton buscar = new JButton("Buscar");
        buscar.setFont(Estilo.fuente(Font.PLAIN, 14));
        buscar.addActionListener(e -> buscarCodigo());
        campoCodigo.addActionListener(e -> buscarCodigo());
        busqueda.add(buscar);
        busqueda.add(Estilo.etiqueta("     Filtrar por nombre:", Font.PLAIN, 14, Estilo.TEXTO));
        campoFiltro.setFont(Estilo.fuente(Font.PLAIN, 14));
        campoFiltro.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });
        busqueda.add(campoFiltro);
        busqueda.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        add(busqueda, BorderLayout.NORTH);

        tabla.setFont(Estilo.fuente(Font.PLAIN, 13));
        tabla.getTableHeader().setFont(Estilo.fuente(Font.BOLD, 13));
        tabla.setRowHeight(24);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);
        int[] anchos = {80, 330, 60, 50, 70, 55, 55};
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabla.getSelectedRow() >= 0) {
                mostrarFicha(modelo.filas[tabla.getSelectedRow()]);
            }
        });
        JScrollPane izquierda = new JScrollPane(tabla);
        izquierda.setBorder(BorderFactory.createLineBorder(Estilo.BORDE));

        ficha.setEditable(false);
        ficha.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JScrollPane derecha = new JScrollPane(ficha);
        derecha.setBorder(BorderFactory.createLineBorder(Estilo.BORDE));
        derecha.setPreferredSize(new Dimension(470, 400));

        JSplitPane division = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, izquierda, derecha);
        division.setResizeWeight(0.6);
        division.setBorder(null);
        add(division, BorderLayout.CENTER);
    }

    /** Muestra un análisis nuevo. */
    void mostrar(Analisis nuevo) {
        analisis = nuevo;
        ListaEnlazada<Asignatura> ordenadas = nuevo.registro().asignaturasPorCodigo();
        todas = new Asignatura[ordenadas.tamano()];
        int i = 0;
        for (ListaEnlazada.Nodo<Asignatura> nodo = ordenadas.primero(); nodo != null; nodo = nodo.siguiente()) {
            todas[i++] = nodo.dato();
        }
        campoFiltro.setText("");
        filtrar();
        if (todas.length > 0) {
            seleccionar(todas[0]);
        } else {
            ficha.setText("");
        }
    }

    private void filtrar() {
        String texto = campoFiltro.getText().trim().toLowerCase();
        int cuantas = 0;
        Asignatura[] filas = new Asignatura[todas.length];
        for (Asignatura a : todas) {
            if (texto.isEmpty() || a.nombre().toLowerCase().contains(texto) || String.valueOf(a.id()).startsWith(texto)) {
                filas[cuantas++] = a;
            }
        }
        Asignatura[] visibles = new Asignatura[cuantas];
        for (int i = 0; i < cuantas; i++) {
            visibles[i] = filas[i];
        }
        modelo.filas = visibles;
        modelo.fireTableDataChanged();
    }

    private void buscarCodigo() {
        if (analisis == null) {
            return;
        }
        String texto = campoCodigo.getText().trim();
        long codigo;
        try {
            codigo = Long.parseLong(texto);
        } catch (NumberFormatException e) {
            ficha.setText(envolver("<p class='aviso'>El código <b>" + Estilo.html(texto) + "</b> no es un número.</p>"));
            return;
        }
        Asignatura encontrada = analisis.registro().buscar(codigo);
        if (encontrada == null) {
            tabla.clearSelection();
            ficha.setText(envolver("<p class='aviso'>No hay ninguna asignatura con el código <b>" + codigo + "</b>.</p>"));
            return;
        }
        campoFiltro.setText("");
        seleccionar(encontrada);
        if (encontrada.id() != codigo) {
            ficha.setText(ficha.getText().replace("<!--alias-->", "<p class='nota'>El código " + codigo
                    + " es una optativa que cumple esta casilla de la malla.</p>"));
        }
    }

    /** Selecciona una asignatura en la tabla y muestra su ficha. */
    void seleccionar(Asignatura asignatura) {
        for (int i = 0; i < modelo.filas.length; i++) {
            if (modelo.filas[i] == asignatura) {
                tabla.setRowSelectionInterval(i, i);
                Rectangle celda = tabla.getCellRect(i, 0, true);
                tabla.scrollRectToVisible(celda);
                mostrarFicha(asignatura);
                return;
            }
        }
        mostrarFicha(asignatura);
    }

    private void mostrarFicha(Asignatura a) {
        RegistroAsignaturas r = analisis.registro();
        ComponentesMalla bloques = analisis.componentes();
        StringBuilder h = new StringBuilder();
        h.append("<h1>").append(Estilo.html(a.nombre())).append("</h1>");
        h.append("<p class='sub'>[").append(a.id()).append("] · ").append(a.creditos()).append(" créditos · ")
                .append(Asignatura.nombreComponente(a.componente())).append("</p><!--alias-->");

        h.append("<table cellpadding='3'>");
        if (analisis.hayPlan()) {
            int semestre = analisis.plan().semestreDe(a.indice());
            fila(h, "Semestre en el plan", semestre > 0 ? String.valueOf(semestre) : "sin ubicar");
            fila(h, "Altura", analisis.altura()[a.indice()] + " (asignaturas de la cadena más larga que abre)");
            fila(h, "¿Crítica?", analisis.esCritica(a.indice())
                    ? "<b style='color:#B3261E'>sí</b>: si se atrasa, se atrasa la graduación" : "no, tiene holgura");
        }
        int bloque = bloques.bloqueDe(a.indice());
        int tam = bloques.tamanoBloque(bloque);
        fila(h, "Bloque de la malla", tam == 1 ? "suelta: no depende de nada ni la exige nada"
                : bloque + " (" + tam + " asignaturas conectadas por prerrequisitos)");
        if (a.requisitoCreditosTexto() != null) {
            fila(h, "Requisito especial", Estilo.html(a.requisitoCreditosTexto()));
        }
        h.append("</table>");

        seccion(h, "Prerrequisitos directos", a.prerrequisitos(), "ninguno: se puede cursar desde el primer semestre");
        seccion(h, "Todo lo que hay que aprobar antes", analisis.grafo().prerrequisitosTotales(a), "nada");
        seccion(h, "Abre directamente", a.dependientes(), "ninguna asignatura");
        ListaEnlazada<Asignatura> desbloquea = analisis.grafo().desbloqueaTotales(a);
        seccion(h, "Todo lo que desbloquea", desbloquea, "nada");
        if (analisis.hayPlan()) {
            ListaEnlazada<Asignatura> cadena = analisis.grafo().cadenaMasLarga(a, analisis.altura());
            if (cadena.tamano() > 1) {
                h.append("<h3>Cadena más larga que abre</h3><p>");
                boolean primera = true;
                for (ListaEnlazada.Nodo<Asignatura> nodo = cadena.primero(); nodo != null; nodo = nodo.siguiente()) {
                    h.append(primera ? "" : " &rarr; ").append(Estilo.html(nodo.dato().nombre()));
                    primera = false;
                }
                h.append("</p>");
            }
        }
        if (a.tieneOptativas()) {
            h.append("<h3>Optativas que cumplen esta casilla</h3><ul>");
            int mostradas = 0;
            for (ListaEnlazada.Nodo<String> nodo = a.optativas().primero(); nodo != null && mostradas < 12; nodo = nodo.siguiente(), mostradas++) {
                h.append("<li>").append(Estilo.html(nodo.dato())).append("</li>");
            }
            if (a.optativas().tamano() > mostradas) {
                h.append("<li>… y ").append(a.optativas().tamano() - mostradas).append(" más</li>");
            }
            h.append("</ul>");
        }
        h.append("<p class='nota'>Búsqueda por código: tabla hash, O(1). Prerrequisitos y desbloqueos totales: BFS sobre el grafo, O(n + e). "
                + "Bloque: conjuntos disjuntos. Lista ordenada por código: recorrido en orden del AVL.</p>");
        ficha.setText(envolver(h.toString()));
        ficha.setCaretPosition(0);
        if (r.cantidad() == 0) {
            ficha.setText("");
        }
    }

    private static void fila(StringBuilder h, String nombre, String valor) {
        h.append("<tr><td class='clave'>").append(nombre).append("</td><td>").append(valor).append("</td></tr>");
    }

    private static void seccion(StringBuilder h, String titulo, ListaEnlazada<Asignatura> lista, String vacio) {
        h.append("<h3>").append(titulo);
        if (lista == null) {
            h.append("</h3>");
            return;
        }
        if (lista.tamano() > 1) {
            h.append(" (").append(lista.tamano()).append(")");
        }
        h.append("</h3>");
        if (lista.estaVacia()) {
            h.append("<p class='vacio'>").append(vacio).append("</p>");
            return;
        }
        h.append("<p>");
        int mostradas = 0;
        for (ListaEnlazada.Nodo<Asignatura> nodo = lista.primero(); nodo != null && mostradas < 40; nodo = nodo.siguiente(), mostradas++) {
            h.append(mostradas == 0 ? "" : " · ").append(Estilo.html(nodo.dato().nombre()))
                    .append(" <span class='cod'>").append(nodo.dato().id()).append("</span>");
        }
        if (lista.tamano() > mostradas) {
            h.append(" · … y ").append(lista.tamano() - mostradas).append(" más");
        }
        h.append("</p>");
    }

    private static String envolver(String cuerpo) {
        return "<html><head><style>"
                + "body{font-family:'Segoe UI',sans-serif;font-size:12pt;color:#1B1F24}"
                + "h1{font-size:17pt;color:#1F4E79;margin:0 0 2px 0}"
                + "h3{font-size:12pt;color:#1F4E79;margin:12px 0 3px 0}"
                + ".sub{color:#5F6B76;margin-top:0}"
                + ".clave{color:#5F6B76;padding-right:10px}"
                + ".cod{color:#5F6B76;font-size:10pt}"
                + ".vacio{color:#5F6B76}"
                + ".nota{color:#5F6B76;font-size:10pt;margin-top:14px}"
                + ".aviso{color:#B3261E;font-size:13pt}"
                + "</style></head><body>" + cuerpo + "</body></html>";
    }

    /** Modelo de la tabla sobre un arreglo, sin colecciones de java.util. */
    private final class Modelo extends AbstractTableModel {
        private Asignatura[] filas = new Asignatura[0];

        @Override
        public int getRowCount() {
            return filas.length;
        }

        @Override
        public int getColumnCount() {
            return COLUMNAS.length;
        }

        @Override
        public String getColumnName(int columna) {
            return COLUMNAS[columna];
        }

        @Override
        public Object getValueAt(int fila, int columna) {
            Asignatura a = filas[fila];
            switch (columna) {
                case 0: return a.id();
                case 1: return a.nombre();
                case 2: return a.creditos();
                case 3: return String.valueOf(a.componente());
                case 4: return analisis.hayPlan() ? analisis.plan().semestreDe(a.indice()) : "-";
                case 5: return analisis.hayPlan() ? analisis.altura()[a.indice()] : "-";
                default: return analisis.componentes().bloqueDe(a.indice());
            }
        }
    }
}
