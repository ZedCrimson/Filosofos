Problema de la Cena de los Filósofos

Práctica para la asignatura de Programación de Servicios y Procesos (PSP).

Este proyecto es una implementación en Java del clásico problema de concurrencia de Dijkstra. El objetivo es simular a 5 filósofos sentados en una mesa que solo piensan y comen, evitando que se queden bloqueados (deadlock) al intentar coger los palillos a la vez.

¿Cómo está organizado el proyecto?

El código está dividido de forma muy sencilla en las siguientes carpetas:

src/main/java/filosofos/: Aquí está el código principal del programa.

Principal.java: Es la clase con el método main. Crea los palillos, instancia a los filósofos y arranca los hilos.

Filosofo.java: Define el comportamiento de cada filósofo (extiende de Thread o implementa Runnable). Contiene la lógica para pensar, intentar coger los palillos de su izquierda y derecha, comer y soltarlos.

src/test/java/filosofos/:

VerificacionConcurrenciaTest.java: Un par de tests para comprobar que los hilos funcionan bien y que no se produce interbloqueo ni condiciones de carrera.

docs/:

Documentacion_Cena_Filosofos.html: Documentación adicional explicando un poco más a fondo cómo se ha resuelto el problema.

Requisitos y ejecución

El proyecto está hecho en Java (configurado con IntelliJ IDEA).

Para ejecutarlo:

Abre la carpeta del proyecto con IntelliJ IDEA (o tu IDE favorito).

Ve a src/main/java/filosofos/Principal.java.

Dale a Run (ejecutar) y verás por consola cómo van pensando y comiendo los filósofos sin bloquearse.

Para pasar los tests, simplemente ejecuta la clase VerificacionConcurrenciaTest.java desde el IDE.