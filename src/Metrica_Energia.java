public class Metrica_Energia {
    // TDP estimado del CPU en Watts (ajusta según tu procesador)
    // Ejemplos: Intel Core i5 = 65W, i7 = 95W, servidor Xeon = 150W
    static final double TDP_WATTS = 65.0;

    // Indica si JRAPL está disponible en el sistema
    static boolean jraplDisponible = false;

    static {
        try {
            // Intenta cargar la clase de JRAPL
            Class.forName("jrapl.EnergyCheckUtils");
            jraplDisponible = true;
            System.out.println("[Energía] JRAPL detectado — midiendo Joules reales");
        } catch (ClassNotFoundException e) {
            System.out.println("[Energía] JRAPL no encontrado — usando estimación por TDP");
            System.out.printf ("[Energía] TDP configurado: %.0f W%n", TDP_WATTS);
        }
    }

    /**
     * Mide la energía consumida al ejecutar una tarea.
     *
     * @param tarea  el código a medir (pasado como lambda)
     * @return       energía consumida en Joules
     */
    public static double medirJoules(Runnable tarea) {

        if (jraplDisponible) {
            return medirConJRAPL(tarea);
        } else {
            return estimarConTiempo(tarea);
        }
    }

    /**
     * Medición real usando JRAPL (Intel RAPL).
     * Retorna el consumo del package completo del CPU en Joules.
     */
    private static double medirConJRAPL(Runnable tarea) {
        try {
            // Usamos reflexión para no requerir JRAPL en compilación
            Class<?> cls = Class.forName("jrapl.EnergyCheckUtils");
            var metodo   = cls.getMethod("EnergyStatCheck");

            double[] inicio = (double[]) metodo.invoke(null);
            tarea.run();
            double[] fin    = (double[]) metodo.invoke(null);

            // RAPL retorna [DRAM, GPU, Core, Package]
            // Usamos Package (índice 3) que incluye todo el chip
            return fin[3] - inicio[3];

        } catch (Exception e) {
            System.err.println("Error JRAPL: " + e.getMessage());
            return estimarConTiempo(tarea);
        }
    }

    /**
     * Estimación de energía cuando JRAPL no está disponible.
     * Fórmula: E = P × t  (Energía = Potencia × Tiempo)
     *
     * Es una aproximación — el valor real depende de la carga del CPU,
     * pero sirve para comparar los métodos entre sí.
     */
    private static double estimarConTiempo(Runnable tarea) {
        long inicio = System.nanoTime();
        tarea.run();
        long fin    = System.nanoTime();

        double segundos = (fin - inicio) / 1_000_000_000.0;

        // E = Potencia × Tiempo
        // Factor 0.6 = estimación de uso real del CPU durante I/O
        // (el CPU no trabaja al 100% mientras espera datos del disco)
        return TDP_WATTS * 0.6 * segundos;
    }

    /**
     * Lee energía disponible desde /sys/class/powercap (Linux).
     * Alternativa a JRAPL en sistemas Linux modernos sin librería externa.
     */
    public static double leerRAPLLinux() {
        try {
            // Ruta del registro RAPL en Linux
            String ruta = "/sys/class/powercap/intel-rapl/intel-rapl:0/energy_uj";
            String valor = new String(
                    java.nio.file.Files.readAllBytes(java.nio.file.Path.of(ruta))
            ).trim();
            // Convierte de microJoules a Joules
            return Long.parseLong(valor) / 1_000_000.0;
        } catch (Exception e) {
            return -1; // No disponible
        }
    }
}
