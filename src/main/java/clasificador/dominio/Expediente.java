package clasificador.dominio;

import java.util.List;

public record Expediente(Nif nif, String cliente, Mrn mrn, List<Documento> documentos) {
}
