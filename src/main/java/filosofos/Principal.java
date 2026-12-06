package filosofos;

import java.util.concurrent.Semaphore;

public class Principal {

    public static final int NUM_FILOSOFOS = 5;
    public static final int COMIDAS_POR_DEFECTO = 5;

    public static void main(String[] args) {
        int maxComidas = interpretarArgumento(args);

        Semaphore[] palillos = new Semaphore[NUM_FILOSOFOS];
        for (int i = 0; i < NUM_FILOSOFOS; i++) {
            palillos[i] = new Semaphore(1, true);
        }

        Filosofo[] filosofos = new Filosofo[NUM_FILOSOFOS];
        Thread[] hilos = new Thread[NUM_FILOSOFOS];

        System.out.println("=== INICIO DE LA CENA DE LOS FILOSOFOS ===");
        if (maxComidas > 0) {
            System.out.println("Modo demostracion: " + maxComidas + " comidas por filosofo.\n");
        } else {
            System.out.println("Modo continuo: pulse Ctrl+C para finalizar.\n");
        }

        for (int i = 0; i < NUM_FILOSOFOS; i++) {
            filosofos[i] = new Filosofo(i, palillos, maxComidas);
            hilos[i] = new Thread(filosofos[i], "Filosofo-" + (i + 1));
        }

        if (maxComidas <= 0) {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                for (Thread hilo : hilos) {
                    hilo.interrupt();
                }
                imprimirResumen(filosofos);
            }, "Shutdown-Cena"));
        }

        for (Thread hilo : hilos) {
            hilo.start();
        }

        for (Thread hilo : hilos) {
            try {
                hilo.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("El hilo principal fue interrumpido mientras esperaba.");
                for (Thread h : hilos) {
                    h.interrupt();
                }
                break;
            }
        }

        if (maxComidas > 0) {
            imprimirResumen(filosofos);
        }
    }

    private static int interpretarArgumento(String[] args) {
        if (args == null || args.length == 0) {
            return COMIDAS_POR_DEFECTO;
        }
        String arg = args[0].trim();
        if ("--continuo".equalsIgnoreCase(arg)) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(arg));
        } catch (NumberFormatException e) {
            System.err.println("Argumento no reconocido '" + arg + "'. Usando "
                    + COMIDAS_POR_DEFECTO + " comidas por defecto.");
            return COMIDAS_POR_DEFECTO;
        }
    }

    private static void imprimirResumen(Filosofo[] filosofos) {
        System.out.println("\n=== RESUMEN FINAL DE LA CENA ===");
        for (Filosofo f : filosofos) {
            System.out.println("Filosofo " + f.getNumero()
                    + " ha comido " + f.getComidasRealizadas() + " veces.");
        }
        System.out.println("=== TODOS LOS FILOSOFOS FINALIZARON SIN INTERBLOQUEO NI INANICION ===");
    }
}
