import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.FileInputStream;
import java.io.IOException;



public class LectorStreamIO {
    static final String ARCHIVO    = "archivo_datos.bin";
    static final int    BUFFER     = 64 * 1024;   // 64 KB de buffer
    static final int    ITERACIONES = 5;           // veces que se mide

    public static void main(String[] args) throws IOException {

        System.out.println("=== MÉTODO A: Stream-Based IO ===");
        System.out.println("Archivo : " + ARCHIVO);
        System.out.println("Buffer  : " + BUFFER + " bytes\n");

        // ── Warm-up: 2 lecturas de calentamiento (el JIT se optimiza) ──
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

        // ── Estadísticas finales ──────────────────────────────────────
        imprimirEstadisticas(tiempos);
    }

    /**
     * Lee el archivo completo usando FileInputStream + DataInputStream.
     * Retorna el total de bytes leídos.
     */
    public static long leerArchivo() throws IOException {
        long totalBytes = 0;
        byte[] buffer = new byte[BUFFER];

        try (DataInputStream dis = new DataInputStream(
                new BufferedInputStream(
                        new FileInputStream(ARCHIVO), BUFFER))) {

            int leido;
            // Lee en bloques hasta que no haya más datos
            while ((leido = dis.read(buffer)) != -1) {
                totalBytes += leido;
                // Aquí iría el procesamiento real del registro
                // Por ejemplo: parsear ID y Timestamp de los primeros 16 bytes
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

        System.out.println("\n─── Resumen Método A ───────────────────────");
        System.out.printf("  Media    : %.3f s%n", media / 1e9);
        System.out.printf("  Desv.Std : ±%.0f ms%n", desviacion / 1e6);
        System.out.printf("  Throughput aprox: %.1f MB/s%n",
                (1024.0) / (media / 1e9));
    }
}
