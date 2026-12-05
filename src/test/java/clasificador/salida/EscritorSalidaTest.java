package clasificador.salida;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import clasificador.dominio.Decision;
import clasificador.dominio.Documento;
import clasificador.dominio.Expediente;
import clasificador.dominio.Incidencia;
import clasificador.dominio.Mrn;
import clasificador.dominio.Nif;
import clasificador.dominio.TipoDocumento;
import clasificador.lectura.LectorInbox;
import clasificador.proceso.Clasificacion;
import clasificador.proceso.ProcesadorExpedientes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EscritorSalidaTest {

    private static final Path INBOX_REAL = Path.of("inbox");

    @TempDir
    Path directorio;

    Path inbox;
    Path salida;

    @BeforeEach
    void crearInbox() throws IOException {
        inbox = Files.createDirectory(directorio.resolve("inbox"));
        salida = directorio.resolve("salida");
    }

    @Test
    void archivaCadaDocumentoPorNifMrnYTipoConLosMismosBytes() throws IOException {
        Documento dua = documentoEnInbox("dua 26.TXT", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P");

        EscritorSalida.escribir(clasificacion(dua), inbox, salida);

        assertArrayEquals(
                Files.readAllBytes(inbox.resolve("dua 26.TXT")),
                Files.readAllBytes(salida.resolve("archivo/50693756P/26ESDX26CENWCZ1R5N/DUA.txt")));
    }

    @Test
    void escribeElInformeEnUtf8() throws IOException {
        Documento dua = documentoEnInbox("dua.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P");
        Clasificacion clasificacion = clasificacion(dua);

        EscritorSalida.escribir(clasificacion, inbox, salida);

        assertArrayEquals(
                Informe.generar(clasificacion).getBytes(StandardCharsets.UTF_8),
                Files.readAllBytes(salida.resolve("informe.md")));
    }

    @Test
    void escribeSoloElMarcadorElInformeYLosDocumentosDeLosExpedientes() throws IOException {
        Documento dua = documentoEnInbox("dua.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P");
        Documento factura = documentoEnInbox("factura.txt", TipoDocumento.FACTURA, "26ESDX26CENWCZ1R5N", "50693756P");
        Files.writeString(inbox.resolve("notas.txt"), "sin campos", StandardCharsets.UTF_8);
        Clasificacion clasificacion = new Clasificacion(
                List.of(expediente(dua, factura)),
                List.of(new Incidencia("notas.txt", Decision.DESCARTADO, "faltan campos obligatorios")));

        EscritorSalida.escribir(clasificacion, inbox, salida);

        assertEquals(
                Set.of(".clasificador", "informe.md",
                        "archivo/50693756P/26ESDX26CENWCZ1R5N/DUA.txt",
                        "archivo/50693756P/26ESDX26CENWCZ1R5N/FACTURA.txt"),
                ficheros(salida).keySet());
    }

    @Test
    void sustituyeLaSalidaAnteriorSinDejarFicherosViejos() throws IOException {
        Documento viejo = documentoEnInbox("viejo.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P");
        EscritorSalida.escribir(clasificacion(viejo), inbox, salida);
        Documento nuevo = documentoEnInbox("nuevo.txt", TipoDocumento.DUA, "26ESY3834NB29S6VN4", "46490500W");

        EscritorSalida.escribir(clasificacion(nuevo), inbox, salida);

        assertEquals(
                Set.of(".clasificador", "informe.md", "archivo/46490500W/26ESY3834NB29S6VN4/DUA.txt"),
                ficheros(salida).keySet());
        assertFalse(Files.exists(directorio.resolve("salida.tmp")));
    }

    @Test
    void conservaLaSalidaAnteriorSiLaEscrituraFallaAMitad() throws IOException {
        Documento dua = documentoEnInbox("dua.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P");
        EscritorSalida.escribir(clasificacion(dua), inbox, salida);
        Map<String, String> anterior = ficheros(salida);
        Documento borrada = documentoEnInbox("factura.txt", TipoDocumento.FACTURA, "26ESDX26CENWCZ1R5N", "50693756P");
        Files.delete(inbox.resolve("factura.txt"));
        Clasificacion conFicheroBorrado = new Clasificacion(List.of(expediente(dua, borrada)), List.of());

        assertThrows(NoSuchFileException.class,
                () -> EscritorSalida.escribir(conFicheroBorrado, inbox, salida));

        assertEquals(anterior, ficheros(salida));
    }

    @Test
    void borraElSalidaTmpQueDejoUnaEjecucionInterrumpida() throws IOException {
        Path temporal = Files.createDirectories(directorio.resolve("salida.tmp/archivo/46490500W"));
        Files.createFile(directorio.resolve("salida.tmp/.clasificador"));
        Files.writeString(temporal.resolve("DUA.txt"), "a medias", StandardCharsets.UTF_8);
        Documento dua = documentoEnInbox("dua.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P");

        EscritorSalida.escribir(clasificacion(dua), inbox, salida);

        assertEquals(
                Set.of(".clasificador", "informe.md", "archivo/50693756P/26ESDX26CENWCZ1R5N/DUA.txt"),
                ficheros(salida).keySet());
        assertFalse(Files.exists(directorio.resolve("salida.tmp")));
    }

    @Test
    void aceptaUnaSalidaVaciaSinMarcador() throws IOException {
        Files.createDirectory(salida);
        Documento dua = documentoEnInbox("dua.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P");

        EscritorSalida.escribir(clasificacion(dua), inbox, salida);

        assertTrue(Files.exists(salida.resolve("archivo/50693756P/26ESDX26CENWCZ1R5N/DUA.txt")));
    }

    @Test
    void abortaSinTocarNadaSiLaSalidaTieneFicherosYNoTieneMarcador() throws IOException {
        Path ajeno = Files.createDirectories(salida).resolve("importante.txt");
        Files.writeString(ajeno, "no es del clasificador", StandardCharsets.UTF_8);
        Documento dua = documentoEnInbox("dua.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P");

        assertThrows(SalidaNoValidaException.class,
                () -> EscritorSalida.escribir(clasificacion(dua), inbox, salida));

        assertEquals(Set.of("importante.txt"), ficheros(salida).keySet());
        assertFalse(Files.exists(directorio.resolve("salida.tmp")));
    }

    @Test
    void abortaSinTocarNadaSiElSalidaTmpTieneFicherosYNoTieneMarcador() throws IOException {
        Path ajeno = Files.createDirectories(directorio.resolve("salida.tmp")).resolve("importante.txt");
        Files.writeString(ajeno, "no es del clasificador", StandardCharsets.UTF_8);
        Documento dua = documentoEnInbox("dua.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P");

        assertThrows(SalidaNoValidaException.class,
                () -> EscritorSalida.escribir(clasificacion(dua), inbox, salida));

        assertTrue(Files.exists(ajeno));
        assertFalse(Files.exists(salida));
    }

    @Test
    void abortaSiLaSalidaEstaDentroDelInbox() throws IOException {
        Documento dua = documentoEnInbox("dua.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P");

        assertThrows(SalidaNoValidaException.class,
                () -> EscritorSalida.escribir(clasificacion(dua), inbox, inbox.resolve("salida")));

        assertEquals(Set.of("dua.txt"), ficheros(inbox).keySet());
    }

    @Test
    void abortaSinTocarNadaSiElInboxEstaDentroDeLaSalida() throws IOException {
        Files.createDirectories(salida);
        Files.createFile(salida.resolve(".clasificador"));
        Path inboxDentro = Files.createDirectory(salida.resolve("inbox"));
        Files.writeString(inboxDentro.resolve("dua.txt"), "TIPO: DUA", StandardCharsets.UTF_8);
        Documento dua = new Documento("dua.txt", TipoDocumento.DUA, new Mrn("26ESDX26CENWCZ1R5N"),
                new Nif("50693756P"), "Cliente", LocalDate.of(2026, 1, 15), "", "TIPO: DUA");

        assertThrows(SalidaNoValidaException.class,
                () -> EscritorSalida.escribir(clasificacion(dua), inboxDentro, salida));

        assertEquals(Set.of(".clasificador", "inbox/dua.txt"), ficheros(salida).keySet());
    }

    @Test
    void abortaSinTocarNadaSiElInboxEsElSalidaTmp() throws IOException {
        Path inboxTemporal = Files.createDirectory(directorio.resolve("salida.tmp"));
        Files.createFile(inboxTemporal.resolve(".clasificador"));
        Files.writeString(inboxTemporal.resolve("dua.txt"), "TIPO: DUA", StandardCharsets.UTF_8);
        Documento dua = new Documento("dua.txt", TipoDocumento.DUA, new Mrn("26ESDX26CENWCZ1R5N"),
                new Nif("50693756P"), "Cliente", LocalDate.of(2026, 1, 15), "", "TIPO: DUA");

        assertThrows(SalidaNoValidaException.class,
                () -> EscritorSalida.escribir(clasificacion(dua), inboxTemporal, salida));

        assertEquals(Set.of(".clasificador", "dua.txt"), ficheros(inboxTemporal).keySet());
    }

    @Test
    void dosEjecucionesSobreElInboxRealDanLaMismaSalida() throws IOException {
        Clasificacion clasificacion = ProcesadorExpedientes.procesar(LectorInbox.leer(INBOX_REAL));

        EscritorSalida.escribir(clasificacion, INBOX_REAL, salida);
        Map<String, String> primera = ficheros(salida);
        EscritorSalida.escribir(clasificacion, INBOX_REAL, salida);

        assertEquals(primera, ficheros(salida));
    }

    @Test
    void noModificaElInboxReal() throws IOException {
        Map<String, String> antes = ficheros(INBOX_REAL);

        EscritorSalida.escribir(ProcesadorExpedientes.procesar(LectorInbox.leer(INBOX_REAL)), INBOX_REAL, salida);

        assertEquals(antes, ficheros(INBOX_REAL));
    }

    private Documento documentoEnInbox(String fichero, TipoDocumento tipo, String mrn, String nif)
            throws IOException {
        String contenido = "TIPO: " + tipo + "\nMRN: " + mrn + "\nNIF-CLIENTE: " + nif + "\n";
        Files.writeString(inbox.resolve(fichero), contenido, StandardCharsets.UTF_8);
        return new Documento(fichero, tipo, new Mrn(mrn), new Nif(nif), "Cliente " + nif,
                LocalDate.of(2026, 1, 15), "", contenido);
    }

    private static Expediente expediente(Documento... documentos) {
        Documento primero = documentos[0];
        return new Expediente(primero.nif(), primero.cliente(), primero.mrn(), List.of(documentos));
    }

    private static Clasificacion clasificacion(Documento documento) {
        return new Clasificacion(List.of(expediente(documento)), List.of());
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
