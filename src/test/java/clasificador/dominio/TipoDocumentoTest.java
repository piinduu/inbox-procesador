package clasificador.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class TipoDocumentoTest {

    @ParameterizedTest
    @EnumSource(TipoDocumento.class)
    void reconoceCadaTipoAdmitido(TipoDocumento tipo) {
        assertEquals(Optional.of(tipo), TipoDocumento.desde(tipo.name()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"CMR", "B/L", "AWB"})
    void reconoceLosAliasDeTransporte(String texto) {
        assertEquals(Optional.of(TipoDocumento.TRANSPORTE), TipoDocumento.desde(texto));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "factura", " FACTURA ", "PACKINGLIST", "FRA", "PLIST", "CERTIFICADO ORIGEN"})
    void rechazaTiposNoAdmitidosSinAdivinar(String texto) {
        assertTrue(TipoDocumento.desde(texto).isEmpty());
    }
}
