package clasificador.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MrnTest {

    @Test
    void aceptaMrnConFormatoValido() {
        assertEquals(Optional.of(new Mrn("26ES0ZW5Y7YWB6HHBX")), Mrn.desde("26ES0ZW5Y7YWB6HHBX"));
    }

    @Test
    void normalizaMayusculasYEspacios() {
        assertEquals(Optional.of(new Mrn("26ES0ZW5Y7YWB6HHBX")), Mrn.desde(" 26es0zw5y7ywb6hhbx "));
    }

    @ParameterizedTest(name = "{1}: \"{0}\"")
    @CsvSource({
            "26ESA70XSGJHX8HA9WZ, 19 caracteres",
            "26ESDX26CENWCZ1R5, 17 caracteres",
            "26ESHGDB-XVL72JJAP, con guion",
            "A6ES0ZW5Y7YWB6HHBX, año sin dos dígitos",
            "26120ZW5Y7YWB6HHBX, país sin dos letras",
            "'', vacío"
    })
    void rechazaMrnConFormatoNoValido(String texto, String motivo) {
        assertTrue(Mrn.desde(texto).isEmpty());
    }

    @Test
    void noPermiteConstruirUnMrnNoValido() {
        assertThrows(IllegalArgumentException.class, () -> new Mrn("26ESDX26CENWCZ1R5"));
    }

    @Test
    void obtieneElAnioDeSusDosPrimerosDigitos() {
        assertEquals(2026, new Mrn("26ES0ZW5Y7YWB6HHBX").anio());
    }
}
