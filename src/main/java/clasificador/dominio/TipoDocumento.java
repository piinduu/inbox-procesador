package clasificador.dominio;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

public enum TipoDocumento {
    DUA,
    FACTURA,
    PACKING,
    TRANSPORTE,
    CERTORIGEN;

    private static final Map<String, TipoDocumento> ALIAS = Map.of(
            "CMR", TRANSPORTE,
            "B/L", TRANSPORTE,
            "AWB", TRANSPORTE);

    public static Optional<TipoDocumento> desde(String texto) {
        return Arrays.stream(values())
                .filter(tipo -> tipo.name().equals(texto))
                .findFirst()
                .or(() -> Optional.ofNullable(ALIAS.get(texto)));
    }
}
