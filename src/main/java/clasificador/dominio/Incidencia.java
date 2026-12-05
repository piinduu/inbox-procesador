package clasificador.dominio;

import java.util.Optional;

public record Incidencia(String fichero, Decision decision, String motivo, Optional<Mrn> mrn,
        Optional<TipoDocumento> tipo) implements Resultado {

    public Incidencia(String fichero, Decision decision, String motivo) {
        this(fichero, decision, motivo, Optional.empty(), Optional.empty());
    }

    public static Incidencia de(Documento documento, Decision decision, String motivo) {
        return new Incidencia(documento.fichero(), decision, motivo, Optional.of(documento.mrn()),
                Optional.of(documento.tipo()));
    }
}
