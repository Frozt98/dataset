import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Random;


public class GeneradorDataset {
    static final int  BYTES_CONTENIDO = 1000;          // payload por registro
    static final long TOTAL_REGISTROS = 1_023_622L;    // ≈ 1 GB
    static final int  BUFFER_STREAM   = 64 * 1024;     // 64 KB buffer de escritura
    static final String NOMBRE_ARCHIVO = "archivo_datos.bin";

    public static void main(String[] args) {

        System.out.println("=== Generador de Dataset - Habla Lojano ===");
        System.out.printf("Registros a generar : %,d%n", TOTAL_REGISTROS);
        System.out.printf("Tamaño por registro  : %d bytes%n",
                8 + 8 + BYTES_CONTENIDO);
        System.out.printf("Tamaño esperado      : %.2f GB%n",
                (TOTAL_REGISTROS * (8.0 + 8 + BYTES_CONTENIDO)) / 1_073_741_824);
        System.out.println("Generando archivo...");

        long tiempoInicio = System.currentTimeMillis();

        // Random con semilla fija para que el archivo sea reproducible
        // entre distintas ejecuciones (importante para comparar métodos)
        Random generador = new Random(42L);
        byte[] bufContenido = new byte[BYTES_CONTENIDO];

        try (DataOutputStream dos = new DataOutputStream(
                new BufferedOutputStream(
                        new FileOutputStream(NOMBRE_ARCHIVO),
                        BUFFER_STREAM))) {

            for (long i = 0; i < TOTAL_REGISTROS; i++) {

                // Campo 1: ID_Noticia — identificador secuencial único
                dos.writeLong(i);

                // Campo 2: Timestamp — momento de creación del registro
                dos.writeLong(System.nanoTime());

                // Campo 3: Contenido binario — simula payload multimedia
                generador.nextBytes(bufContenido);
                dos.write(bufContenido);

                // Mostrar progreso cada 100 000 registros
                if (i > 0 && i % 100_000 == 0) {
                    double porcentaje = (i * 100.0) / TOTAL_REGISTROS;
                    System.out.printf("  Progreso: %6.1f%%  (%,d registros)%n",
                            porcentaje, i);
                }
            }

        } catch (IOException e) {
            System.err.println("ERROR al escribir el archivo: " + e.getMessage());
            System.exit(1);
        }

        // ── Reporte final ──────────────────────────────────────────────────
        long tiempoFin = System.currentTimeMillis();
        long duracionMs = tiempoFin - tiempoInicio;
        File archivo = new File(NOMBRE_ARCHIVO);

        System.out.println("\n=== Archivo generado exitosamente ===");
        System.out.printf("Nombre     : %s%n", NOMBRE_ARCHIVO);
        System.out.printf("Tamaño     : %.3f GB (%,d bytes)%n",
                archivo.length() / 1_073_741_824.0, archivo.length());
        System.out.printf("Duración   : %.2f segundos%n", duracionMs / 1000.0);
        System.out.printf("Velocidad  : %.1f MB/s%n",
                (archivo.length() / 1_048_576.0) / (duracionMs / 1000.0));
    }
}
