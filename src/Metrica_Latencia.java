import java.io.IOException;

public class Metrica_Latencia {
    // ── Configuración del protocolo ────────────────────────────────────────
    static final int    ITERACIONES_WARMUP   = 10;  // calentamiento JIT
    static final int    ITERACIONES_MEDICION = 30;  // mediciones oficiales
    static final double ARCHIVO_MB           = 1024.0; // tamaño en MB

    public static void main(String[] args) throws IOException {

        System.out.println("╔══════════════════════════════════════════════════╗");
        System.out.println("║   FASE 3 - Benchmark I/O - Habla Lojano          ║");
        System.out.println("╚══════════════════════════════════════════════════╝");
        System.out.println();
        System.out.printf("Warm-up    : %d iteraciones%n", ITERACIONES_WARMUP);
        System.out.printf("Medición   : %d iteraciones%n", ITERACIONES_MEDICION);
        System.out.println();

        // Guardar resultados de los 3 métodos
        ResultadoMetodo[] resultados = new ResultadoMetodo[3];

        // ══════════════════════════════════════════════════════════════
        // MÉTODO A — Stream-Based IO
        // ══════════════════════════════════════════════════════════════
        System.out.println("┌─────────────────────────────────────────────────┐");
        System.out.println("│  MÉTODO A: Stream-Based IO (FileInputStream)    │");
        System.out.println("└─────────────────────────────────────────────────┘");
        resultados[0] = ejecutarBenchmark("A - Stream IO", () -> {
            try { LectorStreamIO.leerArchivo(); }
            catch (IOException e) { throw new RuntimeException(e); }
        });

        System.out.println();

        // ══════════════════════════════════════════════════════════════
        // MÉTODO B — NIO Channel con Heap Buffer
        // ══════════════════════════════════════════════════════════════
        System.out.println("┌─────────────────────────────────────────────────┐");
        System.out.println("│  MÉTODO B: NIO Heap Buffer (FileChannel)        │");
        System.out.println("└─────────────────────────────────────────────────┘");
        resultados[1] = ejecutarBenchmark("B - NIO Heap", () -> {
            try { LectorNIOHeap.leerArchivo(); }
            catch (IOException e) { throw new RuntimeException(e); }
        });

        System.out.println();

        // ══════════════════════════════════════════════════════════════
        // MÉTODO C — Memory-Mapped IO
        // ══════════════════════════════════════════════════════════════
        System.out.println("┌─────────────────────────────────────────────────┐");
        System.out.println("│  MÉTODO C: Memory-Mapped IO (MappedByteBuffer)  │");
        System.out.println("└─────────────────────────────────────────────────┘");
        resultados[2] = ejecutarBenchmark("C - Memory-Mapped", () -> {
            try { LectorMemory.leerArchivo(); }
            catch (IOException e) { throw new RuntimeException(e); }
        });

        // ══════════════════════════════════════════════════════════════
        // TABLA COMPARATIVA FINAL
        // ══════════════════════════════════════════════════════════════
        imprimirTablaFinal(resultados);
    }

    /**
     * Ejecuta el protocolo completo de medición para un método.
     * 1. Warm-up para calentar el JIT
     * 2. 30 iteraciones de medición oficial
     * 3. Cálculo de estadísticas
     */
    static ResultadoMetodo ejecutarBenchmark(String nombre, Runnable tarea) {

        // ── PASO 1: Warm-up ──────────────────────────────────────────
        System.out.print("  Warm-up (" + ITERACIONES_WARMUP + " iter)... ");
        for (int i = 0; i < ITERACIONES_WARMUP; i++) {
            tarea.run();
        }
        System.out.println("listo");

        // ── PASO 2: Medición oficial ─────────────────────────────────
        System.out.println("  Midiendo " + ITERACIONES_MEDICION + " iteraciones:");

        long[]   tiemposNs = new long[ITERACIONES_MEDICION];
        double[] energiaJ  = new double[ITERACIONES_MEDICION];

        for (int i = 0; i < ITERACIONES_MEDICION; i++) {

            // Medir tiempo Y energía al mismo tiempo
            long inicio = System.nanoTime();

            // medirJoules() llama internamente a la tarea y mide energía
            energiaJ[i] = Metrica_Energia.medirJoules(tarea);

            long fin = System.nanoTime();
            tiemposNs[i] = fin - inicio;

            // Mostrar cada 10 iteraciones para no saturar la consola
            if ((i + 1) % 10 == 0) {
                double seg = tiemposNs[i] / 1e9;
                System.out.printf("    iter %2d: %.3f s | %.2f J | %.1f MB/s%n",
                        i + 1,
                        seg,
                        energiaJ[i],
                        ARCHIVO_MB / seg);
            }
        }

        // ── PASO 3: Calcular estadísticas ────────────────────────────
        return calcularEstadisticas(nombre, tiemposNs, energiaJ);
    }

    /**
     * Calcula media, desviación estándar, throughput y eficiencia energética.
     */
    static ResultadoMetodo calcularEstadisticas(
            String nombre, long[] tiempos, double[] energias) {

        // Media de tiempos
        double sumaT = 0;
        for (long t : tiempos) sumaT += t;
        double mediaT = sumaT / tiempos.length;

        // Desviación estándar de tiempos
        double varT = 0;
        for (long t : tiempos) varT += Math.pow(t - mediaT, 2);
        double desvT = Math.sqrt(varT / tiempos.length);

        // Media de energía
        double sumaE = 0;
        for (double e : energias) sumaE += e;
        double mediaE = sumaE / energias.length;

        // Throughput = MB leídos / segundos
        double segundos    = mediaT / 1e9;
        double throughput  = ARCHIVO_MB / segundos;

        // Eficiencia η = MB / Joules
        double eficiencia  = ARCHIVO_MB / mediaE;

        ResultadoMetodo r = new ResultadoMetodo();
        r.nombre      = nombre;
        r.mediaMs     = mediaT / 1e6;      // convertir a milisegundos
        r.desvMs      = desvT  / 1e6;
        r.throughput  = throughput;
        r.energiaJ    = mediaE;
        r.eficiencia  = eficiencia;

        System.out.printf("%n  ── Resultado %s ─────────────────%n", nombre);
        System.out.printf("  Media latencia : %.1f ms%n",    r.mediaMs);
        System.out.printf("  Desv. estándar : ±%.1f ms%n",  r.desvMs);
        System.out.printf("  Throughput     : %.1f MB/s%n",  r.throughput);
        System.out.printf("  Energía media  : %.2f J%n",     r.energiaJ);
        System.out.printf("  Eficiencia η   : %.2f MB/J%n",  r.eficiencia);

        return r;
    }

    /**
     * Imprime la tabla comparativa final con los 3 métodos.
     */
    static void imprimirTablaFinal(ResultadoMetodo[] r) {
        System.out.println();
        System.out.println("╔══════════════════════════════════════════════════════════════════╗");
        System.out.println("║              TABLA COMPARATIVA FINAL - FASE 3                   ║");
        System.out.println("╠══════════════╦══════════════╦══════════╦═══════════╦════════════╣");
        System.out.println("║ Método       ║ Latencia (ms)║ Desv(ms) ║Throughput ║ Efic.(MB/J)║");
        System.out.println("╠══════════════╬══════════════╬══════════╬═══════════╬════════════╣");

        for (ResultadoMetodo m : r) {
            System.out.printf("║ %-12s ║ %12.1f ║ %8.1f ║ %7.1f   ║ %10.2f ║%n",
                    m.nombre, m.mediaMs, m.desvMs, m.throughput, m.eficiencia);
        }

        System.out.println("╚══════════════╩══════════════╩══════════╩═══════════╩════════════╝");

        // Identificar el mejor método
        ResultadoMetodo mejor = r[0];
        for (ResultadoMetodo m : r) {
            if (m.throughput > mejor.throughput) mejor = m;
        }

        System.out.println();
        System.out.println("  MEJOR MÉTODO: " + mejor.nombre);
        System.out.printf ("  Throughput  : %.1f MB/s%n",  mejor.throughput);
        System.out.printf ("  Eficiencia  : %.2f MB/J%n",  mejor.eficiencia);
        System.out.printf ("  Mejora vs Stream IO: %.1fx más rápido%n",
                mejor.throughput / r[0].throughput);
    }

    // Clase auxiliar para guardar resultados de cada método
    static class ResultadoMetodo {
        String nombre;
        double mediaMs;
        double desvMs;
        double throughput;
        double energiaJ;
        double eficiencia;
    }
}
