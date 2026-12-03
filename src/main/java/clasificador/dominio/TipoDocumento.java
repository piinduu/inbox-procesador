package clasificador.dominio;

import java.util.Arrays;
import java.util.Optional;

public enum TipoDocumento {
    DUA,
    FACTURA,
    PACKING,
    TRANSPORTE,
    CERTORIGEN;

    public static Optional<TipoDocumento> desde(String texto) {
        return Arrays.stream(values())
                .filter(tipo -> tipo.name().equals(texto))
                .findFirst();
    }
}
