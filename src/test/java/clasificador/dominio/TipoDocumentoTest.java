package clasificador.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class TipoDocumentoTest {

    @ParameterizedTest
    @EnumSource(TipoDocumento.class)
    void reconoceCadaTipoAdmitido(TipoDocumento tipo) {
        assertEquals(Optional.of(tipo), TipoDocumento.desde(tipo.name()));
    }

    @Test
    void normalizaMayusculasYEspacios() {
        assertEquals(Optional.of(TipoDocumento.FACTURA), TipoDocumento.desde(" factura "));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "PACKINGLIST", "CMR", "FRA", "CERTIFICADO ORIGEN"})
    void rechazaTiposNoAdmitidosSinAdivinar(String texto) {
        assertTrue(TipoDocumento.desde(texto).isEmpty());
    }
}
