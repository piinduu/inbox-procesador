package clasificador.salida;

import clasificador.dominio.Documento;
import clasificador.dominio.Expediente;
import clasificador.proceso.Clasificacion;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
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
        Path origen = inbox.toAbsolutePath().normalize();
        Path destino = salida.toAbsolutePath().normalize();
        Path temporal = destino.resolveSibling(destino.getFileName() + ".tmp");
        if (solapan(origen, destino) || solapan(origen, temporal)) {
            throw new SalidaNoValidaException(
                    "la salida y el inbox no pueden coincidir ni estar uno dentro del otro: " + destino);
        }
        comprobarQueEsDelClasificador(destino);
        comprobarQueEsDelClasificador(temporal);

        borrar(temporal);
        Files.createDirectories(temporal);
        Files.createFile(temporal.resolve(MARCADOR));
        for (Expediente expediente : clasificacion.expedientes()) {
            archivar(expediente, inbox, temporal.resolve("archivo"));
        }
        Files.writeString(temporal.resolve("informe.md"), Informe.generar(clasificacion), StandardCharsets.UTF_8);

        borrar(destino);
        Files.move(temporal, destino);
    }

    private static boolean solapan(Path una, Path otra) {
        return una.startsWith(otra) || otra.startsWith(una);
    }

    private static void comprobarQueEsDelClasificador(Path directorio) throws IOException {
        if (Files.exists(directorio) && !Files.exists(directorio.resolve(MARCADOR)) && !estaVacio(directorio)) {
            throw new SalidaNoValidaException(
                    "el directorio no está vacío y no lo ha generado el clasificador: " + directorio);
        }
    }

    private static boolean estaVacio(Path directorio) throws IOException {
        try (Stream<Path> contenido = Files.list(directorio)) {
            return contenido.findAny().isEmpty();
        }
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
