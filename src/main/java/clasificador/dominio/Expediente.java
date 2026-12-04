package clasificador.dominio;

import java.util.List;

public record Expediente(Nif nif, String cliente, Mrn mrn, List<Documento> documentos) {

    private static final List<TipoDocumento> OBLIGATORIOS =
            List.of(TipoDocumento.DUA, TipoDocumento.FACTURA, TipoDocumento.PACKING);

    public Expediente {
        documentos = List.copyOf(documentos);
    }

    public List<TipoDocumento> faltan() {
        List<TipoDocumento> presentes = documentos.stream().map(Documento::tipo).toList();
        return OBLIGATORIOS.stream()
                .filter(tipo -> !presentes.contains(tipo))
                .toList();
    }

    public boolean completo() {
        return faltan().isEmpty();
    }
}
