package clasificador.salida;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import clasificador.dominio.Decision;
import clasificador.dominio.Documento;
import clasificador.dominio.Expediente;
import clasificador.dominio.Incidencia;
import clasificador.dominio.Mrn;
import clasificador.dominio.Nif;
import clasificador.dominio.TipoDocumento;
import clasificador.proceso.Clasificacion;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class InformeTest {

    @Test
    void generaElResumenLosExpedientesYLasIncidencias() {
        Clasificacion clasificacion = new Clasificacion(
                List.of(
                        expediente("46490500W", "Frutas Levante SL", "26ESY3834NB29S6VN4",
                                TipoDocumento.DUA, TipoDocumento.FACTURA, TipoDocumento.PACKING),
                        expediente("50693756P", "Electro Import Iberia SL", "26ESDX26CENWCZ1R5N",
                                TipoDocumento.DUA, TipoDocumento.TRANSPORTE)),
                List.of(
                        new Incidencia("TRANSPORTE_2027.txt", Decision.ARCHIVADO,
                                "fecha 2027-01-15 de un año distinto al del MRN: 2026"),
                        new Incidencia("TRANSPORTE_x.txt", Decision.REVISION_MANUAL,
                                "MRN con formato no válido: 26ESDX26CENWCZ1R5"),
                        new Incidencia("~$factura.tmp", Decision.DESCARTADO,
                                "faltan campos obligatorios: TIPO, MRN, FECHA, NIF-CLIENTE, CLIENTE")));

        assertEquals("""
                # Informe de clasificación

                - Expedientes: 2 (completos: 1, incompletos: 1)
                - Incidencias: 3 (archivado: 1, revisión manual: 1, descartado: 1)

                ## Expedientes

                | Cliente | NIF | MRN | Estado | Encontrados | Ausentes |
                |---|---|---|---|---|---|
                | Frutas Levante SL | 46490500W | [26ESY3834NB29S6VN4](archivo/46490500W/26ESY3834NB29S6VN4/) \
                | Completo | DUA, FACTURA, PACKING | — |
                | Electro Import Iberia SL | 50693756P | [26ESDX26CENWCZ1R5N](archivo/50693756P/26ESDX26CENWCZ1R5N/) \
                | Incompleto | DUA, TRANSPORTE | FACTURA, PACKING |

                ## Incidencias

                | Fichero | Problema | Decisión |
                |---|---|---|
                | `TRANSPORTE_2027.txt` | fecha 2027-01-15 de un año distinto al del MRN: 2026 | Archivado |
                | `TRANSPORTE_x.txt` | MRN con formato no válido: 26ESDX26CENWCZ1R5 | Revisión manual |
                | `~$factura.tmp` | faltan campos obligatorios: TIPO, MRN, FECHA, NIF-CLIENTE, CLIENTE | Descartado |
                """, Informe.generar(clasificacion));
    }

    @Test
    void marcaLosDocumentosAusentesQueEstanEnRevision() {
        Mrn mrn = new Mrn("26ES6YUREB0VGFKKS9");
        Clasificacion clasificacion = new Clasificacion(
                List.of(expediente("55464039E", "Vinos Rioja Export SA", mrn.valor(), TipoDocumento.FACTURA)),
                List.of(new Incidencia("dua.txt", Decision.REVISION_MANUAL, "NIF con letra de control incorrecta",
                                Optional.of(mrn), Optional.of(TipoDocumento.DUA)),
                        new Incidencia("packing.txt", Decision.DESCARTADO, "copia idéntica de otro.txt",
                                Optional.of(mrn), Optional.of(TipoDocumento.PACKING))));

        assertTrue(Informe.generar(clasificacion).contains("| Incompleto | FACTURA | DUA (en revisión), PACKING |"));
    }

    @Test
    void escapaLasBarrasVerticalesDeLasCeldas() {
        Clasificacion clasificacion = new Clasificacion(
                List.of(expediente("46490500W", "Frutas | Levante", "26ESY3834NB29S6VN4", TipoDocumento.DUA)),
                List.of(new Incidencia("a|b.txt", Decision.REVISION_MANUAL, "tipo no admitido: A|B")));

        String informe = Informe.generar(clasificacion);

        assertTrue(informe.contains("| Frutas \\| Levante | 46490500W |"));
        assertTrue(informe.contains("| `a\\|b.txt` | tipo no admitido: A\\|B | Revisión manual |"));
    }

    private static Expediente expediente(String nif, String cliente, String mrn, TipoDocumento... tipos) {
        List<Documento> documentos = List.of(tipos).stream()
                .map(tipo -> new Documento(tipo + ".txt", tipo, new Mrn(mrn), new Nif(nif), cliente,
                        LocalDate.of(2026, 1, 15), "", "TIPO: " + tipo))
                .toList();
        return new Expediente(new Nif(nif), cliente, new Mrn(mrn), documentos);
    }
}
