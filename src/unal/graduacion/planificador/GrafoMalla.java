package unal.graduacion.planificador;

import unal.graduacion.estructuras.GrafoDirigido;
import unal.graduacion.estructuras.ListaEnlazada;
import unal.graduacion.modelo.Asignatura;
import unal.graduacion.modelo.RegistroAsignaturas;

/**
 * Grafo explícito de la malla: un vértice por asignatura (su índice interno) y
 * una arista de cada prerrequisito a la asignatura que lo exige.
 *
 * <p>Responde las consultas que la interfaz muestra de cada asignatura:</p>
 * <ul>
 *   <li>todo lo que hay que aprobar antes (BFS hacia atrás);</li>
 *   <li>todo lo que se desbloquea después (BFS hacia adelante);</li>
 *   <li>la cadena más larga que abre (sigue a un dependiente de altura h − 1);</li>
 *   <li>un ciclo, con DFS de tres colores, como segunda verificación de Kahn.</li>
 * </ul>
 * <p>Construirlo cuesta O(n + e); cada consulta, O(n + e) en el peor caso.</p>
 */
public final class GrafoMalla {

    private final RegistroAsignaturas registro;
    private final GrafoDirigido grafo;

    private GrafoMalla(RegistroAsignaturas registro, GrafoDirigido grafo) {
        this.registro = registro;
        this.grafo = grafo;
    }

    /**
     * Arma el grafo desde el registro. O(n + e).
     *
     * @param registro plan cargado
     * @return el grafo de la malla
     */
    public static GrafoMalla construir(RegistroAsignaturas registro) {
        int n = registro.cantidad();
        GrafoDirigido grafo = new GrafoDirigido(n);
        for (int i = 0; i < n; i++) {
            Asignatura asignatura = registro.obtener(i);
            for (ListaEnlazada.Nodo<Asignatura> nodo = asignatura.prerrequisitos().primero(); nodo != null; nodo = nodo.siguiente()) {
                grafo.agregarArista(nodo.dato().indice(), i);
            }
        }
        return new GrafoMalla(registro, grafo);
    }

    /** @return el grafo dirigido subyacente */
    public GrafoDirigido grafo() {
        return grafo;
    }

    /**
     * Todas las asignaturas que hay que aprobar antes de cursar esta (prerrequisitos directos e indirectos). O(n + e).
     *
     * @param asignatura asignatura consultada
     * @return lista de asignaturas, de la más cercana a la más lejana
     */
    public ListaEnlazada<Asignatura> prerrequisitosTotales(Asignatura asignatura) {
        return aAsignaturas(grafo.alcanzables(asignatura.indice(), true));
    }

    /**
     * Todas las asignaturas que esta desbloquea, directa o indirectamente. O(n + e).
     *
     * @param asignatura asignatura consultada
     * @return lista de asignaturas, de la más cercana a la más lejana
     */
    public ListaEnlazada<Asignatura> desbloqueaTotales(Asignatura asignatura) {
        return aAsignaturas(grafo.alcanzables(asignatura.indice(), false));
    }

    /**
     * La cadena más larga que empieza en una asignatura: en cada paso sigue al
     * dependiente con altura una unidad menor. O(largo × grado).
     *
     * @param asignatura asignatura inicial
     * @param altura     altura de cada asignatura (de {@link CalculadoraAlturas})
     * @return la cadena, empezando por la asignatura dada
     */
    public ListaEnlazada<Asignatura> cadenaMasLarga(Asignatura asignatura, int[] altura) {
        ListaEnlazada<Asignatura> cadena = new ListaEnlazada<>();
        int actual = asignatura.indice();
        cadena.agregarAlFinal(asignatura);
        while (altura[actual] > 1) {
            int siguiente = -1;
            for (int i = 0; i < grafo.gradoSalida(actual); i++) {
                int v = grafo.sucesor(actual, i);
                if (altura[v] == altura[actual] - 1 && (siguiente < 0 || registro.obtener(v).id() < registro.obtener(siguiente).id())) {
                    siguiente = v;
                }
            }
            if (siguiente < 0) {
                break;
            }
            actual = siguiente;
            cadena.agregarAlFinal(registro.obtener(actual));
        }
        return cadena;
    }

    /**
     * Busca un ciclo con DFS (segunda verificación, independiente de Kahn). O(n + e).
     *
     * @return asignaturas del ciclo en el sentido de las flechas, o lista vacía
     */
    public ListaEnlazada<Asignatura> cicloDFS() {
        return aAsignaturas(grafo.buscarCiclo());
    }

    private ListaEnlazada<Asignatura> aAsignaturas(int[] indices) {
        ListaEnlazada<Asignatura> lista = new ListaEnlazada<>();
        for (int indice : indices) {
            lista.agregarAlFinal(registro.obtener(indice));
        }
        return lista;
    }
}
