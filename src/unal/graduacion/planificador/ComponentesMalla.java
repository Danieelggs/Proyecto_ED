package unal.graduacion.planificador;

import unal.graduacion.estructuras.ConjuntosDisjuntos;
import unal.graduacion.estructuras.ListaEnlazada;
import unal.graduacion.modelo.Asignatura;
import unal.graduacion.modelo.RegistroAsignaturas;

/**
 * Bloques de la malla: grupos de asignaturas unidas por prerrequisitos, sin
 * importar el sentido de las flechas.
 *
 * <p>Se calculan con conjuntos disjuntos: cada asignatura empieza sola y cada
 * prerrequisito une el conjunto de la asignatura con el de su prerrequisito.
 * Al final, dos asignaturas están en el mismo bloque si hay una cadena de
 * prerrequisitos que las conecta. Una asignatura que queda sola (como las de
 * libre elección) no condiciona a ninguna otra y puede ir en cualquier
 * semestre con cupo. Costo: O((n + e)·α(n)).</p>
 *
 * <p>Los bloques se numeran del más grande (1) al más pequeño.</p>
 */
public final class ComponentesMalla {

    private final int[] numero;
    private final int[] tamanos;
    private final int cantidad;

    private ComponentesMalla(int[] numero, int[] tamanos, int cantidad) {
        this.numero = numero;
        this.tamanos = tamanos;
        this.cantidad = cantidad;
    }

    /**
     * Calcula los bloques. O((n + e)·α(n)) más O(c²) para numerarlos por tamaño (c bloques).
     *
     * @param registro plan cargado
     * @return los bloques de la malla
     */
    public static ComponentesMalla calcular(RegistroAsignaturas registro) {
        int n = registro.cantidad();
        ConjuntosDisjuntos conjuntos = new ConjuntosDisjuntos(n);
        for (int i = 0; i < n; i++) {
            for (ListaEnlazada.Nodo<Asignatura> nodo = registro.obtener(i).prerrequisitos().primero(); nodo != null; nodo = nodo.siguiente()) {
                conjuntos.unir(i, nodo.dato().indice());
            }
        }
        int c = conjuntos.cantidadConjuntos();

        // Raíces en orden de aparición, con su tamaño.
        int[] raiz = new int[c];
        int[] tam = new int[c];
        int[] posicionDeRaiz = new int[n];
        for (int i = 0; i < n; i++) {
            posicionDeRaiz[i] = -1;
        }
        int usados = 0;
        for (int i = 0; i < n; i++) {
            int r = conjuntos.encontrar(i);
            if (posicionDeRaiz[r] < 0) {
                posicionDeRaiz[r] = usados;
                raiz[usados] = r;
                tam[usados] = conjuntos.tamanoDe(r);
                usados++;
            }
        }
        // Orden por tamaño descendente (inserción: estable, y los bloques son pocos).
        int[] orden = new int[c];
        for (int i = 0; i < c; i++) {
            orden[i] = i;
        }
        for (int i = 1; i < c; i++) {
            int actual = orden[i];
            int j = i - 1;
            while (j >= 0 && tam[orden[j]] < tam[actual]) {
                orden[j + 1] = orden[j];
                j--;
            }
            orden[j + 1] = actual;
        }
        int[] numeroDePosicion = new int[c];
        int[] tamanos = new int[c];
        for (int i = 0; i < c; i++) {
            numeroDePosicion[orden[i]] = i + 1;
            tamanos[i] = tam[orden[i]];
        }
        int[] numero = new int[n];
        for (int i = 0; i < n; i++) {
            numero[i] = numeroDePosicion[posicionDeRaiz[conjuntos.encontrar(i)]];
        }
        return new ComponentesMalla(numero, tamanos, c);
    }

    /** @return número de bloques. O(1). */
    public int cantidad() {
        return cantidad;
    }

    /**
     * @param indice índice interno de una asignatura
     * @return número de su bloque, de 1 (el más grande) a {@link #cantidad()}. O(1).
     */
    public int bloqueDe(int indice) {
        return numero[indice];
    }

    /**
     * @param bloque número de bloque, de 1 a {@link #cantidad()}
     * @return cuántas asignaturas tiene. O(1).
     */
    public int tamanoBloque(int bloque) {
        return tamanos[bloque - 1];
    }

    /** @return cuántos bloques tienen una sola asignatura. O(c). */
    public int sueltas() {
        int sueltas = 0;
        for (int t : tamanos) {
            if (t == 1) {
                sueltas++;
            }
        }
        return sueltas;
    }
}
