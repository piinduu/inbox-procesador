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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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
                        List.of(dua, certorigen))),
                clasificacion.expedientes());
        assertEquals(
                List.of(new Incidencia("CERTORIGEN_26ES13YWB77MXATXKP_20260615_75502037Y.txt",
                        Decision.REVISION_MANUAL,
                        "NIF 75502037Y distinto al del DUA del expediente 26ESDX26CENWCZ1R5N: 50693756P")),
                clasificacion.incidencias());
    }

    @Test
    void mandaARevisionTodoElExpedienteSiHayNifDistintosYNoHayDua() {
        List<Resultado> resultados = List.of(
                documento("factura.txt", TipoDocumento.FACTURA, "26ESDX26CENWCZ1R5N", "50693756P"),
                documento("packing.txt", TipoDocumento.PACKING, "26ESDX26CENWCZ1R5N", "75502037Y"));

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(resultados);

        String motivo = "NIF distintos en el expediente y sin un único DUA que indique el cliente";
        assertEquals(List.of(), clasificacion.expedientes());
        assertEquals(
                List.of(new Incidencia("factura.txt", Decision.REVISION_MANUAL, motivo),
                        new Incidencia("packing.txt", Decision.REVISION_MANUAL, motivo)),
                clasificacion.incidencias());
    }

    @Test
    void mandaARevisionLosDuaDistintosYArchivaElRestoSiSusNifCoinciden() {
        Documento factura = documento("factura.txt", TipoDocumento.FACTURA, "26ESDX26CENWCZ1R5N", "50693756P");
        List<Resultado> resultados = List.of(
                documento("dua_a.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "50693756P"),
                documento("dua_b.txt", TipoDocumento.DUA, "26ESDX26CENWCZ1R5N", "75502037Y"),
                factura);

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(resultados);

        assertEquals(List.of(factura), clasificacion.expedientes().get(0).documentos());
        assertEquals(List.of("dua_a.txt", "dua_b.txt"),
                clasificacion.incidencias().stream().map(Incidencia::fichero).toList());
    }

    @Test
    void archivaLaRectificacionDelDuaQueCorrigeElNif() {
        Documento original = documento("dua.txt", TipoDocumento.DUA, "26ES1XMXPFFDZN97KD", "50693756P");
        Documento rectificado = new Documento("dua (1).txt", TipoDocumento.DUA, original.mrn(),
                new Nif("12898185S"), "Cliente 12898185S", original.fecha(), "RECTIFICACION: NIF corregido",
                "contenido de dua (1).txt");
        Documento factura = documento("factura.txt", TipoDocumento.FACTURA, "26ES1XMXPFFDZN97KD", "12898185S");
        Documento packing = documento("packing.txt", TipoDocumento.PACKING, "26ES1XMXPFFDZN97KD", "12898185S");

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(List.of(original, rectificado, factura, packing));

        assertEquals(
                List.of(new Expediente(new Nif("12898185S"), "Cliente 12898185S", new Mrn("26ES1XMXPFFDZN97KD"),
                        List.of(rectificado, factura, packing))),
                clasificacion.expedientes());
        assertEquals(
                List.of(new Incidencia("dua.txt", Decision.DESCARTADO, "sustituido por la rectificación dua (1).txt")),
                clasificacion.incidencias());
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
    void archivaLaRectificacionYDescartaElOriginal() {
        Documento original = documento("DUA_26ES1XMXPFFDZN97KD_20260521_12898185S.txt",
                TipoDocumento.DUA, "26ES1XMXPFFDZN97KD", "12898185S");
        Documento rectificado = rectificacion(original, "DUA_26ES1XMXPFFDZN97KD_20260521_12898185S (1).txt");

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(List.of(original, rectificado));

        assertEquals(List.of(rectificado), clasificacion.expedientes().get(0).documentos());
        assertEquals(
                List.of(new Incidencia("DUA_26ES1XMXPFFDZN97KD_20260521_12898185S.txt", Decision.DESCARTADO,
                        "sustituido por la rectificación DUA_26ES1XMXPFFDZN97KD_20260521_12898185S (1).txt")),
                clasificacion.incidencias());
    }

    @Test
    void descartaLaCopiaYElOriginalSustituidoPorLaRectificacion() {
        Documento original = documento("DUA_26ES1XMXPFFDZN97KD_20260521_12898185S.txt",
                TipoDocumento.DUA, "26ES1XMXPFFDZN97KD", "12898185S");
        Documento copia = copia(original, "DUA_26ES1XMXPFFDZN97KD_20260521_12898185S_copia.txt");
        Documento rectificado = rectificacion(original, "DUA_26ES1XMXPFFDZN97KD_20260521_12898185S (1).txt");

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(List.of(original, copia, rectificado));

        assertEquals(List.of(rectificado), clasificacion.expedientes().get(0).documentos());
        assertEquals(
                List.of(new Incidencia("DUA_26ES1XMXPFFDZN97KD_20260521_12898185S.txt", Decision.DESCARTADO,
                                "sustituido por la rectificación DUA_26ES1XMXPFFDZN97KD_20260521_12898185S (1).txt"),
                        new Incidencia("DUA_26ES1XMXPFFDZN97KD_20260521_12898185S_copia.txt", Decision.DESCARTADO,
                                "copia idéntica de DUA_26ES1XMXPFFDZN97KD_20260521_12898185S.txt")),
                clasificacion.incidencias());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Rectificacion: bultos corregidos", "RECTIFICACIÓN: bultos corregidos"})
    void reconoceLaRectificacionSinDistinguirMayusculasNiTildes(String nota) {
        Documento original = documento("factura.txt", TipoDocumento.FACTURA, "26ESSD385Y6CJ6F92R", "46490500W");
        Documento rectificado = new Documento("factura (1).txt", original.tipo(), original.mrn(), original.nif(),
                original.cliente(), original.fecha(), nota, "otro contenido");

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(List.of(original, rectificado));

        assertEquals(List.of(rectificado), clasificacion.expedientes().get(0).documentos());
    }

    @Test
    void mandaARevisionLasVersionesDistintasSinRectificacion() {
        Documento dua = documento("dua.txt", TipoDocumento.DUA, "26ESSD385Y6CJ6F92R", "46490500W");
        Documento facturaA = documento("factura_a.txt", TipoDocumento.FACTURA, "26ESSD385Y6CJ6F92R", "46490500W");
        Documento facturaB = documento("factura_b.txt", TipoDocumento.FACTURA, "26ESSD385Y6CJ6F92R", "46490500W");

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(List.of(dua, facturaA, facturaB));

        String motivo = "versiones distintas de FACTURA que no son un original y su rectificación";
        assertEquals(List.of(dua), clasificacion.expedientes().get(0).documentos());
        assertEquals(
                List.of(new Incidencia("factura_a.txt", Decision.REVISION_MANUAL, motivo),
                        new Incidencia("factura_b.txt", Decision.REVISION_MANUAL, motivo)),
                clasificacion.incidencias());
    }

    @Test
    void mandaARevisionVariosOriginalesConUnaSolaRectificacion() {
        Documento originalA = documento("factura_a.txt", TipoDocumento.FACTURA, "26ESSD385Y6CJ6F92R", "46490500W");
        Documento originalB = documento("factura_b.txt", TipoDocumento.FACTURA, "26ESSD385Y6CJ6F92R", "46490500W");
        Documento rectificada = rectificacion(originalA, "factura_c.txt");

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(List.of(originalA, originalB, rectificada));

        assertEquals(List.of(), clasificacion.expedientes());
        assertEquals(List.of("factura_a.txt", "factura_b.txt", "factura_c.txt"),
                clasificacion.incidencias().stream().map(Incidencia::fichero).toList());
    }

    @Test
    void mandaARevisionVariasRectificacionesDelMismoDocumento() {
        Documento original = documento("factura.txt", TipoDocumento.FACTURA, "26ESSD385Y6CJ6F92R", "46490500W");
        Documento rectificadaA = rectificacion(original, "factura_a.txt");
        Documento rectificadaB = rectificacion(original, "factura_b.txt");

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(List.of(original, rectificadaA, rectificadaB));

        assertEquals(List.of(), clasificacion.expedientes());
        assertEquals(List.of("factura.txt", "factura_a.txt", "factura_b.txt"),
                clasificacion.incidencias().stream().map(Incidencia::fichero).toList());
    }

    @Test
    void archivaConAvisoElDocumentoConFechaDeOtroAnioQueElMrn() {
        Documento transporte = new Documento("TRANSPORTE_26ES26FUALY9PLRV38_20270115_55464039E.txt",
                TipoDocumento.TRANSPORTE, new Mrn("26ES26FUALY9PLRV38"), new Nif("55464039E"),
                "Vinos Rioja Export SA", LocalDate.of(2027, 1, 15), "", "contenido del transporte");

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(List.of(transporte));

        assertEquals(List.of(transporte), clasificacion.expedientes().get(0).documentos());
        assertEquals(
                List.of(new Incidencia("TRANSPORTE_26ES26FUALY9PLRV38_20270115_55464039E.txt", Decision.ARCHIVADO,
                        "fecha 2027-01-15 de un año distinto al del MRN: 2026")),
                clasificacion.incidencias());
    }

    @Test
    void soloAvisaDeLaFechaEnLosDocumentosQueSeArchivan() {
        Documento original = new Documento("transporte.txt", TipoDocumento.TRANSPORTE,
                new Mrn("26ES26FUALY9PLRV38"), new Nif("55464039E"), "Vinos Rioja Export SA",
                LocalDate.of(2027, 1, 15), "", "contenido del transporte");
        Documento copia = copia(original, "transporte_copia.txt");

        Clasificacion clasificacion = ProcesadorExpedientes.procesar(List.of(original, copia));

        assertEquals(
                List.of(new Incidencia("transporte.txt", Decision.ARCHIVADO,
                                "fecha 2027-01-15 de un año distinto al del MRN: 2026"),
                        new Incidencia("transporte_copia.txt", Decision.DESCARTADO,
                                "copia idéntica de transporte.txt")),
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

    private static Documento rectificacion(Documento original, String fichero) {
        return new Documento(fichero, original.tipo(), original.mrn(), original.nif(), original.cliente(),
                original.fecha(), "RECTIFICACION: bultos corregidos", "contenido de " + fichero);
    }
}
