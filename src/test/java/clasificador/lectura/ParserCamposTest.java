package clasificador.lectura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

class ParserCamposTest {

    @Test
    void separaCadaLineaEnClaveYValor() {
        String contenido = """
                === DOCUMENTO SIMULADO - PRUEBA TECNICA ===
                TIPO: FACTURA
                MRN: 26ES13YWB77MXATXKP
                NIF-CLIENTE: 75502037Y
                """;

        assertEquals(
                Map.of("TIPO", "FACTURA", "MRN", "26ES13YWB77MXATXKP", "NIF-CLIENTE", "75502037Y"),
                ParserCampos.parsear(contenido));
    }

    @Test
    void aceptaSaltosDeLineaCrlf() {
        assertEquals(
                Map.of("TIPO", "DUA", "MRN", "26ES13YWB77MXATXKP"),
                ParserCampos.parsear("TIPO: DUA\r\nMRN: 26ES13YWB77MXATXKP\r\n"));
    }

    @Test
    void ignoraLaMarcaBomDelPrincipio() {
        assertEquals(
                Map.of("TIPO", "DUA", "MRN", "26ES13YWB77MXATXKP"),
                ParserCampos.parsear("\uFEFFTIPO: DUA\nMRN: 26ES13YWB77MXATXKP\n"));
    }

    @Test
    void conservaLosDosPuntosQueHayDentroDelValor() {
        assertEquals(
                Map.of("NOTA", "RECTIFICACION: bultos corregidos"),
                ParserCampos.parsear("NOTA: RECTIFICACION: bultos corregidos\n"));
    }

    @Test
    void quitaLosEspaciosDeClaveYValor() {
        assertEquals(Map.of("CLIENTE", "Quimicas Ebro SL"), ParserCampos.parsear("  CLIENTE :   Quimicas Ebro SL  \n"));
    }

    @Test
    void conservaLosValoresVacios() {
        assertEquals(Map.of("MRN", ""), ParserCampos.parsear("MRN:\n"));
    }

    @Test
    void ignoraLasLineasSinDosPuntos() {
        assertTrue(ParserCampos.parsear("llamar al transitario el jueves\npedir el certificado\n").isEmpty());
    }

    @Test
    void devuelveUnMapaVacioSiElContenidoEstaVacio() {
        assertTrue(ParserCampos.parsear("").isEmpty());
    }
}
