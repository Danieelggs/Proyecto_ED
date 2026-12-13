package unal.graduacion.estructuras;

/**
 * Conjuntos disjuntos (unión-búsqueda) sobre los elementos 0 a n − 1.
 *
 * <p>Cada conjunto es un árbol guardado en el arreglo {@code padre}; la raíz
 * representa al conjunto. Usa las dos mejoras clásicas:</p>
 * <ul>
 *   <li><b>unión por rango</b>: la raíz del árbol más bajo cuelga de la del más alto;</li>
 *   <li><b>compresión de caminos</b>: al buscar la raíz, cada nodo del camino
 *       pasa a apuntar directamente a ella.</li>
 * </ul>
 * <p>Con ambas, una secuencia de m operaciones cuesta O(m·α(n)), donde α es la
 * inversa de la función de Ackermann (menor que 5 para cualquier n práctico):
 * en la práctica, O(1) por operación.</p>
 */
public class ConjuntosDisjuntos {

    private final int[] padre;
    private final int[] rango;
    private final int[] tamanoConjunto;
    private int conjuntos;

    /**
     * Crea n conjuntos de un solo elemento. O(n).
     *
     * @param n número de elementos
     */
    public ConjuntosDisjuntos(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("n no puede ser negativo");
        }
        padre = new int[n];
        rango = new int[n];
        tamanoConjunto = new int[n];
        for (int i = 0; i < n; i++) {
            padre[i] = i;
            tamanoConjunto[i] = 1;
        }
        conjuntos = n;
    }

    /**
     * Devuelve el representante del conjunto de x, comprimiendo el camino. O(α(n)) amortizado.
     *
     * @param x elemento, de 0 a n − 1
     * @return la raíz de su conjunto
     */
    public int encontrar(int x) {
        int raiz = x;
        while (padre[raiz] != raiz) {
            raiz = padre[raiz];
        }
        while (padre[x] != raiz) {
            int siguiente = padre[x];
            padre[x] = raiz;
            x = siguiente;
        }
        return raiz;
    }

    /**
     * Une los conjuntos de a y b. O(α(n)) amortizado.
     *
     * @param a elemento
     * @param b elemento
     * @return {@code false} si ya estaban en el mismo conjunto
     */
    public boolean unir(int a, int b) {
        int ra = encontrar(a);
        int rb = encontrar(b);
        if (ra == rb) {
            return false;
        }
        if (rango[ra] < rango[rb]) {
            int t = ra;
            ra = rb;
            rb = t;
        }
        padre[rb] = ra;
        tamanoConjunto[ra] += tamanoConjunto[rb];
        if (rango[ra] == rango[rb]) {
            rango[ra]++;
        }
        conjuntos--;
        return true;
    }

    /**
     * @param a elemento
     * @param b elemento
     * @return {@code true} si están en el mismo conjunto. O(α(n)).
     */
    public boolean conectados(int a, int b) {
        return encontrar(a) == encontrar(b);
    }

    /**
     * @param x elemento
     * @return cuántos elementos tiene su conjunto. O(α(n)).
     */
    public int tamanoDe(int x) {
        return tamanoConjunto[encontrar(x)];
    }

    /** @return número de conjuntos distintos. O(1). */
    public int cantidadConjuntos() {
        return conjuntos;
    }

    /** @return número de elementos. O(1). */
    public int cantidadElementos() {
        return padre.length;
    }
}
