package unal.graduacion.pruebas;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;

import unal.graduacion.estructuras.ArbolAVL;
import unal.graduacion.estructuras.ArbolBST;
import unal.graduacion.estructuras.Cola;
import unal.graduacion.estructuras.ConjuntosDisjuntos;
import unal.graduacion.estructuras.GrafoDirigido;
import unal.graduacion.estructuras.ListaEnlazada;
import unal.graduacion.estructuras.MonticuloMaximos;
import unal.graduacion.estructuras.Pila;
import unal.graduacion.estructuras.TablaHash;
import unal.graduacion.io.CargadorPlan;
import unal.graduacion.medicion.GeneradorAleatorio;
import unal.graduacion.medicion.GeneradorPlanes;
import unal.graduacion.modelo.Asignatura;
import unal.graduacion.modelo.RegistroAsignaturas;
import unal.graduacion.planificador.Analisis;
import unal.graduacion.planificador.CalculadoraAlturas;
import unal.graduacion.planificador.ComponentesMalla;
import unal.graduacion.planificador.CotaInferior;
import unal.graduacion.planificador.DisponiblesAVL;
import unal.graduacion.planificador.DisponiblesLista;
import unal.graduacion.planificador.DisponiblesMonticulo;
import unal.graduacion.planificador.GrafoMalla;
import unal.graduacion.planificador.Plan;
import unal.graduacion.planificador.Planificador;
import unal.graduacion.planificador.Semestre;
import unal.graduacion.planificador.ValidadorCiclos;
import unal.graduacion.planificador.VerificadorPlan;

/**
 * Pruebas funcionales con respuesta conocida. No dependen de JUnit, así que
 * corren con el mismo {@code javac} del proyecto:
 * <pre>java -cp out unal.graduacion.pruebas.PruebasFuncionales</pre>
 * o, con el programa completo, {@code java -cp out unal.graduacion.Main --pruebas}.
 * Deben ejecutarse desde la raíz del repositorio (usan los archivos de datos/).
 */
public final class PruebasFuncionales {

    private PrintStream out;
    private int aprobadas;
    private int fallidas;

    private PruebasFuncionales(PrintStream out) {
        this.out = out;
    }

    /**
     * Corre todas las pruebas.
     *
     * @param out salida
     * @return número de pruebas fallidas
     */
    public static int ejecutar(PrintStream out) {
        PruebasFuncionales p = new PruebasFuncionales(out);
        p.grupo("Lista enlazada", p::lista);
        p.grupo("Cola circular", p::cola);
        p.grupo("Pila", p::pila);
        p.grupo("Árbol AVL", p::avl);
        p.grupo("BST sin balanceo", p::bst);
        p.grupo("Registro de asignaturas desde el archivo (RF1, RF2)", p::carga);
        p.grupo("Ciclos (RF3)", p::ciclos);
        p.grupo("Planificador y cotas (RF4 a RF6)", p::planificador);
        p.grupo("Requisito de créditos", p::creditos);
        p.grupo("Planes aleatorios", p::aleatorios);
        p.grupo("Malla real 2A74", p::mallaReal);
        p.grupo("Tabla hash", p::hash);
        p.grupo("Registro con tabla hash", p::registroHash);
        p.grupo("Montículo de máximos", p::monticulo);
        p.grupo("Planificador con montículo", p::planificadorMonticulo);
        p.grupo("Grafo dirigido", p::grafo);
        p.grupo("Grafo de la malla", p::grafoMalla);
        p.grupo("Conjuntos disjuntos", p::conjuntos);
        p.grupo("Bloques de la malla", p::bloquesMalla);
        out.println();
        out.println("Resultado: " + p.aprobadas + " verificaciones correctas, " + p.fallidas + " fallidas.");
        return p.fallidas;
    }

    /** @param args no se usan */
    public static void main(String[] args) {
        System.exit(ejecutar(System.out) == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------ estructuras

    private void lista() {
        ListaEnlazada<String> lista = new ListaEnlazada<>();
        verificar(lista.estaVacia(), "una lista nueva está vacía");
        lista.agregarAlFinal("b");
        lista.agregarAlFinal("c");
        lista.agregarAlInicio("a");
        verificar(lista.tamano() == 3 && "a".equals(lista.obtener(0)) && "c".equals(lista.obtener(2)), "agrega al inicio y al final");
        verificar(lista.contiene("b") && !lista.contiene("z"), "contiene");
        verificar(lista.eliminar("c") && "b".equals(lista.obtenerUltimo()), "eliminar el último actualiza la cola de la lista");
        lista.agregarAlFinal("d");
        verificar("d".equals(lista.obtenerUltimo()) && lista.tamano() == 3, "agregar después de eliminar el último");
        verificar("a".equals(lista.eliminarPrimero()) && "b".equals(lista.obtenerPrimero()), "eliminar el primero");
        lista.limpiar();
        verificar(lista.estaVacia() && lista.primero() == null, "limpiar");
    }

    private void cola() {
        Cola<Integer> cola = new Cola<>(4);
        for (int i = 1; i <= 3; i++) {
            cola.encolar(i);
        }
        verificar(cola.desencolar() == 1 && cola.desencolar() == 2, "FIFO");
        for (int i = 4; i <= 8; i++) {
            cola.encolar(i); // da la vuelta al arreglo y obliga a crecer
        }
        boolean enOrden = true;
        for (int esperado = 3; esperado <= 8; esperado++) {
            enOrden &= cola.desencolar() == esperado;
        }
        verificar(enOrden && cola.estaVacia(), "conserva el orden al dar la vuelta y al crecer");
        verificar(lanza(cola::desencolar), "desencolar una cola vacía lanza excepción");
    }

    private void pila() {
        Pila<Integer> pila = new Pila<>(2);
        for (int i = 1; i <= 100; i++) {
            pila.apilar(i);
        }
        boolean lifo = true;
        for (int esperado = 100; esperado >= 1; esperado--) {
            lifo &= pila.desapilar() == esperado;
        }
        verificar(lifo && pila.estaVacia(), "LIFO con crecimiento del arreglo");
        verificar(lanza(pila::desapilar), "desapilar una pila vacía lanza excepción");
    }

    private void avl() {
        ArbolAVL<Long, String> avl = new ArbolAVL<>();
        int n = 10_000;
        for (long i = 1; i <= n; i++) {
            avl.insertar(i, "v" + i); // claves ordenadas: el peor caso para un BST
        }
        double maxima = 1.4405 * (Math.log(n + 2) / Math.log(2)) - 0.3277;
        verificar(avl.esValido(), "insertar 10.000 claves ordenadas deja un AVL válido");
        verificar(avl.altura() <= maxima, "altura " + avl.altura() + " <= 1,44·log2(n + 2)");
        verificar(!avl.insertar(5L, "otra") && avl.tamano() == n, "no admite claves repetidas");
        verificar("v777".equals(avl.buscar(777L)) && avl.buscar(0L) == null, "buscar");
        for (long i = 2; i <= n; i += 2) {
            avl.eliminar(i);
        }
        verificar(avl.esValido() && avl.tamano() == n / 2 && !avl.contiene(500L) && avl.contiene(501L), "eliminar la mitad");
        verificar(avl.extraerMaximo().equals("v" + (n - 1)) && avl.extraerMinimo().equals("v1"), "extraer máximo y mínimo");

        // Operaciones aleatorias contra un arreglo de referencia
        ArbolAVL<Long, Long> aleatorio = new ArbolAVL<>();
        boolean[] presente = new boolean[2000];
        GeneradorAleatorio azar = new GeneradorAleatorio(7);
        boolean coincide = true;
        for (int paso = 0; paso < 20_000; paso++) {
            int clave = azar.entero(presente.length);
            if (azar.entero(3) == 0) {
                Long quitado = aleatorio.eliminar((long) clave);
                coincide &= (quitado != null) == presente[clave];
                presente[clave] = false;
            } else {
                coincide &= aleatorio.insertar((long) clave, (long) clave) != presente[clave];
                presente[clave] = true;
            }
        }
        int cuenta = 0;
        for (boolean p : presente) {
            cuenta += p ? 1 : 0;
        }
        verificar(coincide && aleatorio.esValido() && aleatorio.tamano() == cuenta, "20.000 inserciones y eliminaciones aleatorias");

        ListaEnlazada<Long> claves = new ListaEnlazada<>();
        aleatorio.clavesEnOrden(claves);
        boolean ascendente = true;
        Long anterior = null;
        for (ListaEnlazada.Nodo<Long> nodo = claves.primero(); nodo != null; nodo = nodo.siguiente()) {
            ascendente &= anterior == null || anterior < nodo.dato();
            anterior = nodo.dato();
        }
        verificar(ascendente, "recorrido en orden ascendente");
    }

    private void bst() {
        ArbolBST<Long, String> bst = new ArbolBST<>();
        for (long i = 1; i <= 2000; i++) {
            bst.insertar(i, "v");
        }
        verificar(bst.altura() == 2000, "con claves ordenadas degenera en una lista (altura = n)");
        verificar(bst.buscar(1999L) != null && bst.buscar(0L) == null, "buscar en el BST degenerado");
    }

    // ------------------------------------------------------------------ carga

    private void carga() {
        CargadorPlan.Resultado ejemplo = cargar("datos/plan_ejemplo.txt");
        if (ejemplo != null) {
            RegistroAsignaturas r = ejemplo.registro();
            verificar(ejemplo.exitoso() && ejemplo.k() == 3, "carga el ejemplo del README con k = 3");
            verificar(r.cantidad() == 6 && r.cantidadPrerrequisitos() == 4, "6 asignaturas y 4 prerrequisitos");
            verificar(prerrequisitosDe(r, 107).equals("105,106") && prerrequisitosDe(r, 104).equals("101")
                    && prerrequisitosDe(r, 101).isEmpty(), "registra cada asignatura con su ID y su lista de prerrequisitos");
            boolean todas = true;
            for (long id : new long[] {101, 102, 104, 105, 106, 107}) {
                todas &= r.buscar(id) != null && r.buscar(id).id() == id;
            }
            verificar(todas && r.buscar(103) == null, "cada ID del archivo se encuentra en el AVL; uno que no está da null (RF2)");
            Asignatura ed = r.buscar(107);
            verificar(ed != null && ed.gradoEntrada() == 2 && "Estructuras de Datos".equals(ed.nombre()), "acceso por ID (RF2)");
        }

        CargadorPlan.Resultado errores = cargar("datos/errores.txt");
        if (errores != null) {
            verificar(errores.errores().tamano() == 5, "detecta los 5 errores del archivo de errores (hay " + errores.errores().tamano() + ")");
            verificar(errores.advertencias().tamano() == 1, "el prerrequisito repetido es solo una advertencia");
            verificar(contiene(errores.errores(), "duplicado"), "ID duplicado");
            verificar(contiene(errores.errores(), "no existe"), "prerrequisito inexistente");
            verificar(contiene(errores.errores(), "sí misma"), "una asignatura no puede exigirse a sí misma");
            verificar(contiene(errores.errores(), "no es un número"), "ID no numérico");
            verificar(contiene(errores.errores(), "créditos"), "créditos inválidos");
            Asignatura once = errores.registro().buscar(11);
            verificar(once != null && once.gradoEntrada() == 1, "acepta prerrequisitos definidos más abajo (dos pasadas)");
        }

        verificar(!CargadorPlan.cargarTexto("1;A;\n2;B;1\n").exitoso(), "rechaza un archivo sin k");
        verificar(!CargadorPlan.cargarTexto("0\n1;A;\n").exitoso(), "rechaza k = 0");
        verificar(!CargadorPlan.cargarTexto("2\n1\n").exitoso(), "rechaza una línea con un solo campo");
        verificar(!CargadorPlan.cargarTexto("2\n1;A;cr>=x\n").exitoso(), "rechaza un requisito de créditos mal escrito");
        CargadorPlan.Resultado bom = CargadorPlan.cargarTexto("﻿2\n1;A;\n");
        verificar(bom.exitoso() && bom.k() == 2, "ignora la marca BOM de Windows");
        CargadorPlan.Resultado completa = CargadorPlan.cargarTexto("2\n1;A;;3;C;77 Opción X (4 cr)|Opción Y\n2;B;1,crC>=3;4;B\n");
        Asignatura b = completa.registro().buscar(2);
        verificar(completa.exitoso() && b.creditos() == 4 && b.componente() == 'B', "lee créditos y componente");
        verificar(b.creditosMinimos() == 3 && b.componenteRequisito() == 'C', "lee el requisito crC>=N");
        verificar(completa.registro().buscar(1).optativas().tamano() == 2, "lee las optativas separadas por |");
        verificar(completa.registro().buscar(77) == completa.registro().buscar(1), "el código de una optativa encuentra su casilla");
        verificar(!CargadorPlan.cargarTexto("2\n1;A;;3;X\n").exitoso(), "rechaza un componente distinto de B, C, L o P");
        verificar(!CargadorPlan.cargarTexto("2\n1;A;cr>=3,crC>=2;3;C\n").exitoso(), "rechaza dos requisitos de créditos en una asignatura");
    }

    private void ciclos() {
        CargadorPlan.Resultado carga = cargar("datos/ciclo.txt");
        if (carga == null) {
            return;
        }
        ValidadorCiclos.Resultado v = ValidadorCiclos.validar(carga.registro());
        verificar(!v.esAciclico(), "detecta el ciclo");
        verificar(v.bloqueadas().tamano() == 4, "bloqueadas: las 3 del ciclo y la que depende de él");
        verificar(v.ciclo().tamano() == 3, "el ciclo tiene 3 asignaturas");
        boolean cerrado = true;
        ListaEnlazada<Asignatura> ciclo = v.ciclo();
        for (int i = 0; i < ciclo.tamano(); i++) {
            Asignatura actual = ciclo.obtener(i);
            Asignatura siguiente = ciclo.obtener((i + 1) % ciclo.tamano());
            cerrado &= siguiente.prerrequisitos().contiene(actual);
        }
        verificar(cerrado, "cada asignatura del ciclo es prerrequisito de la siguiente");
        verificar(!Analisis.ejecutar(carga.registro(), 2).hayPlan(), "no se planifica un plan con ciclos");
    }

    // ------------------------------------------------------------------ planificador

    private void planificador() {
        CargadorPlan.Resultado ejemplo = cargar("datos/plan_ejemplo.txt");
        if (ejemplo != null) {
            Analisis a = Analisis.ejecutar(ejemplo.registro(), 3);
            Plan plan = a.plan();
            verificarPlan(ejemplo.registro(), plan, "ejemplo del README");
            verificar(plan.cantidadSemestres() == 3 && a.esOptimoGarantizado(), "ejemplo del README: 3 semestres, óptimo garantizado");
            Semestre primero = plan.semestres().obtenerPrimero();
            verificar(primero.asignaturas().obtener(0).id() == 102 && primero.asignaturas().obtener(1).id() == 101
                    && primero.asignaturas().obtener(2).id() == 106, "desempate: mayor altura y luego ID menor (102, 101, 106)");
        }

        RegistroAsignaturas cadena = CargadorPlan.cargarTexto("4\n1;A;\n2;B;1\n3;C;2\n4;D;3\n5;E;4\n6;F;5\n").registro();
        verificar(Analisis.ejecutar(cadena, 4).plan().cantidadSemestres() == 6, "una cadena de 6 necesita 6 semestres con cualquier k");

        RegistroAsignaturas libres = CargadorPlan.cargarTexto("3\n1;A;\n2;B;\n3;C;\n4;D;\n5;E;\n6;F;\n7;G;\n8;H;\n9;I;\n10;J;\n").registro();
        verificar(Analisis.ejecutar(libres, 3).plan().cantidadSemestres() == 4, "10 asignaturas sin prerrequisitos y k = 3: techo(10/3) = 4");
        verificar(Analisis.ejecutar(libres, 1).plan().cantidadSemestres() == 10, "k = 1: un semestre por asignatura");

        CargadorPlan.Resultado reforzada = cargar("datos/cota_reforzada.txt");
        if (reforzada != null) {
            Analisis a = Analisis.ejecutar(reforzada.registro(), 2);
            verificar(a.plan().cantidadSemestres() == 4, "S1, S2, S3 -> M -> N con k = 2: 4 semestres");
            verificar(a.cota().simple() == 3 && a.cota().reforzada() == 4, "cota simple 3, cota reforzada 4");
            verificar(a.esOptimoGarantizado(), "solo la cota reforzada certifica que es óptimo");
        }
    }

    private void creditos() {
        RegistroAsignaturas r = CargadorPlan.cargarTexto("3\n1;A;;3\n2;B;;3\n3;Trabajo;cr>=6;6\n").registro();
        Plan plan = Analisis.ejecutar(r, 3).plan();
        verificarPlan(r, plan, "requisito de créditos totales");
        verificar(plan.cantidadSemestres() == 2 && plan.semestreDe(r.buscar(3).indice()) == 2,
                "cr>=6 espera a que A y B sumen 6 créditos");

        RegistroAsignaturas porComponente = CargadorPlan.cargarTexto(
                "4\n1;A;;3;C\n2;B;;4;B\n3;D;1;3;C\n4;Trabajo;crC>=6;6;C\n").registro();
        Plan planComponente = Analisis.ejecutar(porComponente, 4).plan();
        verificarPlan(porComponente, planComponente, "requisito por componente");
        verificar(planComponente.semestreDe(porComponente.buscar(4).indice()) == 3,
                "crC>=6 no cuenta los créditos de B: espera a A y D (semestre 3)");

        RegistroAsignaturas imposible = CargadorPlan.cargarTexto("3\n1;A;;3;C\n2;B;;9;B\n3;Trabajo;crC>=6;6;C\n").registro();
        Plan incompleto = Analisis.ejecutar(imposible, 3).plan();
        verificar(!incompleto.esCompleto() && incompleto.problema().contains("componente C"),
                "avisa si un requisito de créditos es inalcanzable");
    }

    private void aleatorios() {
        GeneradorAleatorio azar = new GeneradorAleatorio(99);
        boolean validos = true;
        boolean cotaValida = true;
        boolean iguales = true;
        for (int i = 0; i < 300; i++) {
            int n = 1 + azar.entero(80);
            int k = 1 + azar.entero(6);
            GeneradorPlanes.PlanCrudo crudo = GeneradorPlanes.generar(n, k, 3, 1 + azar.entero(n), 1000 + i);
            RegistroAsignaturas r = GeneradorPlanes.registrar(crudo);
            ValidadorCiclos.Resultado v = ValidadorCiclos.validar(r);
            int[] altura = CalculadoraAlturas.calcular(r, v.ordenTopologico());
            Plan plan = Planificador.planificar(r, k, altura);
            Plan conLista = Planificador.planificar(r, k, new DisponiblesLista(altura));
            CotaInferior cota = CotaInferior.calcular(altura, n, k);
            validos &= v.esAciclico() && VerificadorPlan.verificar(r, plan) == null;
            cotaValida &= cota.simple() <= cota.reforzada() && cota.reforzada() <= plan.cantidadSemestres();
            iguales &= conLista.cantidadSemestres() == plan.cantidadSemestres();
        }
        verificar(validos, "300 planes aleatorios: todos acíclicos y con planes válidos");
        verificar(cotaValida, "cota simple <= cota reforzada <= semestres del plan");
        verificar(iguales, "la lista y el AVL eligen lo mismo (misma prioridad)");
    }

    private void mallaReal() {
        CargadorPlan.Resultado carga = cargar("datos/plan_2A74.txt");
        if (carga != null) {
            RegistroAsignaturas r = carga.registro();
            verificar(carga.exitoso() && carga.advertencias().estaVacia(), "carga la malla sin errores ni advertencias");
            verificar(r.cantidad() == 49 && r.creditosTotales() == 165 && carga.k() == 6, "49 asignaturas, 165 créditos, k = 6");
            Analisis a = Analisis.ejecutar(r, carga.k());
            verificar(a.hayPlan(), "la malla no tiene ciclos");
            verificar(a.cota().porCadena() == 7, "cadena más larga: 7 (Cálculo diferencial -> ... -> Modelos estocásticos)");
            verificarPlan(r, a.plan(), "malla 2A74");
            Asignatura taller = r.buscar(2024045);
            Asignatura trabajo = r.buscar(2025974);
            Asignatura gerencia = r.buscar(2015702);
            int semestreTaller = a.plan().semestreDe(taller.indice());
            verificar(creditosAntes(a.plan(), semestreTaller, 'C') >= 40
                    && a.plan().semestreDe(gerencia.indice()) < semestreTaller,
                    "Taller: después de 40 créditos disciplinares y de Gerencia y gestión de proyectos");
            verificar(creditosAntes(a.plan(), a.plan().semestreDe(trabajo.indice()), 'C') >= 60,
                    "Trabajo de grado: después de 60 créditos disciplinares");
            verificar(r.buscar(1000017).gradoEntrada() == 2, "Electricidad y magnetismo exige Mecánica y Cálculo integral");
            verificar(r.buscar(2016377) == r.buscar(1000004), "el código de una optativa (2016377) encuentra Cálculo diferencial");
            verificar(r.buscar(2016722) != null && r.cantidadAlias() > 40, "códigos del Acuerdo 11 de 2023 y de sus optativas");
            out.println("    (con k = 6 el plan usa " + a.plan().cantidadSemestres() + " semestres; cota "
                    + a.cota().reforzada() + "; la malla sugiere 10)");
        }
        CargadorPlan.Resultado nivelacion = cargar("datos/plan_2A74_nivelacion.txt");
        if (nivelacion != null) {
            RegistroAsignaturas r = nivelacion.registro();
            Analisis a = Analisis.ejecutar(r, nivelacion.k());
            verificar(nivelacion.exitoso() && r.cantidad() == 55 && r.creditosTotales() == 185, "con nivelación: 55 asignaturas, 185 créditos");
            verificar(a.hayPlan() && a.cota().porCadena() == 8, "con nivelación la cadena más larga es 8");
            verificarPlan(r, a.plan(), "malla con nivelación");
        }
    }


    // ------------------------------------------------------------------ entrega final

    private void hash() {
        TablaHash<Long, String> tabla = new TablaHash<>();
        verificar(tabla.estaVacia() && tabla.capacidad() == 16, "una tabla nueva está vacía y tiene 16 casillas");
        GeneradorAleatorio azar = new GeneradorAleatorio(11);
        long[] claves = new long[5000];
        boolean insertoTodas = true;
        for (int i = 0; i < claves.length; i++) {
            claves[i] = 1_000_000L + i * 7L + azar.entero(3);
            insertoTodas &= tabla.insertar(claves[i], "v" + i);
        }
        verificar(insertoTodas && tabla.tamano() == 5000, "inserta 5000 códigos distintos");
        boolean encuentraTodas = true;
        for (int i = 0; i < claves.length; i++) {
            encuentraTodas &= ("v" + i).equals(tabla.buscar(claves[i]));
        }
        verificar(encuentraTodas, "encuentra cada código con su valor");
        verificar(!tabla.insertar(claves[10], "otro") && "v10".equals(tabla.buscar(claves[10])), "no inserta un código repetido");
        verificar(tabla.buscar(42L) == null && !tabla.contiene(42L), "un código que no está devuelve null");
        verificar(tabla.redimensiones() > 0 && tabla.factorCarga() <= 0.75, "crece al pasar el factor de carga 0,75");
        verificar(tabla.cadenaMasLarga() <= 8, "la cadena más larga es corta (" + tabla.cadenaMasLarga() + " entradas)");
        verificar("v20".equals(tabla.eliminar(claves[20])) && !tabla.contiene(claves[20]) && tabla.tamano() == 4999, "elimina un código");
        verificar(tabla.poner(claves[30], "nuevo") != null && "nuevo".equals(tabla.buscar(claves[30])), "reemplaza el valor de un código");
    }

    private void monticulo() {
        MonticuloMaximos<Integer, Integer> m = new MonticuloMaximos<>(4);
        verificar(m.estaVacio(), "un montículo nuevo está vacío");
        GeneradorAleatorio azar = new GeneradorAleatorio(5);
        for (int i = 0; i < 2000; i++) {
            int x = azar.entero(500);
            m.insertar(x, x);
        }
        verificar(m.tamano() == 2000 && m.esValido(), "inserta 2000 claves y conserva la propiedad de montículo");
        int maximoVisto = m.claveMaxima();
        boolean descendente = true;
        int anterior = Integer.MAX_VALUE;
        while (!m.estaVacio()) {
            int x = m.extraerMaximo();
            descendente &= x <= anterior;
            anterior = x;
        }
        verificar(descendente, "extrae las claves de mayor a menor (como heapsort)");
        verificar(maximoVisto <= 499, "la raíz era el máximo");
        verificar(lanza(m::extraerMaximo), "extraer de un montículo vacío lanza IllegalStateException");
    }

    private void grafo() {
        // 0 -> 1 -> 3, 0 -> 2 -> 3, 4 suelto
        GrafoDirigido g = new GrafoDirigido(5);
        g.agregarArista(0, 1);
        g.agregarArista(0, 2);
        g.agregarArista(1, 3);
        g.agregarArista(2, 3);
        verificar(g.cantidadAristas() == 4 && g.gradoEntrada(3) == 2 && g.gradoSalida(0) == 2, "cuenta aristas y grados");
        int[] orden = g.ordenTopologico();
        int[] posicion = new int[5];
        for (int i = 0; i < orden.length; i++) {
            posicion[orden[i]] = i;
        }
        verificar(orden.length == 5 && posicion[0] < posicion[1] && posicion[1] < posicion[3] && posicion[2] < posicion[3],
                "Kahn da un orden topológico válido");
        verificar(g.buscarCiclo().length == 0, "la DFS no encuentra ciclos en un grafo acíclico");
        verificar(g.alcanzables(0, false).length == 3 && g.alcanzables(3, true).length == 3, "BFS hacia adelante y hacia atrás");
        verificar(g.contarComponentesBFS() == 2, "dos componentes sin dirección");
        g.agregarArista(3, 0);
        int[] ciclo = g.buscarCiclo();
        boolean cicloValido = ciclo.length >= 3;
        for (int i = 0; i < ciclo.length && cicloValido; i++) {
            int u = ciclo[i];
            int v = ciclo[(i + 1) % ciclo.length];
            boolean hayArista = false;
            for (int j = 0; j < g.gradoSalida(u); j++) {
                hayArista |= g.sucesor(u, j) == v;
            }
            cicloValido = hayArista;
        }
        verificar(g.ordenTopologico() == null && cicloValido, "con 3 -> 0 Kahn falla y la DFS devuelve un ciclo real");
    }

    private void conjuntos() {
        ConjuntosDisjuntos c = new ConjuntosDisjuntos(6);
        verificar(c.cantidadConjuntos() == 6, "empiezan 6 conjuntos de un elemento");
        c.unir(0, 1);
        c.unir(2, 3);
        c.unir(1, 3);
        verificar(c.conectados(0, 2) && !c.conectados(0, 4) && c.tamanoDe(3) == 4, "une y consulta conjuntos");
        verificar(!c.unir(0, 3) && c.cantidadConjuntos() == 3, "unir dos del mismo conjunto no cambia nada");
        GeneradorAleatorio azar = new GeneradorAleatorio(21);
        int n = 3000;
        GrafoDirigido g = new GrafoDirigido(n);
        ConjuntosDisjuntos d = new ConjuntosDisjuntos(n);
        for (int i = 0; i < 2500; i++) {
            int a = azar.entero(n);
            int b = azar.entero(n);
            g.agregarArista(a, b);
            d.unir(a, b);
        }
        verificar(d.cantidadConjuntos() == g.contarComponentesBFS(), "da las mismas componentes que una BFS (" + d.cantidadConjuntos() + ")");
    }

    private void registroHash() {
        CargadorPlan.Resultado carga = cargar("datos/plan_2A74.txt");
        if (carga == null) {
            return;
        }
        RegistroAsignaturas r = carga.registro();
        verificar(r.tablaPorCodigo().tamano() == r.cantidad() + r.cantidadAlias(), "la tabla hash guarda asignaturas y códigos de optativas");
        verificar(r.buscar(2016699).nombre().equals("Estructuras de datos") && r.buscar(1234567) == null, "busca por código en la tabla hash");
        ListaEnlazada<Asignatura> enOrden = r.asignaturasPorCodigo();
        boolean ordenadas = enOrden.tamano() == r.cantidad();
        long anterior = Long.MIN_VALUE;
        for (ListaEnlazada.Nodo<Asignatura> nodo = enOrden.primero(); nodo != null && ordenadas; nodo = nodo.siguiente()) {
            ordenadas = nodo.dato().id() > anterior;
            anterior = nodo.dato().id();
        }
        verificar(ordenadas, "el AVL lista las 49 asignaturas ordenadas por código");
    }

    private void planificadorMonticulo() {
        CargadorPlan.Resultado carga = cargar("datos/plan_2A74.txt");
        if (carga == null) {
            return;
        }
        RegistroAsignaturas r = carga.registro();
        Analisis a = Analisis.ejecutar(r, carga.k());
        int[] altura = a.altura();
        Plan conMonticulo = Planificador.planificar(r, carga.k(), new DisponiblesMonticulo(altura));
        Plan conAvl = Planificador.planificar(r, carga.k(), new DisponiblesAVL(altura));
        boolean iguales = conMonticulo.cantidadSemestres() == conAvl.cantidadSemestres();
        for (int i = 0; i < r.cantidad() && iguales; i++) {
            iguales = conMonticulo.semestreDe(i) == conAvl.semestreDe(i);
        }
        verificar(iguales, "el montículo arma el mismo plan que el AVL de la entrega 2");
        verificar("Montículo".equals(a.plan().estructura()), "el planificador usa el montículo por defecto");
        GeneradorPlanes.PlanCrudo crudo = GeneradorPlanes.generar(3000, 4, 3, 50, 77);
        RegistroAsignaturas aleatorio = GeneradorPlanes.registrar(crudo);
        int[] h = CalculadoraAlturas.calcular(aleatorio, ValidadorCiclos.validar(aleatorio).ordenTopologico());
        Plan p1 = Planificador.planificar(aleatorio, 4, new DisponiblesMonticulo(h));
        verificarPlan(aleatorio, p1, "plan aleatorio de 3000 con montículo");
    }

    private void grafoMalla() {
        CargadorPlan.Resultado carga = cargar("datos/plan_2A74.txt");
        if (carga != null) {
            RegistroAsignaturas r = carga.registro();
            GrafoMalla grafo = GrafoMalla.construir(r);
            verificar(grafo.grafo().cantidadVertices() == 49 && grafo.grafo().cantidadAristas() == r.cantidadPrerrequisitos(),
                    "el grafo tiene un vértice por asignatura y una arista por prerrequisito");
            ListaEnlazada<Asignatura> antesDeEstructuras = grafo.prerrequisitosTotales(r.buscar(2016699));
            verificar(antesDeEstructuras.contiene(r.buscar(2016375)) && antesDeEstructuras.contiene(r.buscar(2015734)),
                    "antes de Estructuras de datos van POO y Programación de computadores");
            verificar(grafo.desbloqueaTotales(r.buscar(1000004)).contiene(r.buscar(2025963)),
                    "Cálculo diferencial desbloquea Discretas I (a través de Álgebra lineal)");
            int[] altura = Analisis.ejecutar(r, carga.k()).altura();
            verificar(grafo.cadenaMasLarga(r.buscar(1000004), altura).tamano() == 7, "la cadena más larga desde Cálculo diferencial tiene 7");
            verificar(grafo.cicloDFS().estaVacia(), "la DFS no encuentra ciclos en la malla");
        }
        CargadorPlan.Resultado ciclo = cargar("datos/ciclo.txt");
        if (ciclo != null) {
            ListaEnlazada<Asignatura> porDfs = GrafoMalla.construir(ciclo.registro()).cicloDFS();
            verificar(porDfs.tamano() == ValidadorCiclos.validar(ciclo.registro()).ciclo().tamano(),
                    "Kahn y la DFS encuentran un ciclo del mismo largo en ciclo.txt");
        }
    }

    private void bloquesMalla() {
        CargadorPlan.Resultado carga = cargar("datos/plan_2A74.txt");
        if (carga == null) {
            return;
        }
        Analisis a = Analisis.ejecutar(carga.registro(), carga.k());
        ComponentesMalla bloques = a.componentes();
        verificar(bloques.cantidad() == a.grafo().grafo().contarComponentesBFS(), "conjuntos disjuntos y BFS dan los mismos bloques");
        verificar(bloques.cantidad() == 11 && bloques.tamanoBloque(1) == 39 && bloques.sueltas() == 10,
                "la malla tiene 11 bloques: uno de 39 asignaturas y 10 sueltas");
        RegistroAsignaturas r = carga.registro();
        verificar(bloques.bloqueDe(r.buscar(2016699).indice()) == 1 && bloques.tamanoBloque(bloques.bloqueDe(r.buscar(9000001).indice())) == 1,
                "Estructuras de datos está en el bloque principal y Libre elección 1 está suelta");
    }

    // ------------------------------------------------------------------ utilidades

    private void grupo(String nombre, Runnable prueba) {
        out.println();
        out.println(nombre);
        try {
            prueba.run();
        } catch (RuntimeException e) {
            fallidas++;
            out.println("  FALLA  excepción inesperada: " + e);
        }
    }

    private void verificar(boolean condicion, String descripcion) {
        if (condicion) {
            aprobadas++;
            out.println("  ok     " + descripcion);
        } else {
            fallidas++;
            out.println("  FALLA  " + descripcion);
        }
    }

    private void verificarPlan(RegistroAsignaturas registro, Plan plan, String nombre) {
        String error = VerificadorPlan.verificar(registro, plan);
        verificar(error == null, nombre + ": el plan cumple k, prerrequisitos y créditos" + (error == null ? "" : " (" + error + ")"));
    }

    private CargadorPlan.Resultado cargar(String ruta) {
        if (!new File(ruta).isFile()) {
            fallidas++;
            out.println("  FALLA  no se encontró " + ruta + " (corra las pruebas desde la raíz del repositorio)");
            return null;
        }
        try {
            return CargadorPlan.cargarArchivo(ruta);
        } catch (IOException e) {
            fallidas++;
            out.println("  FALLA  no se pudo leer " + ruta + ": " + e.getMessage());
            return null;
        }
    }

    private static long creditosAntes(Plan plan, int semestre, char componente) {
        long creditos = 0;
        for (ListaEnlazada.Nodo<Semestre> nodo = plan.semestres().primero(); nodo != null; nodo = nodo.siguiente()) {
            if (nodo.dato().numero() >= semestre) {
                continue;
            }
            for (ListaEnlazada.Nodo<Asignatura> a = nodo.dato().asignaturas().primero(); a != null; a = a.siguiente()) {
                if (a.dato().componente() == componente) {
                    creditos += a.dato().creditos();
                }
            }
        }
        return creditos;
    }

    /** @return los IDs de los prerrequisitos registrados de una asignatura, separados por coma */
    private static String prerrequisitosDe(RegistroAsignaturas registro, long id) {
        StringBuilder texto = new StringBuilder();
        for (ListaEnlazada.Nodo<Asignatura> nodo = registro.buscar(id).prerrequisitos().primero(); nodo != null; nodo = nodo.siguiente()) {
            if (texto.length() > 0) {
                texto.append(',');
            }
            texto.append(nodo.dato().id());
        }
        return texto.toString();
    }

    private static boolean contiene(ListaEnlazada<String> mensajes, String fragmento) {
        for (ListaEnlazada.Nodo<String> nodo = mensajes.primero(); nodo != null; nodo = nodo.siguiente()) {
            if (nodo.dato().contains(fragmento)) {
                return true;
            }
        }
        return false;
    }

    private static boolean lanza(Runnable accion) {
        try {
            accion.run();
            return false;
        } catch (IllegalStateException e) {
            return true;
        }
    }
}
