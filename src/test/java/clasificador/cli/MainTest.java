package clasificador.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainTest {

    private static final String DUA = """
            TIPO: DUA
            MRN: 26ESDX26CENWCZ1R5N
            FECHA: 2026-01-15
            NIF-CLIENTE: 50693756P
            CLIENTE: Cliente de prueba
            """;

    @TempDir
    Path directorio;

    private final ByteArrayOutputStream salidaEstandar = new ByteArrayOutputStream();
    private final ByteArrayOutputStream salidaErrores = new ByteArrayOutputStream();

    @Test
    void devuelveUnoConUnaOpcionDesconocida() {
        int codigo = ejecutar("--entrada", "inbox");

        assertEquals(1, codigo);
        assertTrue(errores().contains("uso: java -jar target/clasificador.jar"));
    }

    @Test
    void devuelveUnoSiUnaOpcionNoTieneValor() {
        int codigo = ejecutar("--inbox");

        assertEquals(1, codigo);
        assertTrue(errores().contains("falta el valor de --inbox"));
    }

    @Test
    void devuelveUnoSiUnaRutaNoEsValida() {
        int codigo = ejecutar("--salida", "a\0b");

        assertEquals(1, codigo);
        assertTrue(errores().contains("ruta no válida en --salida"));
    }

    @Test
    void devuelveUnoSiElInboxNoExiste() {
        Path salida = directorio.resolve("salida");

        int codigo = ejecutar("--inbox", directorio.resolve("no-existe").toString(), "--salida", salida.toString());

        assertEquals(1, codigo);
        assertTrue(errores().contains("el inbox no existe o no es un directorio"));
        assertFalse(Files.exists(salida));
    }

    @Test
    void escribeLaSalidaYMuestraUnResumen() throws IOException {
        Path inbox = Files.createDirectory(directorio.resolve("inbox"));
        Files.writeString(inbox.resolve("dua.txt"), DUA, StandardCharsets.UTF_8);
        Path salida = directorio.resolve("salida");

        int codigo = ejecutar("--inbox", inbox.toString(), "--salida", salida.toString());

        assertEquals(0, codigo);
        assertTrue(Files.exists(salida.resolve("archivo/50693756P/26ESDX26CENWCZ1R5N/DUA.txt")));
        assertTrue(Files.exists(salida.resolve("informe.md")));
        assertTrue(salidaEstandar.toString(StandardCharsets.UTF_8).contains("expedientes: 1, incidencias: 0"));
    }

    @Test
    void devuelveUnoSinTocarNadaSiLaSalidaTieneFicherosAjenos() throws IOException {
        Path inbox = Files.createDirectory(directorio.resolve("inbox"));
        Files.writeString(inbox.resolve("dua.txt"), DUA, StandardCharsets.UTF_8);
        Path salida = Files.createDirectory(directorio.resolve("salida"));
        Files.writeString(salida.resolve("tesis.docx"), "importante", StandardCharsets.UTF_8);

        int codigo = ejecutar("--inbox", inbox.toString(), "--salida", salida.toString());

        assertEquals(1, codigo);
        assertTrue(errores().contains("no lo ha generado el clasificador"));
        assertEquals("importante", Files.readString(salida.resolve("tesis.docx"), StandardCharsets.UTF_8));
        assertFalse(Files.exists(salida.resolve("informe.md")));
    }

    @Test
    void devuelveDosSiLaSalidaEsUnFichero() throws IOException {
        Path inbox = Files.createDirectory(directorio.resolve("inbox"));
        Files.writeString(inbox.resolve("dua.txt"), DUA, StandardCharsets.UTF_8);
        Path salida = Files.writeString(directorio.resolve("salida"), "", StandardCharsets.UTF_8);

        int codigo = ejecutar("--inbox", inbox.toString(), "--salida", salida.toString());

        assertEquals(2, codigo);
        assertTrue(errores().contains("error de E/S"));
    }

    private int ejecutar(String... args) {
        return Main.ejecutar(args,
                new PrintStream(salidaEstandar, true, StandardCharsets.UTF_8),
                new PrintStream(salidaErrores, true, StandardCharsets.UTF_8));
    }

    private String errores() {
        return salidaErrores.toString(StandardCharsets.UTF_8);
    }
}
