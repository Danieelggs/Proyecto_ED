package unal.graduacion.estructuras;

/**
 * Grafo dirigido con listas de adyacencia sobre los vértices 0 a n − 1.
 *
 * <p>Cada vértice guarda dos listas en arreglos que crecen al llenarse: sus
 * sucesores (aristas que salen) y sus predecesores (aristas que llegan). Así
 * se recorre el grafo en ambos sentidos en O(grado) por vértice, con memoria
 * O(n + e). Una matriz de adyacencia ocuparía O(n²).</p>
 *
 * <p>Incluye los recorridos que usa el planificador: orden topológico con el
 * algoritmo de Kahn, búsqueda de un ciclo con DFS y vértices alcanzables con
 * BFS, todos en O(n + e).</p>
 */
public class GrafoDirigido {

    private final int n;
    private final int[][] sucesores;
    private final int[] gradoSalida;
    private final int[][] predecesores;
    private final int[] gradoEntrada;
    private int aristas;

    /**
     * Crea un grafo sin aristas. O(n).
     *
     * @param n número de vértices
     */
    public GrafoDirigido(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("n no puede ser negativo");
        }
        this.n = n;
        sucesores = new int[n][];
        predecesores = new int[n][];
        gradoSalida = new int[n];
        gradoEntrada = new int[n];
    }

    /**
     * Agrega la arista u → v. O(1) amortizado.
     *
     * @param u origen
     * @param v destino
     */
    public void agregarArista(int u, int v) {
        validar(u);
        validar(v);
        sucesores[u] = agregar(sucesores[u], gradoSalida[u], v);
        gradoSalida[u]++;
        predecesores[v] = agregar(predecesores[v], gradoEntrada[v], u);
        gradoEntrada[v]++;
        aristas++;
    }

    private static int[] agregar(int[] lista, int usados, int valor) {
        if (lista == null) {
            lista = new int[2];
        } else if (usados == lista.length) {
            int[] mayor = new int[lista.length * 2];
            for (int i = 0; i < usados; i++) {
                mayor[i] = lista[i];
            }
            lista = mayor;
        }
        lista[usados] = valor;
        return lista;
    }

    private void validar(int v) {
        if (v < 0 || v >= n) {
            throw new IndexOutOfBoundsException("Vértice " + v + " fuera del grafo de " + n + " vértices");
        }
    }

    /** @return número de vértices. O(1). */
    public int cantidadVertices() {
        return n;
    }

    /** @return número de aristas. O(1). */
    public int cantidadAristas() {
        return aristas;
    }

    /** @param u vértice @return aristas que salen de u. O(1). */
    public int gradoSalida(int u) {
        return gradoSalida[u];
    }

    /** @param v vértice @return aristas que llegan a v. O(1). */
    public int gradoEntrada(int v) {
        return gradoEntrada[v];
    }

    /**
     * @param u vértice
     * @param i posición, de 0 a {@code gradoSalida(u) - 1}
     * @return el i-ésimo sucesor de u. O(1).
     */
    public int sucesor(int u, int i) {
        return sucesores[u][i];
    }

    /**
     * @param v vértice
     * @param i posición, de 0 a {@code gradoEntrada(v) - 1}
     * @return el i-ésimo predecesor de v. O(1).
     */
    public int predecesor(int v, int i) {
        return predecesores[v][i];
    }

    /**
     * Orden topológico con el algoritmo de Kahn: una cola de vértices con
     * grado de entrada 0. O(n + e).
     *
     * @return los vértices en orden topológico, o {@code null} si hay un ciclo
     */
    public int[] ordenTopologico() {
        int[] grado = new int[n];
        int[] cola = new int[n];
        int frente = 0;
        int fin = 0;
        for (int v = 0; v < n; v++) {
            grado[v] = gradoEntrada[v];
            if (grado[v] == 0) {
                cola[fin++] = v;
            }
        }
        while (frente < fin) {
            int u = cola[frente++];
            for (int i = 0; i < gradoSalida[u]; i++) {
                int v = sucesores[u][i];
                if (--grado[v] == 0) {
                    cola[fin++] = v;
                }
            }
        }
        return fin == n ? cola : null;
    }

    /**
     * Busca un ciclo con una DFS iterativa de tres colores: blanco (sin
     * visitar), gris (en la pila de la DFS) y negro (terminado). Una arista
     * hacia un vértice gris cierra un ciclo. O(n + e).
     *
     * @return los vértices de un ciclo en el sentido de las flechas, o un arreglo vacío si no hay
     */
    public int[] buscarCiclo() {
        final byte blanco = 0;
        final byte gris = 1;
        final byte negro = 2;
        byte[] color = new byte[n];
        int[] padre = new int[n];
        int[] siguienteHijo = new int[n];
        int[] pila = new int[n];
        for (int inicio = 0; inicio < n; inicio++) {
            if (color[inicio] != blanco) {
                continue;
            }
            int tope = 0;
            pila[tope++] = inicio;
            color[inicio] = gris;
            padre[inicio] = -1;
            while (tope > 0) {
                int u = pila[tope - 1];
                if (siguienteHijo[u] < gradoSalida[u]) {
                    int v = sucesores[u][siguienteHijo[u]++];
                    if (color[v] == blanco) {
                        color[v] = gris;
                        padre[v] = u;
                        pila[tope++] = v;
                    } else if (color[v] == gris) {
                        return reconstruirCiclo(padre, u, v);
                    }
                } else {
                    color[u] = negro;
                    tope--;
                }
            }
        }
        return new int[0];
    }

    /** El ciclo va de v a u siguiendo los padres de la DFS, y cierra con la arista u → v. */
    private int[] reconstruirCiclo(int[] padre, int u, int v) {
        int largo = 1;
        for (int x = u; x != v; x = padre[x]) {
            largo++;
        }
        int[] ciclo = new int[largo];
        int i = largo - 1;
        for (int x = u; x != v; x = padre[x]) {
            ciclo[i--] = x;
        }
        ciclo[0] = v;
        return ciclo;
    }

    /**
     * Vértices alcanzables desde un origen con una BFS. O(n + e).
     *
     * @param origen     vértice de partida (no se incluye en el resultado)
     * @param haciaAtras {@code true} para seguir las aristas al revés (predecesores)
     * @return los vértices alcanzables, en el orden en que la BFS los encontró
     */
    public int[] alcanzables(int origen, boolean haciaAtras) {
        validar(origen);
        boolean[] visto = new boolean[n];
        int[] cola = new int[n];
        int frente = 0;
        int fin = 0;
        cola[fin++] = origen;
        visto[origen] = true;
        while (frente < fin) {
            int u = cola[frente++];
            int grado = haciaAtras ? gradoEntrada[u] : gradoSalida[u];
            for (int i = 0; i < grado; i++) {
                int v = haciaAtras ? predecesores[u][i] : sucesores[u][i];
                if (!visto[v]) {
                    visto[v] = true;
                    cola[fin++] = v;
                }
            }
        }
        int[] resultado = new int[fin - 1];
        for (int i = 1; i < fin; i++) {
            resultado[i - 1] = cola[i];
        }
        return resultado;
    }

    /**
     * Cuenta las componentes conexas del grafo sin dirección con BFS. Sirve
     * para comparar con {@link ConjuntosDisjuntos}. O(n + e).
     *
     * @return número de componentes
     */
    public int contarComponentesBFS() {
        boolean[] visto = new boolean[n];
        int[] cola = new int[n];
        int componentes = 0;
        for (int inicio = 0; inicio < n; inicio++) {
            if (visto[inicio]) {
                continue;
            }
            componentes++;
            int frente = 0;
            int fin = 0;
            cola[fin++] = inicio;
            visto[inicio] = true;
            while (frente < fin) {
                int u = cola[frente++];
                for (int i = 0; i < gradoSalida[u]; i++) {
                    int v = sucesores[u][i];
                    if (!visto[v]) {
                        visto[v] = true;
                        cola[fin++] = v;
                    }
                }
                for (int i = 0; i < gradoEntrada[u]; i++) {
                    int v = predecesores[u][i];
                    if (!visto[v]) {
                        visto[v] = true;
                        cola[fin++] = v;
                    }
                }
            }
        }
        return componentes;
    }
}
