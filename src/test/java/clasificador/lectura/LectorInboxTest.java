package clasificador.lectura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import clasificador.dominio.Decision;
import clasificador.dominio.Documento;
import clasificador.dominio.Incidencia;
import clasificador.dominio.Resultado;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LectorInboxTest {

    private static final String VALIDO = """
            TIPO: FACTURA
            MRN: 26ES13YWB77MXATXKP
            FECHA: 2026-06-15
            NIF-CLIENTE: 75502037Y
            CLIENTE: Quimicas Ebro SL
            """;

    @TempDir
    Path inbox;

    @Test
    void ordenaLosFicherosPorNombreDistinguiendoMayusculas() throws IOException {
        Files.writeString(inbox.resolve("b.txt"), "");
        Files.writeString(inbox.resolve("C.txt"), "");
        Files.writeString(inbox.resolve("A.txt"), "");

        List<String> nombres = LectorInbox.leer(inbox).stream().map(Resultado::fichero).toList();

        assertEquals(List.of("A.txt", "C.txt", "b.txt"), nombres);
    }

    @Test
    void validaElContenidoDeCadaFichero() throws IOException {
        Files.writeString(inbox.resolve("factura.txt"), VALIDO, StandardCharsets.UTF_8);

        List<Resultado> resultados = LectorInbox.leer(inbox);

        assertEquals(1, resultados.size());
        assertInstanceOf(Documento.class, resultados.get(0));
    }

    @Test
    void descartaLosSubdirectoriosSinRecorrerlos() throws IOException {
        Files.createDirectory(inbox.resolve("antiguos"));
        Files.writeString(inbox.resolve("antiguos").resolve("factura.txt"), VALIDO, StandardCharsets.UTF_8);

        assertEquals(
                List.of(new Incidencia("antiguos", Decision.DESCARTADO, "es un subdirectorio")),
                LectorInbox.leer(inbox));
    }

    @Test
    void descartaLosFicherosQueNoSonUtf8Valido() throws IOException {
        Files.write(inbox.resolve("binario.dat"), new byte[] {'T', 'I', 'P', 'O', (byte) 0xFF});

        assertEquals(
                List.of(new Incidencia("binario.dat", Decision.DESCARTADO, "no se puede leer como texto UTF-8")),
                LectorInbox.leer(inbox));
    }
}
