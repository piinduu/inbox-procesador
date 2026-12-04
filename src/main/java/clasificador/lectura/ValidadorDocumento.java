package clasificador.lectura;

import clasificador.dominio.Decision;
import clasificador.dominio.Documento;
import clasificador.dominio.Incidencia;
import clasificador.dominio.Mrn;
import clasificador.dominio.Nif;
import clasificador.dominio.Resultado;
import clasificador.dominio.TipoDocumento;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class ValidadorDocumento {

    private static final List<String> OBLIGATORIOS = List.of("TIPO", "MRN", "FECHA", "NIF-CLIENTE", "CLIENTE");

    private ValidadorDocumento() {
    }

    public static Resultado validar(String fichero, String contenido) {
        Map<String, String> campos = ParserCampos.parsear(contenido);

        List<String> ausentes = OBLIGATORIOS.stream()
                .filter(clave -> campos.getOrDefault(clave, "").isEmpty())
                .toList();
        if (!ausentes.isEmpty()) {
            return new Incidencia(fichero, Decision.DESCARTADO,
                    "faltan campos obligatorios: " + String.join(", ", ausentes));
        }

        String textoTipo = campos.get("TIPO").toUpperCase(Locale.ROOT);
        Optional<TipoDocumento> tipo = TipoDocumento.desde(textoTipo);
        if (tipo.isEmpty()) {
            return revision(fichero, "tipo no admitido: " + textoTipo);
        }

        String textoMrn = campos.get("MRN").toUpperCase(Locale.ROOT);
        Optional<Mrn> mrn = Mrn.desde(textoMrn);
        if (mrn.isEmpty()) {
            return revision(fichero, "MRN con formato no válido: " + textoMrn);
        }

        String textoNif = campos.get("NIF-CLIENTE").toUpperCase(Locale.ROOT);
        if (!Nif.tieneFormatoValido(textoNif)) {
            return revision(fichero, "NIF con formato no válido: " + textoNif);
        }
        if (!Nif.tieneLetraValida(textoNif)) {
            return revision(fichero, "NIF con letra de control incorrecta: " + textoNif);
        }

        LocalDate fecha;
        try {
            fecha = LocalDate.parse(campos.get("FECHA"));
        } catch (DateTimeParseException e) {
            return revision(fichero, "fecha no válida: " + campos.get("FECHA"));
        }

        return new Documento(fichero, tipo.get(), mrn.get(), new Nif(textoNif), campos.get("CLIENTE"), fecha,
                campos.getOrDefault("NOTA", ""), contenido);
    }

    private static Incidencia revision(String fichero, String motivo) {
        return new Incidencia(fichero, Decision.REVISION_MANUAL, motivo);
    }
}
