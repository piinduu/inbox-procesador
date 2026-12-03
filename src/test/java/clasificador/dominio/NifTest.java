package clasificador.dominio;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class NifTest {

    @ParameterizedTest
    @ValueSource(strings = {"75502037Y", "50693756P", "55464039E", "20989659C"})
    void aceptaNifConFormatoYLetraValidos(String nif) {
        assertTrue(Nif.tieneFormatoValido(nif));
        assertTrue(Nif.tieneLetraValida(nif));
        assertDoesNotThrow(() -> new Nif(nif));
    }

    @ParameterizedTest
    @ValueSource(strings = {"55464039R", "20989659W", "75502037D"})
    void detectaLetraIncorrectaConFormatoValido(String nif) {
        assertTrue(Nif.tieneFormatoValido(nif));
        assertFalse(Nif.tieneLetraValida(nif));
    }

    @ParameterizedTest(name = "{1}: \"{0}\"")
    @CsvSource({
            "7550203Y, 7 dígitos",
            "755020370Y, 9 dígitos",
            "75502037, sin letra",
            "X5502037Y, NIE",
            "B75502037, CIF",
            "75502037-Y, con guion",
            "75502037y, letra en minúscula",
            "'', vacío"
    })
    void rechazaNifConFormatoNoValido(String nif, String motivo) {
        assertFalse(Nif.tieneFormatoValido(nif));
        assertFalse(Nif.tieneLetraValida(nif));
    }

    @Test
    void noPermiteConstruirUnNifConLetraIncorrecta() {
        assertThrows(IllegalArgumentException.class, () -> new Nif("75502037D"));
    }

    @Test
    void noPermiteConstruirUnNifConFormatoNoValido() {
        assertThrows(IllegalArgumentException.class, () -> new Nif("7550203Y"));
    }
}
