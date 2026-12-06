package filosofos;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicReference;

public class VerificacionConcurrenciaTest {

    public static void main(String[] args) throws Exception {
        PrintStream stdoutOriginal = System.out;
        System.setOut(new PrintStream(new ByteArrayOutputStream()));

        try {
            pruebaExclusionMutuaYAltaContencion();
            pruebaNoInanicionConVelocidadesAsimetricas();
            pruebaLiberacionSinFugasTrasInterrupcion();
        } finally {
            System.setOut(stdoutOriginal);
        }

        System.out.println("TODAS LAS PRUEBAS DE CONCURRENCIA PASARON CORRECTAMENTE.");
    }

    private static void pruebaExclusionMutuaYAltaContencion() throws InterruptedException {
        final int numFilosofos = 5;
        final int comidasObjetivo = 500;
        Semaphore[] palillos = crearPalillosJustos(numFilosofos);

        AtomicIntegerArray palilloEnUso = new AtomicIntegerArray(numFilosofos);
        AtomicBoolean[] comiendo = new AtomicBoolean[numFilosofos];
        for (int i = 0; i < numFilosofos; i++) {
            comiendo[i] = new AtomicBoolean(false);
        }
        AtomicInteger comiendoActual = new AtomicInteger(0);
        AtomicInteger maximoSimultaneo = new AtomicInteger(0);
        AtomicReference<Throwable> errorConcurrencia = new AtomicReference<>();

        Filosofo.ObservadorComida observador = new Filosofo.ObservadorComida() {
            @Override
            public void alEmpezarAComer(int idFilosofo, int palilloIzq, int palilloDer) {
                try {
                    if (!palilloEnUso.compareAndSet(palilloIzq, 0, 1)) {
                        throw new AssertionError("Violacion de exclusion mutua en palillo izquierdo " + palilloIzq);
                    }
                    if (!palilloEnUso.compareAndSet(palilloDer, 0, 1)) {
                        throw new AssertionError("Violacion de exclusion mutua en palillo derecho " + palilloDer);
                    }
                    comiendo[idFilosofo].set(true);

                    int vecinoIzq = (idFilosofo + 1) % numFilosofos;
                    int vecinoDer = (idFilosofo - 1 + numFilosofos) % numFilosofos;
                    if (comiendo[vecinoIzq].get() || comiendo[vecinoDer].get()) {
                        throw new AssertionError("Dos filosofos adyacentes comiendo a la vez alrededor de " + idFilosofo);
                    }

                    int simultaneos = comiendoActual.incrementAndGet();
                    maximoSimultaneo.accumulateAndGet(simultaneos, Math::max);
                    if (simultaneos > 2) {
                        throw new AssertionError("Mas de 2 filosofos comiendo simultaneamente: " + simultaneos);
                    }
                } catch (Throwable t) {
                    errorConcurrencia.compareAndSet(null, t);
                }
            }

            @Override
            public void alTerminarDeComer(int idFilosofo, int palilloIzq, int palilloDer) {
                comiendoActual.decrementAndGet();
                comiendo[idFilosofo].set(false);
                palilloEnUso.set(palilloIzq, 0);
                palilloEnUso.set(palilloDer, 0);
            }
        };

        Filosofo[] filosofos = new Filosofo[numFilosofos];
        Thread[] hilos = new Thread[numFilosofos];
        for (int i = 0; i < numFilosofos; i++) {
            filosofos[i] = new Filosofo(i, palillos, comidasObjetivo, 0, 1, observador);
            hilos[i] = new Thread(filosofos[i], "Test-AltaContencion-" + i);
            hilos[i].start();
        }

        long limiteMs = 15_000;
        long inicio = System.currentTimeMillis();
        for (Thread hilo : hilos) {
            long restante = limiteMs - (System.currentTimeMillis() - inicio);
            if (restante <= 0) {
                restante = 1;
            }
            hilo.join(restante);
            if (hilo.isAlive()) {
                for (Thread h : hilos) {
                    h.interrupt();
                }
                throw new AssertionError("Posible interbloqueo o inanicion: hilo no termino a tiempo: " + hilo.getName());
            }
        }

        if (errorConcurrencia.get() != null) {
            throw new AssertionError("Error de concurrencia detectado", errorConcurrencia.get());
        }

        for (Filosofo f : filosofos) {
            if (f.getComidasRealizadas() != comidasObjetivo) {
                throw new AssertionError("Filosofo " + f.getNumero() + " comio "
                        + f.getComidasRealizadas() + " veces, esperado " + comidasObjetivo);
            }
        }

        verificarTodosLosPalillosLibres(palillos);
    }

    private static void pruebaNoInanicionConVelocidadesAsimetricas() throws InterruptedException {
        final int numFilosofos = 5;
        final int comidasObjetivo = 80;
        Semaphore[] palillos = crearPalillosJustos(numFilosofos);

        Filosofo[] filosofos = new Filosofo[numFilosofos];
        Thread[] hilos = new Thread[numFilosofos];
        for (int i = 0; i < numFilosofos; i++) {
            int tiempo = (i == 2) ? 5 : 0;
            filosofos[i] = new Filosofo(i, palillos, comidasObjetivo, tiempo, tiempo, null);
            hilos[i] = new Thread(filosofos[i], "Test-Asimetrico-" + i);
            hilos[i].start();
        }

        for (Thread hilo : hilos) {
            hilo.join(15_000);
            if (hilo.isAlive()) {
                for (Thread h : hilos) {
                    h.interrupt();
                }
                throw new AssertionError("Inanicion o bloqueo detectado en prueba asimetrica: " + hilo.getName());
            }
        }

        for (Filosofo f : filosofos) {
            if (f.getComidasRealizadas() != comidasObjetivo) {
                throw new AssertionError("Filosofo " + f.getNumero() + " no completo sus comidas: "
                        + f.getComidasRealizadas());
            }
        }

        verificarTodosLosPalillosLibres(palillos);
    }

    private static void pruebaLiberacionSinFugasTrasInterrupcion() throws InterruptedException {
        final int numFilosofos = 5;
        Semaphore[] palillos = crearPalillosJustos(numFilosofos);

        Filosofo[] filosofos = new Filosofo[numFilosofos];
        Thread[] hilos = new Thread[numFilosofos];
        for (int i = 0; i < numFilosofos; i++) {
            filosofos[i] = new Filosofo(i, palillos, 0, 5, 15, null);
            hilos[i] = new Thread(filosofos[i], "Test-Interrupcion-" + i);
            hilos[i].start();
        }

        Thread.sleep(400);
        for (Thread hilo : hilos) {
            hilo.interrupt();
        }
        for (Thread hilo : hilos) {
            hilo.join(5_000);
            if (hilo.isAlive()) {
                throw new AssertionError("El hilo no respondio a la interrupcion: " + hilo.getName());
            }
        }

        for (Filosofo f : filosofos) {
            if (f.getComidasRealizadas() == 0) {
                throw new AssertionError("Filosofo " + f.getNumero() + " no comio ni una vez antes de detenerse.");
            }
        }

        verificarTodosLosPalillosLibres(palillos);
    }

    private static Semaphore[] crearPalillosJustos(int n) {
        Semaphore[] palillos = new Semaphore[n];
        for (int i = 0; i < n; i++) {
            palillos[i] = new Semaphore(1, true);
        }
        return palillos;
    }

    private static void verificarTodosLosPalillosLibres(Semaphore[] palillos) {
        for (int i = 0; i < palillos.length; i++) {
            if (palillos[i].availablePermits() != 1) {
                throw new AssertionError("Fuga de permiso en palillo " + i
                        + ": permisos disponibles = " + palillos[i].availablePermits());
            }
        }
    }
}
