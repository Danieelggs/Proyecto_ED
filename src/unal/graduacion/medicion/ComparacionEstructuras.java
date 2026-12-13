package unal.graduacion.medicion;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import unal.graduacion.estructuras.ArbolAVL;
import unal.graduacion.estructuras.GrafoDirigido;
import unal.graduacion.estructuras.TablaHash;
import unal.graduacion.modelo.RegistroAsignaturas;
import unal.graduacion.planificador.CalculadoraAlturas;
import unal.graduacion.planificador.ComponentesMalla;
import unal.graduacion.planificador.DisponiblesAVL;
import unal.graduacion.planificador.DisponiblesMonticulo;
import unal.graduacion.planificador.GrafoMalla;
import unal.graduacion.planificador.Plan;
import unal.graduacion.planificador.Planificador;
import unal.graduacion.planificador.ValidadorCiclos;

/**
 * Compara cada estructura de la entrega final con la alternativa que reemplaza,
 * sobre planes aleatorios de n asignaturas:
 * <ul>
 *   <li><b>buscar n códigos</b>: tabla hash frente a AVL;</li>
 *   <li><b>planificar</b> (algoritmo de Hu): montículo de máximos frente a AVL de prioridad;</li>
 *   <li><b>agrupar los bloques de la malla</b>: conjuntos disjuntos frente a BFS sobre el grafo.</li>
 * </ul>
 * <p>Usa {@code System.nanoTime()}, una corrida de calentamiento que no se
 * registra y la mediana de varias repeticiones. La usa la pestaña de
 * rendimiento de la interfaz y la opción {@code --comparar}.</p>
 */
public final class ComparacionEstructuras {

    /** Medianas de un tamaño, en milisegundos. */
    public static final class Resultado {
        /** Número de asignaturas. */
        public int n;
        /** Prerrequisitos del plan generado (primera repetición). */
        public int aristas;
        /** Buscar n códigos en la tabla hash. */
        public double buscarHash;
        /** Buscar n códigos en el AVL. */
        public double buscarAvl;
        /** Planificar con el montículo. */
        public double planMonticulo;
        /** Planificar con el AVL de prioridad. */
        public double planAvl;
        /** Bloques con conjuntos disjuntos. */
        public double bloquesConjuntos;
        /** Bloques con BFS. */
        public double bloquesBfs;
        /** Altura del AVL de códigos. */
        public int alturaAvl;
        /** Cadena más larga de la tabla hash. */
        public int cadenaHash;
        /** Semestres del plan (los dos planificadores dan el mismo). */
        public int semestres;
    }

    private static final Object MARCA = new Object();
    private static long sumidero;
    private static boolean caliente;

    private ComparacionEstructuras() {
    }

    /**
     * Mide un tamaño. La primera llamada hace antes una corrida de calentamiento con n = 10.000.
     *
     * @param n            número de asignaturas
     * @param repeticiones repeticiones (se toma la mediana)
     * @param k            máximo de asignaturas por semestre
     * @param semilla      semilla base; la repetición r usa semilla + r
     * @return medianas en milisegundos
     */
    public static Resultado medir(int n, int repeticiones, int k, long semilla) {
        if (!caliente) {
            caliente = true;
            for (int i = 0; i < 2; i++) {
                medirUnaVez(10_000, k, semilla + 1000 + i);
            }
        }
        double[][] tiempos = new double[6][repeticiones];
        Resultado res = null;
        for (int r = 0; r < repeticiones; r++) {
            double[] t = new double[6];
            Resultado una = medirUnaVez(n, k, semilla + r, t);
            if (res == null) {
                res = una;
            }
            for (int i = 0; i < 6; i++) {
                tiempos[i][r] = t[i];
            }
        }
        res.buscarHash = mediana(tiempos[0]);
        res.buscarAvl = mediana(tiempos[1]);
        res.planMonticulo = mediana(tiempos[2]);
        res.planAvl = mediana(tiempos[3]);
        res.bloquesConjuntos = mediana(tiempos[4]);
        res.bloquesBfs = mediana(tiempos[5]);
        return res;
    }

    private static Resultado medirUnaVez(int n, int k, long semilla) {
        return medirUnaVez(n, k, semilla, new double[6]);
    }

    private static Resultado medirUnaVez(int n, int k, long semilla, double[] t) {
        GeneradorPlanes.PlanCrudo crudo = GeneradorPlanes.generar(n, k, 3, 100, semilla);
        RegistroAsignaturas registro = GeneradorPlanes.registrar(crudo);
        int[] altura = CalculadoraAlturas.calcular(registro, ValidadorCiclos.validar(registro).ordenTopologico());
        long[] ids = crudo.ids();
        Resultado res = new Resultado();
        res.n = n;
        res.aristas = crudo.aristas();

        TablaHash<Long, Object> tabla = new TablaHash<>();
        ArbolAVL<Long, Object> avl = new ArbolAVL<>();
        for (long id : ids) {
            tabla.insertar(id, MARCA);
            avl.insertar(id, MARCA);
        }
        Long[] claves = new Long[ids.length];
        for (int i = 0; i < ids.length; i++) {
            claves[i] = ids[i];
        }
        int encontrados = 0;
        long a = System.nanoTime();
        for (Long clave : claves) {
            if (tabla.buscar(clave) != null) {
                encontrados++;
            }
        }
        long b = System.nanoTime();
        for (Long clave : claves) {
            if (avl.buscar(clave) != null) {
                encontrados++;
            }
        }
        long c = System.nanoTime();
        t[0] = (b - a) / 1e6;
        t[1] = (c - b) / 1e6;
        res.alturaAvl = avl.altura();
        res.cadenaHash = tabla.cadenaMasLarga();
        sumidero += encontrados;

        a = System.nanoTime();
        Plan conMonticulo = Planificador.planificar(registro, k, new DisponiblesMonticulo(altura));
        b = System.nanoTime();
        Plan conAvl = Planificador.planificar(registro, k, new DisponiblesAVL(altura));
        c = System.nanoTime();
        if (conMonticulo.cantidadSemestres() != conAvl.cantidadSemestres()) {
            throw new IllegalStateException("El montículo y el AVL dieron planes distintos con n = " + n);
        }
        t[2] = (b - a) / 1e6;
        t[3] = (c - b) / 1e6;
        res.semestres = conMonticulo.cantidadSemestres();

        GrafoDirigido grafo = GrafoMalla.construir(registro).grafo();
        a = System.nanoTime();
        int conConjuntos = ComponentesMalla.calcular(registro).cantidad();
        b = System.nanoTime();
        int conBfs = grafo.contarComponentesBFS();
        c = System.nanoTime();
        if (conConjuntos != conBfs) {
            throw new IllegalStateException("Conjuntos disjuntos y BFS dieron componentes distintas con n = " + n);
        }
        t[4] = (b - a) / 1e6;
        t[5] = (c - b) / 1e6;
        return res;
    }

    /** Mediana con ordenamiento por inserción propio. */
    private static double mediana(double[] valores) {
        double[] v = new double[valores.length];
        for (int i = 0; i < v.length; i++) {
            v[i] = valores[i];
        }
        for (int i = 1; i < v.length; i++) {
            double actual = v[i];
            int j = i - 1;
            while (j >= 0 && v[j] > actual) {
                v[j + 1] = v[j];
                j--;
            }
            v[j + 1] = actual;
        }
        int m = v.length;
        return m % 2 == 1 ? v[m / 2] : (v[m / 2 - 1] + v[m / 2]) / 2;
    }

    /**
     * Mide varios tamaños, imprime una tabla y escribe un CSV (opción {@code --comparar}).
     *
     * @param tamanos      tamaños
     * @param repeticiones repeticiones por tamaño
     * @param rutaCsv      archivo de salida
     * @param out          salida
     * @throws IOException si no se puede escribir el CSV
     */
    public static void ejecutar(int[] tamanos, int repeticiones, String rutaCsv, PrintStream out) throws IOException {
        out.println("Comparación de estructuras de la entrega final (" + repeticiones + " repeticiones, mediana en ms)");
        out.println(String.format("%9s %12s %12s %12s %12s %12s %12s", "n", "hash", "AVL", "montículo", "AVL prior.", "conjuntos", "BFS"));
        Resultado[] resultados = new Resultado[tamanos.length];
        for (int i = 0; i < tamanos.length; i++) {
            Resultado r = medir(tamanos[i], repeticiones, 5, 2026);
            resultados[i] = r;
            out.println(String.format("%9d %12.3f %12.3f %12.3f %12.3f %12.3f %12.3f", r.n, r.buscarHash, r.buscarAvl,
                    r.planMonticulo, r.planAvl, r.bloquesConjuntos, r.bloquesBfs));
        }
        File archivo = new File(rutaCsv);
        File carpeta = archivo.getAbsoluteFile().getParentFile();
        if (carpeta != null && !carpeta.exists() && !carpeta.mkdirs()) {
            throw new IOException("No se pudo crear la carpeta " + carpeta);
        }
        escribirCsv(resultados, archivo);
        out.println();
        out.println("Columnas: buscar n códigos (hash / AVL), planificar (montículo / AVL), bloques (conjuntos disjuntos / BFS).");
        out.println("Datos guardados en " + rutaCsv + ".");
        if (sumidero == 42) {
            out.println();
        }
    }

    /**
     * Escribe resultados en CSV con punto decimal.
     *
     * @param resultados filas
     * @param archivo    destino
     * @throws IOException si no se puede escribir
     */
    public static void escribirCsv(Resultado[] resultados, File archivo) throws IOException {
        try (BufferedWriter salida = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(archivo), StandardCharsets.UTF_8))) {
            salida.write("n,e,buscar_hash_ms,buscar_avl_ms,planificar_monticulo_ms,planificar_avl_ms,bloques_conjuntos_ms,bloques_bfs_ms,altura_avl,cadena_hash,semestres");
            salida.newLine();
            for (Resultado r : resultados) {
                if (r == null) {
                    continue;
                }
                salida.write(r.n + "," + r.aristas + "," + numero(r.buscarHash) + "," + numero(r.buscarAvl) + ","
                        + numero(r.planMonticulo) + "," + numero(r.planAvl) + "," + numero(r.bloquesConjuntos) + ","
                        + numero(r.bloquesBfs) + "," + r.alturaAvl + "," + r.cadenaHash + "," + r.semestres);
                salida.newLine();
            }
        }
    }

    /** Milisegundos con 3 decimales y punto decimal, sin depender de la configuración regional. */
    public static String numero(double ms) {
        long micros = Math.round(ms * 1000);
        String decimales = String.valueOf(micros % 1000);
        while (decimales.length() < 3) {
            decimales = "0" + decimales;
        }
        return (micros / 1000) + "." + decimales;
    }
}
