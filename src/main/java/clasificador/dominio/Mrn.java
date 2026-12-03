package clasificador.dominio;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

public record Mrn(String valor) {

    private static final Pattern FORMATO = Pattern.compile("\\d{2}[A-Z]{2}[A-Z0-9]{14}");

    public Mrn {
        Objects.requireNonNull(valor, "valor");
        if (!FORMATO.matcher(valor).matches()) {
            throw new IllegalArgumentException("MRN con formato no válido: " + valor);
        }
    }

    public static Optional<Mrn> desde(String texto) {
        String normalizado = texto.strip().toUpperCase(Locale.ROOT);
        return FORMATO.matcher(normalizado).matches()
                ? Optional.of(new Mrn(normalizado))
                : Optional.empty();
    }

    public int anio() {
        return 2000 + Integer.parseInt(valor.substring(0, 2));
    }
}
