package clasificador.lectura;

import java.util.HashMap;
import java.util.Map;

public final class ParserCampos {

    private ParserCampos() {
    }

    public static Map<String, String> parsear(String contenido) {
        Map<String, String> campos = new HashMap<>();
        contenido.lines()
                .filter(linea -> !linea.startsWith("==="))
                .filter(linea -> linea.contains(":"))
                .forEach(linea -> {
                    int separador = linea.indexOf(':');
                    campos.put(linea.substring(0, separador).strip(), linea.substring(separador + 1).strip());
                });
        return campos;
    }
}
