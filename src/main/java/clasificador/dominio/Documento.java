package clasificador.dominio;

import java.time.LocalDate;

public record Documento(
        String fichero,
        TipoDocumento tipo,
        Mrn mrn,
        Nif nif,
        String cliente,
        LocalDate fecha,
        String nota,
        String contenido) implements Resultado {
}
