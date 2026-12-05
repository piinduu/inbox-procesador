package clasificador.lectura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import clasificador.dominio.Decision;
import clasificador.dominio.Documento;
import clasificador.dominio.Incidencia;
import clasificador.dominio.Mrn;
import clasificador.dominio.Nif;
import clasificador.dominio.TipoDocumento;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ValidadorDocumentoTest {

    private static final String FICHERO = "documento.txt";

    private static final String VALIDO = """
            === DOCUMENTO SIMULADO - PRUEBA TECNICA ===
            TIPO: FACTURA
            MRN: 26ES13YWB77MXATXKP
            FECHA: 2026-06-15
            NIF-CLIENTE: 75502037Y
            CLIENTE: Quimicas Ebro SL
            MERCANCIA: vino embotellado
            BULTOS: 27
            PESO-KG: 21788
            """;

    @Test
    void creaUnDocumentoConLosCamposValidos() {
        Documento esperado = new Documento(FICHERO, TipoDocumento.FACTURA, new Mrn("26ES13YWB77MXATXKP"),
                new Nif("75502037Y"), "Quimicas Ebro SL", LocalDate.of(2026, 6, 15), "", VALIDO);

        assertEquals(esperado, ValidadorDocumento.validar(FICHERO, VALIDO));
    }

    @Test
    void normalizaTipoMrnYNifAMayusculas() {
        String contenido = VALIDO
                .replace("TIPO: FACTURA", "TIPO: factura")
                .replace("MRN: 26ES13YWB77MXATXKP", "MRN:  26es13ywb77mxatxkp ")
                .replace("NIF-CLIENTE: 75502037Y", "NIF-CLIENTE: 75502037y");

        Documento documento = assertInstanceOf(Documento.class, ValidadorDocumento.validar(FICHERO, contenido));

        assertEquals(TipoDocumento.FACTURA, documento.tipo());
        assertEquals(new Mrn("26ES13YWB77MXATXKP"), documento.mrn());
        assertEquals(new Nif("75502037Y"), documento.nif());
    }

    @Test
    void conservaLaNota() {
        String contenido = VALIDO + "NOTA: RECTIFICACION: bultos corregidos\n";

        Documento documento = assertInstanceOf(Documento.class, ValidadorDocumento.validar(FICHERO, contenido));

        assertEquals("RECTIFICACION: bultos corregidos", documento.nota());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "llamar al transitario el jueves\npedir el certificado a Manolo\n"})
    void descartaElFicheroSinNingunCampoObligatorio(String contenido) {
        assertEquals(
                new Incidencia(FICHERO, Decision.DESCARTADO,
                        "faltan campos obligatorios: TIPO, MRN, FECHA, NIF-CLIENTE, CLIENTE"),
                ValidadorDocumento.validar(FICHERO, contenido));
    }

    @ParameterizedTest
    @ValueSource(strings = {"FECHA:", ""})
    void mandaARevisionElDocumentoSinFechaOConLaFechaVacia(String fecha) {
        String contenido = VALIDO.replace("FECHA: 2026-06-15", fecha);

        assertEquals(
                new Incidencia(FICHERO, Decision.REVISION_MANUAL, "faltan campos obligatorios: FECHA",
                        Optional.of(new Mrn("26ES13YWB77MXATXKP")), Optional.of(TipoDocumento.FACTURA)),
                ValidadorDocumento.validar(FICHERO, contenido));
    }

    @ParameterizedTest(name = "{2}")
    @CsvSource(delimiter = '|', value = {
            "TIPO: FACTURA | TIPO: ALBARAN | tipo no admitido: ALBARAN",
            "MRN: 26ES13YWB77MXATXKP | MRN: 26ESDX26CENWCZ1R5 | MRN con formato no válido: 26ESDX26CENWCZ1R5",
            "NIF-CLIENTE: 75502037Y | NIF-CLIENTE: 7550203Y | NIF con formato no válido: 7550203Y",
            "NIF-CLIENTE: 75502037Y | NIF-CLIENTE: 75502037D | NIF con letra de control incorrecta: 75502037D",
            "FECHA: 2026-06-15 | FECHA: 2026-02-30 | fecha no válida: 2026-02-30",
            "FECHA: 2026-06-15 | FECHA: 15/06/2026 | fecha no válida: 15/06/2026"
    })
    void mandaARevisionManualElCampoNoValido(String original, String cambiado, String motivo) {
        String contenido = VALIDO.replace(original, cambiado);

        Incidencia incidencia = assertInstanceOf(Incidencia.class, ValidadorDocumento.validar(FICHERO, contenido));

        assertEquals(Decision.REVISION_MANUAL, incidencia.decision());
        assertEquals(motivo, incidencia.motivo());
    }

    @Test
    void guardaElMrnYElTipoDeLaIncidenciaSiSonValidos() {
        String contenido = VALIDO.replace("NIF-CLIENTE: 75502037Y", "NIF-CLIENTE: 75502037D");

        Incidencia incidencia = assertInstanceOf(Incidencia.class, ValidadorDocumento.validar(FICHERO, contenido));

        assertEquals(Optional.of(new Mrn("26ES13YWB77MXATXKP")), incidencia.mrn());
        assertEquals(Optional.of(TipoDocumento.FACTURA), incidencia.tipo());
    }

    @Test
    void reportaSoloLaPrimeraReglaQueFalla() {
        String contenido = VALIDO
                .replace("TIPO: FACTURA", "TIPO: ALBARAN")
                .replace("NIF-CLIENTE: 75502037Y", "NIF-CLIENTE: 75502037D");

        assertEquals(
                new Incidencia(FICHERO, Decision.REVISION_MANUAL, "tipo no admitido: ALBARAN",
                        Optional.of(new Mrn("26ES13YWB77MXATXKP")), Optional.empty()),
                ValidadorDocumento.validar(FICHERO, contenido));
    }
}
