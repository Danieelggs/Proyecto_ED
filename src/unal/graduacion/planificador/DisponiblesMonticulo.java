package unal.graduacion.planificador;

import unal.graduacion.estructuras.MonticuloMaximos;
import unal.graduacion.modelo.Asignatura;

/**
 * Asignaturas disponibles en un montículo de máximos ordenado por (altura, ID).
 *
 * <p>Es la estructura de la entrega final. Agregar y extraer la mejor cuestan
 * O(log n), igual que en el AVL, pero el montículo es un solo arreglo: no
 * crea nodos ni hace rotaciones, así que sus constantes son menores. Como la
 * clave (altura, ID) nunca se repite, saca las mismas asignaturas que el AVL y
 * el plan resultante es idéntico.</p>
 */
public final class DisponiblesMonticulo implements Disponibles {

    private final MonticuloMaximos<ClavePrioridad, Asignatura> monticulo;
    private final int[] altura;

    /**
     * @param altura altura de cada asignatura, por índice interno
     */
    public DisponiblesMonticulo(int[] altura) {
        this.altura = altura;
        this.monticulo = new MonticuloMaximos<>(Math.max(16, altura.length / 4));
    }

    /** O(log n). */
    @Override
    public void agregar(Asignatura asignatura) {
        monticulo.insertar(new ClavePrioridad(altura[asignatura.indice()], asignatura.id()), asignatura);
    }

    /** O(log n). */
    @Override
    public Asignatura extraerMejor() {
        return monticulo.extraerMaximo();
    }

    @Override
    public int tamano() {
        return monticulo.tamano();
    }

    @Override
    public boolean estaVacia() {
        return monticulo.estaVacio();
    }

    @Override
    public String nombre() {
        return "Montículo";
    }
}
