package clasificador.salida;

import clasificador.dominio.Documento;
import clasificador.dominio.Expediente;
import clasificador.proceso.Clasificacion;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public final class EscritorSalida {

    private static final String MARCADOR = ".clasificador";

    private EscritorSalida() {
    }

    public static void escribir(Clasificacion clasificacion, Path inbox, Path salida) throws IOException {
        Path destino = salida.toAbsolutePath().normalize();
        Path temporal = destino.resolveSibling(destino.getFileName() + ".tmp");

        borrar(temporal);
        Files.createDirectories(temporal);
        Files.createFile(temporal.resolve(MARCADOR));
        for (Expediente expediente : clasificacion.expedientes()) {
            archivar(expediente, inbox, temporal.resolve("archivo"));
        }

        borrar(destino);
        Files.move(temporal, destino);
    }

    private static void archivar(Expediente expediente, Path inbox, Path archivo) throws IOException {
        Path carpeta = archivo.resolve(expediente.nif().valor()).resolve(expediente.mrn().valor());
        Files.createDirectories(carpeta);
        for (Documento documento : expediente.documentos()) {
            Files.copy(inbox.resolve(documento.fichero()), carpeta.resolve(documento.tipo().name() + ".txt"));
        }
    }

    private static void borrar(Path directorio) throws IOException {
        if (!Files.exists(directorio)) {
            return;
        }
        List<Path> rutas;
        try (Stream<Path> recorrido = Files.walk(directorio)) {
            rutas = recorrido.sorted(Comparator.reverseOrder()).toList();
        }
        for (Path ruta : rutas) {
            Files.delete(ruta);
        }
    }
}
