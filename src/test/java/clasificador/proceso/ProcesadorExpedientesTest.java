package clasificador.proceso;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import clasificador.dominio.Decision;
import clasificador.dominio.Documento;
import clasificador.dominio.Expediente;
import clasificador.dominio.Incidencia;
import clasificador.dominio.Mrn;
import clasificador.dominio.Nif;
import clasificador.dominio.Resultado;
import clasificador.dominio.TipoDocumento;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

class ProcesadorExpedientesTest {

    @Test
    void agrupaLosDocumentosDelMismoMrnEnUnExpediente() {
        Documento dua = documento("dua.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P");
        Documento factura = documento("factura.txt", TipoDocumento.FACTURA, "26ESDX26CENWCZ1R5N", "50693756P");

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(List.of(dua, factura));

        assertEquals(
                List.of(new Expediente(new Nif("50693756P"), "Cliente 50693756P", new Mrn("26ESDX26CENWCZ1R5N"),
                        List.of(dua, factura))),
                clasificacion.expedientes());
    }

    @Test
    void ordenaLosExpedientesPorNifYMrn() {
        List<Resultado> resultados = List.of(
                documento("a.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P"),
                documento("b.txt", TipoDocumento.DUA, "26ESY3834NB29S6VN4", "46490500W"),
                documento("c.txt", TipoDocumento.DUA, "26ESSD385Y6CJ6F92R", "46490500W"));

        List<String> mrns = ProcesadorExpedientes.procesar(resultados).expedientes().stream()
                .map(expediente -> expediente.mrn().valor())
                .toList();

        assertEquals(List.of("26ESSD385Y6CJ6F92R", "26ESY3834NB29S6VN4", "26ESDX26CENWCZ1R5N"), mrns);
    }

    @Test
    void indicaLosDocumentosObligatoriosQueFaltan() {
        List<Resultado> resultados = List.of(
                documento("dua.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P"),
                documento("transporte.txt", TipoDocumento.TRANSPORTE, "26ESDX26CENWCZ1R5N", "50693756P"));

        Expediente expediente = ProcesadorExpedientes.procesar(resultados).expedientes().get(0);

        assertFalse(expediente.completo());
        assertEquals(List.of(TipoDocumento.FACTURA, TipoDocumento.PACKING), expediente.faltan());
    }

    @Test
    void consideraCompletoElExpedienteConDuaFacturaYPacking() {
        List<Resultado> resultados = List.of(
                documento("dua.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P"),
                documento("factura.txt", TipoDocumento.FACTURA, "26ESDX26CENWCZ1R5N", "50693756P"),
                documento("packing.txt", TipoDocumento.PACKING, "26ESDX26CENWCZ1R5N", "50693756P"));

        Expediente expediente = ProcesadorExpedientes.procesar(resultados).expedientes().get(0);

        assertTrue(expediente.completo());
        assertEquals(List.of(), expediente.faltan());
    }

    @Test
    void conservaLasIncidenciasDeLecturaOrdenadasPorFichero() {
        Incidencia vacio = new Incidencia("vacio.txt", Decision.DESCARTADO, "faltan campos obligatorios: TIPO");
        Incidencia notas = new Incidencia("notas_reunion.txt", Decision.DESCARTADO, "faltan campos obligatorios: TIPO");
        Documento dua = documento("dua.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P");

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(List.of(vacio, dua, notas));

        assertEquals(List.of(notas, vacio), clasificacion.incidencias());
    }

    private static Documento documento(String fichero, TipoDocumento tipo, String mrn, String nif) {
        return new Documento(fichero, tipo, new Mrn(mrn), new Nif(nif), "Cliente " + nif,
                LocalDate.of(2026, 5, 7), "", "contenido de " + fichero);
    }
}
