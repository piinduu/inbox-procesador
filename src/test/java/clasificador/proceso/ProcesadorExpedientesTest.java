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
    void mandaARevisionElDocumentoConUnNifDistintoAlDelDua() {
        Documento ajeno = documento("CERTORIGEN_26ES13YWB77MXATXKP_20260615_75502037Y.txt",
                TipoDocumento.CERTORIGEN, "26ESDX26CENWCZ1R5N", "75502037Y");
        Documento certorigen = documento("CERTORIGEN_26ESDX26CENWCZ1R5N_20260507_50693756P.txt",
                TipoDocumento.CERTORIGEN, "26ESDX26CENWCZ1R5N", "50693756P");
        Documento dua = documento("DUA_26ESDX26CENWCZ1R5N_20260507_50693756P.txt",
                TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P");

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(List.of(ajeno, certorigen, dua));

        assertEquals(
                List.of(new Expediente(new Nif("50693756P"), "Cliente 50693756P", new Mrn("26ESDX26CENWCZ1R5N"),
                        List.of(certorigen, dua))),
                clasificacion.expedientes());
        assertEquals(
                List.of(new Incidencia("CERTORIGEN_26ES13YWB77MXATXKP_20260615_75502037Y.txt",
                        Decision.REVISION_MANUAL, "NIF 75502037Y distinto al del DUA del expediente: 50693756P")),
                clasificacion.incidencias());
    }

    @Test
    void mandaARevisionTodoElExpedienteSiHayNifDistintosYNoHayDua() {
        List<Resultado> resultados = List.of(
                documento("factura.txt", TipoDocumento.FACTURA, "26ESDX26CENWCZ1R5N", "50693756P"),
                documento("packing.txt", TipoDocumento.PACKING, "26ESDX26CENWCZ1R5N", "75502037Y"));

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(resultados);

        String motivo = "NIF distintos en el expediente y sin un DUA que indique el cliente";
        assertEquals(List.of(), clasificacion.expedientes());
        assertEquals(
                List.of(new Incidencia("factura.txt", Decision.REVISION_MANUAL, motivo),
                        new Incidencia("packing.txt", Decision.REVISION_MANUAL, motivo)),
                clasificacion.incidencias());
    }

    @Test
    void mandaARevisionTodoElExpedienteSiLosDuaTienenNifDistintos() {
        List<Resultado> resultados = List.of(
                documento("dua_a.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P"),
                documento("dua_b.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "75502037Y"),
                documento("factura.txt", TipoDocumento.FACTURA, "26ESDX26CENWCZ1R5N", "50693756P"));

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(resultados);

        assertEquals(List.of(), clasificacion.expedientes());
        assertEquals(List.of("dua_a.txt", "dua_b.txt", "factura.txt"),
                clasificacion.incidencias().stream().map(Incidencia::fichero).toList());
    }

    @Test
    void archivaElPrimeroPorNombreYDescartaLaCopiaIdentica() {
        Documento original = documento("PACKING_26ESDX26CENWCZ1R5N_20260507_50693756P.txt",
                TipoDocumento.PACKING, "26ESDX26CENWCZ1R5N", "50693756P");
        Documento copia = copia(original, "PACKING_26ESDX26CENWCZ1R5N_20260507_50693756P_copia.txt");

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(List.of(copia, original));

        assertEquals(List.of(original), clasificacion.expedientes().get(0).documentos());
        assertEquals(
                List.of(new Incidencia("PACKING_26ESDX26CENWCZ1R5N_20260507_50693756P_copia.txt",
                        Decision.DESCARTADO,
                        "copia idéntica de PACKING_26ESDX26CENWCZ1R5N_20260507_50693756P.txt")),
                clasificacion.incidencias());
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

    private static Documento copia(Documento original, String fichero) {
        return new Documento(fichero, original.tipo(), original.mrn(), original.nif(), original.cliente(),
                original.fecha(), original.nota(), original.contenido());
    }
}
