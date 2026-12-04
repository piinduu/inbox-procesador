package clasificador.dominio;

import java.util.Objects;
import java.util.regex.Pattern;

public record Nif(String valor) {

    private static final Pattern FORMATO = Pattern.compile("\\d{8}[A-Z]");
    private static final String LETRAS = "TRWAGMYFPDXBNJZSQVHLCKE";

    public Nif {
        Objects.requireNonNull(valor, "valor");
        if (!tieneLetraValida(valor)) {
            throw new IllegalArgumentException("NIF no válido: " + valor);
        }
    }

    public static boolean tieneFormatoValido(String nif) {
        return FORMATO.matcher(nif).matches();
    }

    public static boolean tieneLetraValida(String nif) {
        return tieneFormatoValido(nif)
                && nif.charAt(8) == LETRAS.charAt(Integer.parseInt(nif.substring(0, 8)) % 23);
    }
}
