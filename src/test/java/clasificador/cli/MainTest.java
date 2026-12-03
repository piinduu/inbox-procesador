package clasificador.cli;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import org.junit.jupiter.api.Test;

class MainTest {

    @Test
    void arrancaSinArgumentos() {
        assertDoesNotThrow(() -> Main.main(new String[0]));
    }
}
