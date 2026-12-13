package unal.graduacion.interfaz;

import unal.graduacion.modelo.Asignatura;

/** Acción que se ejecuta cuando el usuario hace clic en una asignatura. */
interface AlSeleccionar {

    /**
     * @param asignatura asignatura elegida
     */
    void asignatura(Asignatura asignatura);
}
