import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class LectorNIOHeap {

    static final String ARCHIVO     = "archivo_datos.bin";
    static final int    BUFFER      = 64 * 1024;  // 64 KB
    static final int    ITERACIONES = 5;

    public static void main(String[] args) throws IOException {

        System.out.println("=== MÉTODO B: NIO Channel con Heap Buffer ===");
        System.out.println("Archivo : " + ARCHIVO);
        System.out.println("Buffer  : " + BUFFER + " bytes (en JVM Heap)\n");

        // ── Warm-up ───────────────────────────────────────────────────
        System.out.println("Calentando JIT (warm-up)...");
        for (int i = 0; i < 2; i++) {
            leerArchivo();
        }

        // ── Medición oficial ──────────────────────────────────────────
        System.out.println("Midiendo (" + ITERACIONES + " iteraciones)...\n");
        long[] tiempos = new long[ITERACIONES];

        for (int i = 0; i < ITERACIONES; i++) {
            long inicio = System.nanoTime();
            long bytes  = leerArchivo();
            long fin    = System.nanoTime();

            tiempos[i] = fin - inicio;
            double segundos   = tiempos[i] / 1_000_000_000.0;
            double throughput = (bytes / 1_048_576.0) / segundos;

            System.out.printf("  Iter %d: %.3f s — %.1f MB/s — %,d bytes leídos%n",
                    i + 1, segundos, throughput, bytes);
        }

        imprimirEstadisticas(tiempos);
    }

    /**
     * Lee el archivo con FileChannel hacia un ByteBuffer en Heap.
     *
     * flip()  → cambia el buffer de modo escritura a modo lectura
     * clear() → reinicia el buffer para la siguiente lectura
     */
    public static long leerArchivo() throws IOException {
        long totalBytes = 0;

        // allocate() crea el buffer DENTRO del JVM Heap
        ByteBuffer buffer = ByteBuffer.allocate(BUFFER);

        try (FileChannel canal = FileChannel.open(
                Path.of(ARCHIVO), StandardOpenOption.READ)) {

            while (canal.read(buffer) != -1) {
                buffer.flip();              // prepara buffer para leer
                totalBytes += buffer.limit();
                // Aquí se procesarían los registros:
                // Ej: long id = buffer.getLong();
                //     long ts = buffer.getLong();
                buffer.clear();            // limpia para siguiente bloque
            }
        }
        return totalBytes;
    }

    static void imprimirEstadisticas(long[] tiempos) {
        double suma = 0;
        for (long t : tiempos) suma += t;
        double media = suma / tiempos.length;

        double varianza = 0;
        for (long t : tiempos) varianza += Math.pow(t - media, 2);
        double desviacion = Math.sqrt(varianza / tiempos.length);

        System.out.println("\n─── Resumen Método B ───────────────────────");
        System.out.printf("  Media    : %.3f s%n", media / 1e9);
        System.out.printf("  Desv.Std : ±%.0f ms%n", desviacion / 1e6);
        System.out.printf("  Throughput aprox: %.1f MB/s%n",
                (1024.0) / (media / 1e9));
    }
}
