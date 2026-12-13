#  Graduación UNAL

> Planificador del **mínimo número de semestres** para terminar un plan de estudios, respetando prerrequisitos y el límite de asignaturas por semestre.

**Curso:** Estructuras de Datos (2016699), Universidad Nacional de Colombia
**Profesor:** David Alberto Herrera Álvarez
**Estado:** Entrega final: prototipo con interfaz gráfica, tabla hash, montículo, grafo, conjuntos disjuntos y árboles AVL/BST

---

## Descripción del problema

En la Universidad Nacional, los programas de pregrado están formados por múltiples asignaturas. Algunas tienen **prerrequisitos**: deben cursarse y aprobarse antes de poder tomar otras. Además, para no sobrecargarse, cada estudiante tiene un **límite máximo de asignaturas por semestre**.

Esto obliga a planificar con cuidado el orden en que se toman los cursos. Un mal orden puede retrasar la graduación uno o varios semestres, por ejemplo si se dejan para después las asignaturas que abren las cadenas de prerrequisitos más largas.

## Objetivo

Diseñar un sistema que determine el **número mínimo de semestres** necesarios para terminar el plan de estudios, cumpliendo:

-  todas las asignaturas obligatorias,
-  las restricciones de prerrequisitos entre asignaturas,
-  el límite máximo de asignaturas por semestre (`k`).

El sistema debe:

- registrar asignaturas con **ID numérico** y **lista de prerrequisitos**,
- acceder a cualquier asignatura por su ID,
- calcular el número mínimo de semestres,
- mostrar qué asignaturas se deben cursar en cada semestre.

## Integrantes

| Nombre | Correo |
| --- | --- |
| Raúl Santiago Bermúdez Camacho | rbermudezc@unal.edu.co |
| Daniel Felipe Rodríguez Rodríguez | danirodriguezrod@unal.edu.co |
| Valeria Aranda Pacheco | Varanda@unal.edu.co |
| José Santiago Quintero Ovalle | jquinteroov@unal.edu.co |
| Brallan Esteban Ardila Osorio | bardilao@unal.edu.co |
| Daniel Felipe Velandia Peña | dvelandiape@unal.edu.co |

## Lenguaje y herramientas

| Herramienta | Uso |
| --- | --- |
| **Java 17+** | Lenguaje de implementación, sin dependencias externas |
| **Swing** (incluido en el JDK) | Interfaz gráfica: una ventana con pestañas |
| **Git + GitHub** | Control de versiones y trabajo en equipo |
| **Visual Studio Code** | Editor; las tareas de `.vscode/` compilan, prueban y abren la interfaz |
| **HTML, CSS y JavaScript** | Solo en la vista del plan que se puede exportar desde la interfaz o con `--html` |

Todas las estructuras de datos están implementadas **desde cero** en `src/unal/graduacion/estructuras/`. El código no importa nada de `java.util` (ni `ArrayList`, `HashMap`, `PriorityQueue` ni `Scanner`): usa `java.io` y `java.nio` para los archivos y `javax.swing` y `java.awt` para la ventana. Las pruebas tampoco usan JUnit, así que el proyecto se clona, se compila y se ejecuta solo con el JDK.

## Solución

El plan de estudios se modela como un **grafo dirigido**: cada asignatura es un nodo y cada prerrequisito es una arista `A → B` ("A debe aprobarse antes que B"). Un plan válido no puede tener ciclos; si los tiene, es imposible de terminar y el sistema lo reporta.

Por ejemplo, un fragmento de la malla 2A74:

```text
Cálculo Diferencial ──► Cálculo Integral ──► Cálculo en Varias Variables
    │                                    └──► Probabilidad y Estadística ──────────┐
    └──► Álgebra Lineal ──► Matemáticas Discretas I ──► Matemáticas Discretas II ──┤
Programación de Computadores ──► POO ──► Estructuras de Datos ─────────────────────┴──► Algoritmos
```

**Flujo:**

1. **Leer** el archivo del plan. La primera línea útil es `k`.
2. **Registrar** cada asignatura en una **tabla hash por código**, con su lista de prerrequisitos. La carga hace dos pasadas para que una asignatura pueda citar a otra que aparece más abajo, y rechaza IDs repetidos y prerrequisitos inexistentes.
3. **Validar** que no haya ciclos con el algoritmo de **Kahn** (cola). Si hay uno, lo muestra junto con las asignaturas bloqueadas; una **DFS** sobre el **grafo** lo confirma por un camino independiente.
4. **Calcular la altura** de cada asignatura: cuántas asignaturas tiene la cadena más larga que abre. Se recorre el orden topológico al revés con una **pila**.
5. **Armar los semestres** (algoritmo de Hu): en cada semestre se sacan del **montículo de máximos** las `k` asignaturas disponibles de mayor altura. Las que quedan habilitadas entran para el semestre siguiente, así un prerrequisito nunca comparte semestre con su dependiente. Las que exigen créditos aprobados esperan hasta cumplirlos.
6. **Certificar** el resultado con una **cota inferior**, un número de semestres por debajo del cual ningún plan puede terminar. Si el plan obtenido la alcanza, es **óptimo garantizado**.
   - Cota simple: `max(⌈n/k⌉, cadena más larga)`.
   - Cota reforzada: el máximo, sobre cada altura `h`, de `h − 1 + ⌈N(h)/k⌉`, con `N(h)` el número de asignaturas de altura `≥ h`. Nunca es menor que la simple.
7. **Analizar la malla** para la interfaz: con una **BFS** sobre el grafo, todo lo que hay que aprobar antes de una asignatura y todo lo que desbloquea; con **conjuntos disjuntos**, los bloques de asignaturas conectadas por prerrequisitos (las que quedan sueltas pueden ir en cualquier semestre).

Cuando `k` puede tomar cualquier valor, el problema es NP-difícil (Ullman, 1975): no se conoce un algoritmo exacto y eficiente para todos los planes. Solo los hay en casos particulares, como `k = 2` (Coffman y Graham, 1972); para un `k` fijo mayor o igual a 3, su complejidad sigue siendo un problema abierto. Por eso el sistema combina una heurística rápida con un certificado: el algoritmo de Hu es óptimo cuando cada asignatura es prerrequisito de a lo sumo otra, y la cota inferior dice cuándo el resultado es óptimo en los demás casos. En la malla real lo certifica para todos los valores de `k` probados, de 2 a 10.

## Estructuras de datos

| Estructura | Clase | Uso en el sistema | Costo |
| --- | --- | --- | --- |
| Tabla hash (encadenamiento) | `TablaHash<Long, Asignatura>` | Registro y búsqueda por código (RF1, RF2), incluidos los códigos de las optativas | O(1) esperado |
| Montículo binario de máximos | `MonticuloMaximos`, `DisponiblesMonticulo` | Asignaturas disponibles en el algoritmo de Hu; cada semestre se extraen las `k` de mayor altura | O(log n) |
| Grafo dirigido (listas de adyacencia) | `GrafoDirigido`, `GrafoMalla` | Malla explícita: Kahn, ciclo con DFS, prerrequisitos totales y desbloqueos con BFS | O(n + e) |
| Conjuntos disjuntos (unión por rango + compresión) | `ConjuntosDisjuntos`, `ComponentesMalla` | Bloques de asignaturas conectadas por prerrequisitos | O(α(n)) por operación |
| Árbol AVL | `ArbolAVL` | Lista de asignaturas ordenada por código en la interfaz; versión anterior del registro y de las disponibles, para comparar | O(log n) |
| Arreglo | `RegistroAsignaturas` y algoritmos | Asignatura por índice interno; grado, altura y semestre de cada una | O(1) |
| Lista enlazada | `ListaEnlazada` | Prerrequisitos y dependientes de cada asignatura; asignaturas de cada semestre | O(1) al agregar |
| Cola circular | `Cola` | Kahn: orden topológico y detección de ciclos | O(1) amortizado |
| Pila | `Pila` | Orden topológico al revés para calcular las alturas | O(1) |

Para el análisis comparativo quedan las alternativas que el sistema ya no usa: el AVL por código (frente a la tabla hash), el AVL de prioridad `DisponiblesAVL` (frente al montículo), la BFS para los bloques (frente a los conjuntos disjuntos), el `ArbolBST`, que con IDs ordenados degenera en una lista (altura `n`), y `DisponiblesLista`, una lista sin orden en la que sacar la mejor asignatura cuesta O(n).

Costo total: O(n + e) esperado para registrar, validar y calcular alturas, y O(n log n + e) para planificar, con `n` asignaturas y `e` prerrequisitos.

## Requisitos funcionales

| ID | Requisito | Dónde |
| --- | --- | --- |
| RF1 | Registrar asignaturas con ID, nombre y prerrequisitos; rechazar IDs duplicados y prerrequisitos inexistentes | `CargadorPlan`, `RegistroAsignaturas`; botones *Malla 2A74*, *Abrir plan…* y *Plan aleatorio…* |
| RF2 | Acceder a cualquier asignatura por su ID | `RegistroAsignaturas.buscar` (tabla hash); pestaña *Asignaturas* |
| RF3 | Detectar ciclos de prerrequisitos y reportar las asignaturas afectadas | `ValidadorCiclos` (Kahn) y `GrafoMalla.cicloDFS`; pestaña *Grafo de la malla* |
| RF4 | Calcular el número de semestres sin superar `k` y con cada prerrequisito en un semestre anterior | `Planificador` con `DisponiblesMonticulo`, `VerificadorPlan` |
| RF5 | Mostrar las asignaturas de cada semestre | pestaña *Plan por semestres*; `ImpresorPlan`, `ExportadorHTML` |
| RF6 | Informar la cota inferior y si el plan es óptimo garantizado | `CotaInferior`; tarjetas de la pestaña *Plan por semestres* |
| RF7 | Medir tiempos de ejecución con planes de tamaño creciente y exportarlos a CSV | pestaña *Rendimiento*, `ComparacionEstructuras`, `Medidor` |

## Formato de entrada y salida

**Entrada:** archivo de texto UTF-8. Las líneas vacías y las que empiezan por `#` se ignoran. La primera línea útil es `k` y luego va una asignatura por línea:

```text
id;nombre;prerrequisitos;créditos;componente;optativas
```

Solo `id` y `nombre` son obligatorios, así que el formato corto de la Entrega 1 sigue funcionando. Por ejemplo, algunas asignaturas de la malla 2A74 en formato corto:

```text
# Primera línea: k = máximo de asignaturas por semestre
6
# id;nombre;prerrequisitos separados por coma
1000004;Cálculo diferencial;
2015734;Programación de computadores;
1000005;Cálculo integral;1000004
1000003;Álgebra lineal;1000004
2016375;Programación orientada a objetos;2015734
2025963;Matemáticas discretas I;1000003
2016699;Estructuras de datos;2016375
```

Los campos opcionales sirven para la malla real (`datos/plan_2A74.txt`):

| Campo | Contenido | Ejemplo |
| --- | --- | --- |
| prerrequisitos | Códigos separados por coma. Admite un requisito de créditos: `cr>=N` (N créditos aprobados) o `crC>=N` (N créditos del componente C) | `2015702,crC>=40` |
| créditos | Entero no negativo | `3` |
| componente | `B` fundamentación, `C` disciplinar, `L` libre elección, `P` nivelación | `C` |
| optativas | `código nombre (créditos)`, separadas por `\|`; su código también encuentra la casilla | `2016377 Cálculo diferencial en una variable (4 cr)` |

**Salida** de `java -cp out unal.graduacion.Main datos/plan_2A74.txt` (primeros 3 de 9 semestres):

```text
Plan: datos/plan_2A74.txt
49 asignaturas · 51 prerrequisitos · 165 créditos · k = 6

Semestres necesarios: 9
Cota inferior:        9   (por cantidad 49/6 -> 9, por cadena 7)
Resultado:            óptimo garantizado; ningún plan termina en menos de 9 semestres.

h = altura: cuántas asignaturas tiene la cadena más larga que abre.  * = crítica: si se atrasa, se atrasa la graduación.

Semestre 1 · 6 asignaturas · 18 créditos · acumulados 18
    4 cr  h7  [1000004] Cálculo diferencial
    3 cr  h6  [2015734] Programación de computadores
    3 cr  h6  [2025975] Introducción a la ingeniería de sistemas y computación
    3 cr  h4  [2016703] Pensamiento sistémico
    2 cr  h1  [1000089] Cátedra nacional de inducción y preparación para la vida universitaria
    3 cr  h1  [9000001] Libre elección 1

Semestre 2 · 6 asignaturas · 22 créditos · acumulados 40
    4 cr  h6  [1000003] Álgebra lineal
    4 cr  h5  [1000005] Cálculo integral
    4 cr  h5  [1000019] Fundamentos de mecánica
    3 cr  h5  [2016375] Programación orientada a objetos
    3 cr  h5  [2016698] Elementos de computadores
    4 cr  h1  [9000002] Libre elección 2

Semestre 3 · 6 asignaturas · 21 créditos · acumulados 61
    4 cr  h5  [2025963] Matemáticas discretas I
    4 cr  h4  [1000006] Cálculo en varias variables
    3 cr  h4  [1000013] Probabilidad y estadística fundamental
    4 cr  h4  [1000017] Fundamentos de electricidad y magnetismo
    3 cr  h4  [2015703] Ingeniería económica
    3 cr  h4  [2016353] Bases de datos
...
```

## Instalación

**Requisitos:** [JDK 17 o superior](https://adoptium.net/) y [Git](https://git-scm.com/). No hay más dependencias.

```bash
# 1. Clonar el repositorio
git clone https://github.com/Danieelggs/Proyecto_ED.git
cd Proyecto_ED

# 2. Verificar la versión de Java (17 o superior)
java -version

# 3. Compilar
# Linux / macOS
javac -encoding UTF-8 -d out $(find src -name "*.java")

# Windows (PowerShell)
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
```

`-encoding UTF-8` es necesario en Windows con JDK 17: sin esa opción, las tildes del código fuente se leen mal.

## Uso

Los comandos se ejecutan desde la raíz del repositorio, porque los planes de `datos/` se buscan con rutas relativas.

```bash
java -cp out unal.graduacion.Main
```

Abre la **interfaz gráfica** con la malla 2A74 cargada. Arriba están los botones para cargar la malla, abrir otro plan o generar uno aleatorio, el valor de `k` y *Calcular*. Las pestañas son:

| Pestaña | Qué muestra | Estructuras |
| --- | --- | --- |
| Asignaturas | Todas las asignaturas ordenadas por código, el buscador por código y la ficha de cada una: semestre, altura, si es crítica, prerrequisitos directos y totales, lo que desbloquea, su cadena más larga y su bloque | tabla hash, AVL, grafo (BFS), conjuntos disjuntos |
| Plan por semestres | Cuántos semestres hacen falta, la cota inferior, si el plan es óptimo garantizado y una columna por semestre | montículo, cota inferior |
| Grafo de la malla | La malla como grafo, coloreada por bloques; al pasar el mouse resalta lo que hay que aprobar antes (naranja) y lo que desbloquea (verde). Con un plan imposible, muestra el ciclo en rojo | grafo, conjuntos disjuntos |
| Rendimiento | Mide hash frente a AVL, montículo frente a AVL y conjuntos disjuntos frente a BFS, de 10³ a 10⁶ asignaturas, con tabla y gráficas log-log | todas |

El menú de consola de la entrega 2 sigue disponible con `--consola`. Desde la línea de comandos:

| Comando | Qué hace |
| --- | --- |
| `java -cp out unal.graduacion.Main --interfaz datos/ciclo.txt` | Abre la interfaz con otro plan |
| `java -cp out unal.graduacion.Main --consola` | Menú de consola |
| `java -cp out unal.graduacion.Main datos/plan_2A74.txt` | Plan de la malla real con el `k` del archivo (6), en la consola |
| `java -cp out unal.graduacion.Main datos/plan_2A74.txt 5` | La misma malla con `k = 5` |
| `java -cp out unal.graduacion.Main datos/plan_2A74.txt --id 2016699` | Ficha de una asignatura; también acepta el código de una optativa |
| `java -cp out unal.graduacion.Main datos/plan_2A74.txt --html resultados/plan.html` | Además guarda una vista del plan para abrir en el navegador |
| `java -cp out unal.graduacion.Main datos/ciclo.txt` | Plan imposible: muestra el ciclo y las asignaturas bloqueadas |
| `java -cp out unal.graduacion.Main datos/errores.txt` | Muestra las validaciones de la carga |
| `java -cp out unal.graduacion.Main --pruebas` | 120 verificaciones funcionales con respuesta conocida |
| `java -cp out unal.graduacion.Main --comparar` | Estructuras de la entrega final frente a sus alternativas, de 10³ a 10⁶, en `resultados/comparacion_final.csv` |
| `java -cp out unal.graduacion.Main --medir` | Tiempos de 10⁴ a 10⁶ asignaturas en `resultados/tiempos.csv`; tarda unos minutos |
| `java -cp out unal.graduacion.Main --medir --rapido` | Versión corta, hasta 5·10⁴ asignaturas |
| `java -cp out unal.graduacion.Main --calidad` | Con qué frecuencia la cota certifica el óptimo, en `resultados/calidad.csv` |
| `java -cp out unal.graduacion.Main --generar 100000 5 datos/aleatorio_100000.txt 2026` | Plan aleatorio reproducible: la misma semilla da el mismo plan |
| `java -cp out unal.graduacion.Main --ayuda` | Todas las opciones |

### Desde Visual Studio Code

Abra la carpeta del repositorio en VS Code (si pregunta, confíe en los autores para que se puedan ejecutar las tareas) y use **Terminal > Ejecutar tarea**:

| Tarea | Qué hace |
| --- | --- |
| Graduación UNAL: compilar | Compila todo en `out/` |
| Graduación UNAL: pruebas | Compila y corre las 120 verificaciones |
| Graduación UNAL: interfaz | Compila y abre la ventana |
| Graduación UNAL: menú de consola | Compila y abre el menú en la terminal |
| Graduación UNAL: mediciones para el reporte | Compila, corre las pruebas, las mediciones y la calidad de la cota, guarda los datos del equipo y deja todo en `resultados/para_el_reporte.zip` |

En Windows las tareas usan `herramientas/mediciones_reporte.ps1`, que busca solo un JDK 17 o superior (también el que trae NetBeans). En Linux y macOS, la de mediciones usa `herramientas/mediciones_reporte.sh`.

## Resultados con la malla 2A74

Plan 2A74 de Ingeniería de Sistemas y Computación, según el Acuerdo 11 de 2023 de la Facultad de Ingeniería: 49 asignaturas, 51 prerrequisitos y 165 créditos.

| k | Semestres | Cota inferior | Resultado |
| --- | --- | --- | --- |
| 4 | 13 | 13 | óptimo garantizado |
| 5 | 10 | 10 | óptimo garantizado |
| **6** (el del archivo) | **9** | **9** | **óptimo garantizado** |
| 7 | 7 | 7 | óptimo garantizado |

La malla sugiere 10 semestres; con `k = 6` el plan termina en 9. Con nivelación (`datos/plan_2A74_nivelacion.txt`, 55 asignaturas) y `k = 6` son 10 semestres, también óptimo garantizado. El enunciado limita el número de asignaturas por semestre, no los créditos: en el plan de 9 semestres, el octavo suma 26 créditos.

## Mediciones

### Estructuras de la entrega final frente a sus alternativas

`--comparar` (y la pestaña *Rendimiento*) genera planes aleatorios con hasta 3 prerrequisitos por asignatura, hace una corrida de calentamiento y toma la mediana de 5 repeticiones. Resultado en el computador de pruebas (Intel Xeon 2,1 GHz, 2 núcleos, Linux, OpenJDK 21), en milisegundos:

| n | Buscar n códigos: hash | AVL | Planificar: montículo | AVL de prioridad | Bloques: conjuntos disjuntos | BFS |
| --- | --- | --- | --- | --- | --- | --- |
| 10³ | 0,015 | 0,085 | 0,284 | 0,256 | 0,098 | 0,052 |
| 10⁴ | 0,174 | 1,352 | 3,433 | 3,501 | 0,765 | 0,525 |
| 10⁵ | 1,464 | 26,553 | 55,017 | 75,107 | 12,275 | 4,837 |
| 10⁶ | 35,388 | 568,166 | 671,679 | 1044,593 | 150,487 | 49,932 |

- **Tabla hash:** con un millón de códigos busca 16 veces más rápido que el AVL. Su cadena más larga tiene 5 entradas, mientras el AVL tiene altura 24, y cada nivel es un acceso a memoria.
- **Montículo:** mismo O(log n) que el AVL, pero es un solo arreglo, sin nodos ni rotaciones: con un millón de asignaturas planifica 1,6 veces más rápido. Los dos arman exactamente el mismo plan.
- **Conjuntos disjuntos:** para una malla fija, la BFS es unas 3 veces más rápida, porque recorre cada arista una vez sin buscar raíces. La ventaja de los conjuntos disjuntos es que responden "¿están en el mismo bloque?" en O(α(n)) y absorben un prerrequisito nuevo sin recorrer otra vez el grafo.

### Etapas del proceso (entrega 2)

`--medir` genera planes aleatorios de 10⁴ a 10⁶ asignaturas, con hasta 3 prerrequisitos cada una y una semilla fija, y mide con `System.nanoTime`:

- cada etapa del proceso: registro en la tabla hash, Kahn con la cola, alturas con la pila, planificación con el montículo, cota inferior y proceso total;
- las operaciones de cada estructura: insertar y buscar en el AVL y en la tabla hash, agregar a la lista, encolar y desencolar, apilar y desapilar; la planificación con el AVL de prioridad y los bloques con conjuntos disjuntos y con BFS;
- dos comparaciones: planificar con una lista sin orden frente al AVL, e insertar IDs ordenados en un BST frente al AVL. Las dos alternativas son O(n²), así que se miden solo hasta n = 20.000.

Antes de medir hace 3 corridas de calentamiento de la JVM que no se registran. Cada medición se repite 5 veces y la consola muestra la mediana, ns/n y ns/(n·log₂ n). El CSV guarda una fila por repetición con las columnas `experimento, estructura, n, e, k, repeticion, tiempo_ns, tiempo_ms, semestres, cota_inferior, optimo_garantizado, altura_arbol`. Junto a él queda `tiempos_resumen.csv`, con la mediana de cada experimento por tamaño. Los archivos `tiempos*.csv` y `cuadraticas*.csv` de `resultados/` son los de la entrega 2, medidos en el portátil de un integrante.

Para que la comparación con las alternativas O(n²) tenga más puntos, se corre aparte con tamaños pequeños:

```bash
java -cp out unal.graduacion.Main --medir --tamanos 1000,2000,5000,10000,20000 --csv resultados/cuadraticas.csv
```

`--calidad` cuenta en cuántos planes aleatorios cada cota certifica el óptimo: dos familias (planes generales y planes en forma de árbol), n de 20 a 200, k de 2 a 6 y 300 planes por caso.

## Estructura del proyecto

```text
Proyecto_ED/
├── README.md
├── .vscode/                       # tareas de VS Code (compilar, pruebas, interfaz, consola, mediciones)
├── datos/
│   ├── plan_2A74.txt              # malla real de Ingeniería de Sistemas y Computación, k = 6
│   ├── plan_2A74_nivelacion.txt   # la misma malla con las 6 asignaturas de nivelación
│   ├── plan_ejemplo.txt           # plan pequeño inventado que usan las pruebas
│   ├── ciclo.txt                  # plan imposible: detección de ciclos (RF3)
│   ├── cota_reforzada.txt         # caso en que la cota reforzada supera a la simple
│   └── errores.txt                # errores a propósito: validaciones de la carga (RF1)
├── herramientas/                  # scripts que buscan el JDK, compilan y miden (Windows y Linux/macOS)
├── reporte/                       # reporte técnico de la entrega 2 en LaTeX
├── resultados/                    # CSV de las mediciones
└── src/unal/graduacion/
    ├── Main.java                  # abre la interfaz; modos de línea de comandos
    ├── MenuConsola.java           # menú de consola
    ├── interfaz/                  # ventana Swing: VentanaPrincipal y una clase por pestaña
    ├── estructuras/               # implementaciones propias, sin java.util
    │   ├── TablaHash.java         # encadenamiento separado, crece con factor de carga 0,75
    │   ├── MonticuloMaximos.java  # montículo binario sobre un arreglo
    │   ├── GrafoDirigido.java     # listas de adyacencia; Kahn, DFS y BFS
    │   ├── ConjuntosDisjuntos.java # unión por rango y compresión de caminos
    │   ├── ArbolAVL.java
    │   ├── ArbolBST.java          # solo para comparar con el AVL
    │   ├── ListaEnlazada.java
    │   ├── Cola.java              # arreglo circular que crece al llenarse
    │   └── Pila.java
    ├── modelo/                    # Asignatura, RegistroAsignaturas
    ├── io/                        # CargadorPlan, ImpresorPlan, ExportadorHTML
    ├── planificador/              # ValidadorCiclos, CalculadoraAlturas, Planificador, DisponiblesMonticulo,
    │                              # GrafoMalla, ComponentesMalla, CotaInferior, VerificadorPlan...
    ├── medicion/                  # GeneradorPlanes, ComparacionEstructuras, Medidor, ExperimentoCalidad
    └── pruebas/                   # PruebasFuncionales
```

## Decisiones de diseño

El enunciado deja a criterio del equipo el formato de entrada y la representación de los datos. Estas son las decisiones tomadas:

- **Cada línea es una casilla de la malla.** Las asignaturas obligatorias son las 49 casillas del plan 2A74. Las optativas son alternativas que cumplen una casilla, y buscar su código devuelve esa casilla.
- **Formato extendido y compatible.** Créditos, componente y optativas son opcionales, así que un archivo con el formato de la Entrega 1 se lee igual.
- **Requisitos de créditos.** El Acuerdo 11 de 2023 exige 40 créditos del componente disciplinar y Gerencia y gestión de proyectos para el Taller de proyectos interdisciplinarios, y 60 créditos disciplinares para el Trabajo de grado. Se escriben `crC>=40` y `crC>=60`, y el planificador hace esperar a esas asignaturas hasta que se cumplan.
- **Heurística con certificado.** Como no se conoce un algoritmo exacto y eficiente para cualquier `k`, el sistema garantiza el óptimo cuando el plan alcanza la cota inferior y lo informa en cada resultado.
- **Interfaz en Swing.** El enunciado final no acepta soluciones solo de consola. Swing viene con el JDK, así que la ventana no agrega dependencias y abre igual en Windows, Linux y macOS. Las tablas y gráficas se dibujan con modelos propios sobre arreglos, sin colecciones de `java.util`.
- **Cada estructura nueva reemplaza a otra y se compara con ella.** La tabla hash reemplaza al AVL por código, el montículo al AVL de prioridad, y los conjuntos disjuntos se comparan con una BFS. Las anteriores se conservan para medir la diferencia.
- **Pruebas sin JUnit.** La Entrega 1 preveía JUnit. Se cambió por pruebas propias para que el proyecto compile y corra solo con el JDK, como se hace en el video al clonar y ejecutar.

## Convenciones de trabajo

- **Ramas:** `main` estable; cada integrante trabaja en una rama `feature/<tema>` y une sus cambios con *pull request*.
- **Commits:** mensajes descriptivos en español y en imperativo, un avance concreto por commit. Ejemplo: `Agrega rotaciones al árbol AVL`.
- **Antes de cada commit:** compilar y correr `java -cp out unal.graduacion.Main --pruebas`; deben salir 0 fallidas.
- **Código:** nombres en español, comentarios Javadoc con la complejidad de cada operación.

## Sobre el historial de commits

Para varios integrantes, esta entrega fue la primera vez que usaron GitHub. Por eso cada uno subió su parte desde la página de GitHub, directamente a `main` y sin ramas, y algunos archivos quedaron al principio en carpetas equivocadas y se corrigieron con commits posteriores. Esas correcciones no cambian el código: la versión final de `main` compila y pasa todas las verificaciones.