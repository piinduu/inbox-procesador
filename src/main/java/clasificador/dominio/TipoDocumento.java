package clasificador.dominio;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public enum TipoDocumento {
    DUA,
    FACTURA,
    PACKING,
    TRANSPORTE,
    CERTORIGEN;

    public static Optional<TipoDocumento> desde(String texto) {
        String normalizado = texto.strip().toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(tipo -> tipo.name().equals(normalizado))
                .findFirst();
    }
}
