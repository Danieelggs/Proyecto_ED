package unal.graduacion.estructuras;

/**
 * Montículo binario de máximos sobre un arreglo.
 *
 * <p>El elemento de la posición {@code i} tiene sus hijos en {@code 2i + 1} y
 * {@code 2i + 2}, y su clave es mayor o igual que la de ambos, así que el
 * máximo siempre está en la posición 0. Insertar sube el elemento nuevo
 * mientras supere a su padre. Extraer el máximo deja un hueco en la raíz, lo
 * baja siempre por el hijo mayor hasta una hoja (una comparación por nivel) y
 * allí sube el último elemento del arreglo, que casi siempre se queda abajo
 * (variante de Floyd). Mover el hueco en lugar de intercambiar ahorra la mitad
 * de las escrituras.</p>
 *
 * <p>Costos: insertar y extraer O(log n), ver el máximo O(1). A diferencia del
 * AVL no guarda orden total ni punteros: solo un arreglo, por eso sus
 * constantes son menores.</p>
 *
 * @param <K> tipo de la clave de prioridad
 * @param <V> tipo del valor
 */
public class MonticuloMaximos<K extends Comparable<K>, V> {

    private Object[] claves;
    private Object[] valores;
    private int tamano;
    private long intercambios;

    /** Crea un montículo vacío. */
    public MonticuloMaximos() {
        this(16);
    }

    /**
     * @param capacidadInicial espacio reservado (crece solo si hace falta)
     */
    public MonticuloMaximos(int capacidadInicial) {
        int capacidad = Math.max(1, capacidadInicial);
        claves = new Object[capacidad];
        valores = new Object[capacidad];
    }

    @SuppressWarnings("unchecked")
    private K clave(int i) {
        return (K) claves[i];
    }

    /**
     * Inserta un elemento. O(log n); O(n) cuando el arreglo se duplica, O(1) amortizado.
     *
     * @param clave prioridad (no nula)
     * @param valor valor
     */
    public void insertar(K clave, V valor) {
        if (clave == null) {
            throw new IllegalArgumentException("La clave no puede ser nula");
        }
        if (tamano == claves.length) {
            crecer();
        }
        subir(tamano, clave, valor);
        tamano++;
    }

    /**
     * Quita y devuelve el valor de clave máxima. O(log n).
     *
     * @return el valor de mayor prioridad
     * @throws IllegalStateException si está vacío
     */
    @SuppressWarnings("unchecked")
    public V extraerMaximo() {
        if (tamano == 0) {
            throw new IllegalStateException("El montículo está vacío");
        }
        V maximo = (V) valores[0];
        tamano--;
        K ultima = clave(tamano);
        Object ultimoValor = valores[tamano];
        claves[tamano] = null;
        valores[tamano] = null;
        if (tamano > 0) {
            int hueco = bajarHueco();
            subir(hueco, ultima, ultimoValor);
        }
        return maximo;
    }

    /**
     * @return el valor de clave máxima, sin quitarlo. O(1).
     * @throws IllegalStateException si está vacío
     */
    @SuppressWarnings("unchecked")
    public V verMaximo() {
        if (tamano == 0) {
            throw new IllegalStateException("El montículo está vacío");
        }
        return (V) valores[0];
    }

    /**
     * @return la clave máxima, sin quitarla. O(1).
     * @throws IllegalStateException si está vacío
     */
    public K claveMaxima() {
        if (tamano == 0) {
            throw new IllegalStateException("El montículo está vacío");
        }
        return clave(0);
    }

    /** Sube el hueco de la posición i mientras el padre sea menor que la clave, y deja ahí la clave. O(log n). */
    private void subir(int i, K clave, Object valor) {
        while (i > 0) {
            int padre = (i - 1) / 2;
            if (clave(padre).compareTo(clave) >= 0) {
                break;
            }
            claves[i] = claves[padre];
            valores[i] = valores[padre];
            intercambios++;
            i = padre;
        }
        claves[i] = clave;
        valores[i] = valor;
    }

    /** Baja el hueco de la raíz por el hijo mayor hasta una hoja. O(log n). @return posición final del hueco */
    private int bajarHueco() {
        int i = 0;
        while (true) {
            int izquierdo = 2 * i + 1;
            if (izquierdo >= tamano) {
                return i;
            }
            int mayor = izquierdo;
            int derecho = izquierdo + 1;
            if (derecho < tamano && clave(derecho).compareTo(clave(izquierdo)) > 0) {
                mayor = derecho;
            }
            claves[i] = claves[mayor];
            valores[i] = valores[mayor];
            intercambios++;
            i = mayor;
        }
    }

    private void crecer() {
        Object[] nuevasClaves = new Object[claves.length * 2];
        Object[] nuevosValores = new Object[claves.length * 2];
        for (int i = 0; i < tamano; i++) {
            nuevasClaves[i] = claves[i];
            nuevosValores[i] = valores[i];
        }
        claves = nuevasClaves;
        valores = nuevosValores;
    }

    /** @return número de elementos. O(1). */
    public int tamano() {
        return tamano;
    }

    /** @return {@code true} si está vacío. O(1). */
    public boolean estaVacio() {
        return tamano == 0;
    }

    /** @return movimientos de elementos hechos desde que se creó (para el análisis). O(1). */
    public long intercambios() {
        return intercambios;
    }

    /**
     * Comprueba la propiedad de montículo: cada padre es mayor o igual que sus hijos. O(n).
     *
     * @return {@code true} si se cumple en todo el arreglo
     */
    public boolean esValido() {
        for (int i = 1; i < tamano; i++) {
            if (clave(i).compareTo(clave((i - 1) / 2)) > 0) {
                return false;
            }
        }
        return true;
    }
}
