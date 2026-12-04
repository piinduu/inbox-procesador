package clasificador.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InboxRealTest {

    private static final Path INBOX = Path.of("inbox");
    private static final Path SALIDA_VERSIONADA = Path.of("salida");

    @TempDir
    Path salida;

    @Test
    void generaLaMismaSalidaQueLaVersionada() throws IOException {
        assertEquals(0, ejecutar());

        assertEquals(ficheros(SALIDA_VERSIONADA), ficheros(salida));
    }

    @Test
    void unaSegundaEjecucionDejaLaMismaSalida() throws IOException {
        assertEquals(0, ejecutar());
        assertEquals(0, ejecutar());

        assertEquals(ficheros(SALIDA_VERSIONADA), ficheros(salida));
    }

    private int ejecutar() {
        PrintStream descartada = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);
        return Main.ejecutar(new String[] {"--inbox", INBOX.toString(), "--salida", salida.toString()},
                descartada, descartada);
    }

    private static Map<String, String> ficheros(Path raiz) throws IOException {
        Map<String, String> ficheros = new TreeMap<>();
        try (Stream<Path> rutas = Files.walk(raiz)) {
            for (Path ruta : rutas.filter(Files::isRegularFile).toList()) {
                ficheros.put(raiz.relativize(ruta).toString().replace('\\', '/'),
                        HexFormat.of().formatHex(Files.readAllBytes(ruta)));
            }
        }
        return ficheros;
    }
}
