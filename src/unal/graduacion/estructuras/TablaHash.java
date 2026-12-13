package unal.graduacion.estructuras;

/**
 * Tabla hash con encadenamiento separado.
 *
 * <p>Cada casilla del arreglo guarda una lista simple de entradas cuyas claves
 * caen en esa casilla. La capacidad es siempre una potencia de 2 y la casilla
 * se calcula con los bits bajos del hash, después de mezclarlo con los altos
 * para que códigos parecidos (2016699, 2016700...) no choquen. Cuando el factor
 * de carga pasa de 0,75 la tabla duplica su capacidad y reubica las entradas.</p>
 *
 * <p>Costos esperados: insertar, buscar y eliminar O(1); redimensionar O(n),
 * que repartido entre las inserciones sigue siendo O(1) amortizado. En el
 * peor caso (todas las claves en la misma casilla) cada operación cuesta O(n).</p>
 *
 * @param <K> tipo de la clave (usa {@code hashCode} y {@code equals})
 * @param <V> tipo del valor
 */
public class TablaHash<K, V> {

    private static final int CAPACIDAD_INICIAL = 16;
    private static final double FACTOR_CARGA = 0.75;

    private static final class Entrada<K, V> {
        private final K clave;
        private V valor;
        private Entrada<K, V> siguiente;

        private Entrada(K clave, V valor, Entrada<K, V> siguiente) {
            this.clave = clave;
            this.valor = valor;
            this.siguiente = siguiente;
        }
    }

    private Entrada<K, V>[] casillas;
    private int tamano;
    private int limite;
    private int redimensiones;

    /** Crea una tabla vacía con 16 casillas. */
    public TablaHash() {
        this((int) (CAPACIDAD_INICIAL * FACTOR_CARGA));
    }

    /**
     * Crea una tabla con espacio para cerca de {@code esperados} entradas sin redimensionar.
     *
     * @param esperados número de entradas que se espera guardar
     */
    public TablaHash(int esperados) {
        int capacidad = CAPACIDAD_INICIAL;
        while (capacidad * FACTOR_CARGA < esperados) {
            capacidad <<= 1;
        }
        casillas = nuevoArreglo(capacidad);
        limite = (int) (capacidad * FACTOR_CARGA);
    }

    @SuppressWarnings("unchecked")
    private static <K, V> Entrada<K, V>[] nuevoArreglo(int capacidad) {
        return (Entrada<K, V>[]) new Entrada[capacidad];
    }

    /** Mezcla los bits altos del hash con los bajos. O(1). */
    private static int mezclar(Object clave) {
        int h = clave.hashCode();
        return h ^ (h >>> 16);
    }

    private int casilla(Object clave) {
        return mezclar(clave) & (casillas.length - 1);
    }

    /**
     * Inserta una entrada si la clave no estaba. O(1) esperado.
     *
     * @param clave clave (no nula)
     * @param valor valor
     * @return {@code false} si la clave ya estaba (la tabla no cambia)
     */
    public boolean insertar(K clave, V valor) {
        if (clave == null) {
            throw new IllegalArgumentException("La clave no puede ser nula");
        }
        int i = casilla(clave);
        for (Entrada<K, V> e = casillas[i]; e != null; e = e.siguiente) {
            if (e.clave.equals(clave)) {
                return false;
            }
        }
        casillas[i] = new Entrada<>(clave, valor, casillas[i]);
        tamano++;
        if (tamano > limite) {
            redimensionar();
        }
        return true;
    }

    /**
     * Inserta o reemplaza el valor de una clave. O(1) esperado.
     *
     * @param clave clave (no nula)
     * @param valor valor nuevo
     * @return el valor anterior, o {@code null} si la clave no estaba
     */
    public V poner(K clave, V valor) {
        int i = casilla(clave);
        for (Entrada<K, V> e = casillas[i]; e != null; e = e.siguiente) {
            if (e.clave.equals(clave)) {
                V anterior = e.valor;
                e.valor = valor;
                return anterior;
            }
        }
        insertar(clave, valor);
        return null;
    }

    /**
     * Busca el valor de una clave. O(1) esperado.
     *
     * @param clave clave buscada
     * @return el valor, o {@code null} si no está
     */
    public V buscar(K clave) {
        if (clave == null) {
            return null;
        }
        for (Entrada<K, V> e = casillas[casilla(clave)]; e != null; e = e.siguiente) {
            if (e.clave.equals(clave)) {
                return e.valor;
            }
        }
        return null;
    }

    /**
     * @param clave clave buscada
     * @return {@code true} si la clave está. O(1) esperado.
     */
    public boolean contiene(K clave) {
        if (clave == null) {
            return false;
        }
        for (Entrada<K, V> e = casillas[casilla(clave)]; e != null; e = e.siguiente) {
            if (e.clave.equals(clave)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Elimina una clave. O(1) esperado.
     *
     * @param clave clave a eliminar
     * @return el valor que tenía, o {@code null} si no estaba
     */
    public V eliminar(K clave) {
        int i = casilla(clave);
        Entrada<K, V> anterior = null;
        for (Entrada<K, V> e = casillas[i]; e != null; anterior = e, e = e.siguiente) {
            if (e.clave.equals(clave)) {
                if (anterior == null) {
                    casillas[i] = e.siguiente;
                } else {
                    anterior.siguiente = e.siguiente;
                }
                tamano--;
                return e.valor;
            }
        }
        return null;
    }

    /** Duplica la capacidad y reubica todas las entradas. O(n). */
    private void redimensionar() {
        Entrada<K, V>[] viejas = casillas;
        casillas = nuevoArreglo(viejas.length * 2);
        limite = (int) (casillas.length * FACTOR_CARGA);
        for (Entrada<K, V> cabeza : viejas) {
            Entrada<K, V> e = cabeza;
            while (e != null) {
                Entrada<K, V> siguiente = e.siguiente;
                int i = casilla(e.clave);
                e.siguiente = casillas[i];
                casillas[i] = e;
                e = siguiente;
            }
        }
        redimensiones++;
    }

    /**
     * Agrega todos los valores a una lista, en el orden de las casillas (sin orden útil). O(n + capacidad).
     *
     * @param destino lista donde se agregan
     */
    public void valores(ListaEnlazada<V> destino) {
        for (Entrada<K, V> cabeza : casillas) {
            for (Entrada<K, V> e = cabeza; e != null; e = e.siguiente) {
                destino.agregarAlFinal(e.valor);
            }
        }
    }

    /** @return número de entradas. O(1). */
    public int tamano() {
        return tamano;
    }

    /** @return {@code true} si no hay entradas. O(1). */
    public boolean estaVacia() {
        return tamano == 0;
    }

    /** @return número de casillas del arreglo. O(1). */
    public int capacidad() {
        return casillas.length;
    }

    /** @return veces que la tabla duplicó su capacidad. O(1). */
    public int redimensiones() {
        return redimensiones;
    }

    /** @return factor de carga actual (entradas / casillas). O(1). */
    public double factorCarga() {
        return (double) tamano / casillas.length;
    }

    /** @return largo de la cadena más larga: cuántas comparaciones cuesta la peor búsqueda. O(capacidad). */
    public int cadenaMasLarga() {
        int mayor = 0;
        for (Entrada<K, V> cabeza : casillas) {
            int largo = 0;
            for (Entrada<K, V> e = cabeza; e != null; e = e.siguiente) {
                largo++;
            }
            if (largo > mayor) {
                mayor = largo;
            }
        }
        return mayor;
    }
}
