package clasificador.lectura;

import clasificador.dominio.Decision;
import clasificador.dominio.Incidencia;
import clasificador.dominio.Resultado;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public final class LectorInbox {

    private LectorInbox() {
    }

    public static List<Resultado> leer(Path inbox) throws IOException {
        List<Path> ficheros;
        try (Stream<Path> listado = Files.list(inbox)) {
            ficheros = listado.sorted(Comparator.comparing(fichero -> fichero.getFileName().toString())).toList();
        }

        List<Resultado> resultados = new ArrayList<>();
        for (Path fichero : ficheros) {
            resultados.add(leerFichero(fichero));
        }
        return resultados;
    }

    private static Resultado leerFichero(Path fichero) {
        String nombre = fichero.getFileName().toString();
        if (Files.isDirectory(fichero)) {
            return new Incidencia(nombre, Decision.DESCARTADO, "es un subdirectorio");
        }
        try {
            return ValidadorDocumento.validar(nombre, Files.readString(fichero, StandardCharsets.UTF_8));
        } catch (CharacterCodingException e) {
            return new Incidencia(nombre, Decision.DESCARTADO, "no se puede leer como texto UTF-8");
        } catch (IOException e) {
            return new Incidencia(nombre, Decision.REVISION_MANUAL, "no se puede abrir el fichero");
        }
    }
}
