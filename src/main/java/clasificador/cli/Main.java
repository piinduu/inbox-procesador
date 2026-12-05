package clasificador.cli;

import clasificador.lectura.LectorInbox;
import clasificador.proceso.Clasificacion;
import clasificador.proceso.ProcesadorExpedientes;
import clasificador.salida.EscritorSalida;
import clasificador.salida.SalidaNoValidaException;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public final class Main {

    private static final String USO = "uso: java -jar target/clasificador.jar [--inbox <dir>] [--salida <dir>]";

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(ejecutar(args, System.out, System.err));
    }

    static int ejecutar(String[] args, PrintStream out, PrintStream err) {
        Path inbox = Path.of("inbox");
        Path salida = Path.of("salida");
        for (int i = 0; i < args.length; i += 2) {
            String opcion = args[i];
            if (!opcion.equals("--inbox") && !opcion.equals("--salida")) {
                return errorDeUso(err, "opción desconocida: " + opcion);
            }
            if (i + 1 == args.length) {
                return errorDeUso(err, "falta el valor de " + opcion);
            }
            Path valor;
            try {
                valor = Path.of(args[i + 1]);
            } catch (InvalidPathException e) {
                return errorDeUso(err, "ruta no válida en " + opcion + ": " + args[i + 1]);
            }
            if (opcion.equals("--inbox")) {
                inbox = valor;
            } else {
                salida = valor;
            }
        }
        if (!Files.isDirectory(inbox)) {
            err.println("el inbox no existe o no es un directorio: " + inbox);
            return 1;
        }
        try {
            Clasificacion clasificacion = ProcesadorExpedientes.procesar(LectorInbox.leer(inbox));
            EscritorSalida.escribir(clasificacion, inbox, salida);
            out.println("informe generado en " + salida.resolve("informe.md")
                    + " (expedientes: " + clasificacion.expedientes().size()
                    + ", incidencias: " + clasificacion.incidencias().size() + ")");
            return 0;
        } catch (SalidaNoValidaException e) {
            err.println(e.getMessage());
            return 1;
        } catch (IOException e) {
            err.println("error de E/S: " + e);
            return 2;
        } catch (UncheckedIOException e) {
            err.println("error de E/S: " + e.getCause());
            return 2;
        }
    }

    private static int errorDeUso(PrintStream err, String mensaje) {
        err.println(mensaje);
        err.println(USO);
        return 1;
    }
}
