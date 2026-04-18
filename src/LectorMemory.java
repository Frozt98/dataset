import java.io.IOException;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;



public class LectorMemory {
    static final String ARCHIVO     = "archivo_datos.bin";
    static final long   CHUNK_SIZE  = 512L * 1024 * 1024; // 512 MB por chunk
    static final int    ITERACIONES = 5;

    public static void main(String[] args) throws IOException {

        System.out.println("=== MÉTODO C: Memory-Mapped IO (Zero-Copy) ===");
        System.out.println("Archivo    : " + ARCHIVO);
        System.out.printf ("Chunk size : %.0f MB%n", CHUNK_SIZE / 1_048_576.0);
        System.out.println();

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
     * Lee el archivo mapeando secciones a memoria virtual (sin copias).
     * FileChannel.map(READ_ONLY, offset, tamaño) le pide al SO que
     * mapee esa sección del archivo al espacio de memoria del proceso.
     * load() sugiere al SO que precargue las páginas en RAM física.
     */
    public static long leerArchivo() throws IOException {
        long totalBytes = 0;

        try (FileChannel canal = FileChannel.open(
                Path.of(ARCHIVO), StandardOpenOption.READ)) {

            long tamanoArchivo = canal.size();
            long offset        = 0;

            // Procesar en chunks porque MappedByteBuffer max = ~2 GB
            while (offset < tamanoArchivo) {

                // Tamaño del chunk actual (el último puede ser menor)
                long tamanoChunk = Math.min(CHUNK_SIZE, tamanoArchivo - offset);

                // Aquí ocurre el Zero-Copy: el SO mapea las páginas
                MappedByteBuffer mbb = canal.map(
                        FileChannel.MapMode.READ_ONLY,
                        offset,
                        tamanoChunk);

                // load() pre-carga las páginas en RAM (opcional pero mejora latencia)
                mbb.load();

                // En un caso real se recorrería el buffer así:
                // while (mbb.hasRemaining()) {
                //     long id = mbb.getLong();
                //     long ts = mbb.getLong();
                //     mbb.position(mbb.position() + 1000); // saltar contenido
                // }

                totalBytes += tamanoChunk;
                offset     += tamanoChunk;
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

        System.out.println("\n─── Resumen Método C ───────────────────────");
        System.out.printf("  Media    : %.3f s%n", media / 1e9);
        System.out.printf("  Desv.Std : ±%.0f ms%n", desviacion / 1e6);
        System.out.printf("  Throughput aprox: %.1f MB/s%n",
                (1024.0) / (media / 1e9));
    }
}
