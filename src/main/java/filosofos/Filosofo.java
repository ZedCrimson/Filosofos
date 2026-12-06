package filosofos;

import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

public class Filosofo implements Runnable {

    private final int id;
    private final int numero;
    private final Semaphore[] palillos;
    private final int palilloIzquierdo;
    private final int palilloDerecho;
    private final int maxComidas;
    private final int minTiempoMs;
    private final int maxTiempoMs;
    private final AtomicInteger comidasRealizadas = new AtomicInteger(0);
    private final ObservadorComida observador;

    public interface ObservadorComida {
        void alEmpezarAComer(int idFilosofo, int palilloIzq, int palilloDer);
        void alTerminarDeComer(int idFilosofo, int palilloIzq, int palilloDer);
    }

    public Filosofo(int id, Semaphore[] palillos) {
        this(id, palillos, 0, 300, 900, null);
    }

    public Filosofo(int id, Semaphore[] palillos, int maxComidas) {
        this(id, palillos, maxComidas, 300, 900, null);
    }

    public Filosofo(int id,
                    Semaphore[] palillos,
                    int maxComidas,
                    int minTiempoMs,
                    int maxTiempoMs,
                    ObservadorComida observador) {
        if (palillos == null || palillos.length < 2) {
            throw new IllegalArgumentException("Se necesitan al menos 2 palillos.");
        }
        if (id < 0 || id >= palillos.length) {
            throw new IllegalArgumentException("ID de filósofo fuera de rango: " + id);
        }
        this.id = id;
        this.numero = id + 1;
        this.palillos = palillos;
        this.palilloIzquierdo = id;
        this.palilloDerecho = (id - 1 + palillos.length) % palillos.length;
        this.maxComidas = maxComidas;
        this.minTiempoMs = Math.max(0, minTiempoMs);
        this.maxTiempoMs = Math.max(this.minTiempoMs, maxTiempoMs);
        this.observador = observador;
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()
                    && (maxComidas <= 0 || comidasRealizadas.get() < maxComidas)) {
                pensar();
                intentarComer();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void pensar() throws InterruptedException {
        System.out.println("Filosofo " + numero + " esta pensando");
        esperarTiempoAleatorio();
    }

    private void intentarComer() throws InterruptedException {
        System.out.println("Filosofo " + numero + " esta hambriento (intentando comer)");

        int primerPalillo = Math.min(palilloIzquierdo, palilloDerecho);
        int segundoPalillo = Math.max(palilloIzquierdo, palilloDerecho);

        palillos[primerPalillo].acquire();
        try {
            palillos[segundoPalillo].acquire();
            try {
                comer();
            } finally {
                palillos[segundoPalillo].release();
            }
        } finally {
            palillos[primerPalillo].release();
        }

        System.out.println("Filosofo " + numero
                + " ha terminado de comer, palillos libres: "
                + (palilloIzquierdo + 1) + ", " + (palilloDerecho + 1));
    }

    private void comer() throws InterruptedException {
        if (observador != null) {
            observador.alEmpezarAComer(id, palilloIzquierdo, palilloDerecho);
        }
        try {
            System.out.println("Filosofo " + numero + " esta comiendo");
            comidasRealizadas.incrementAndGet();
            esperarTiempoAleatorio();
        } finally {
            if (observador != null) {
                observador.alTerminarDeComer(id, palilloIzquierdo, palilloDerecho);
            }
        }
    }

    private void esperarTiempoAleatorio() throws InterruptedException {
        if (maxTiempoMs == 0) {
            return;
        }
        int duracion = (minTiempoMs == maxTiempoMs)
                ? minTiempoMs
                : ThreadLocalRandom.current().nextInt(minTiempoMs, maxTiempoMs + 1);
        if (duracion > 0) {
            Thread.sleep(duracion);
        }
    }

    public int getId() {
        return id;
    }

    public int getNumero() {
        return numero;
    }

    public int getPalilloIzquierdo() {
        return palilloIzquierdo;
    }

    public int getPalilloDerecho() {
        return palilloDerecho;
    }

    public int getComidasRealizadas() {
        return comidasRealizadas.get();
    }
}
