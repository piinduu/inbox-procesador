package clasificador.dominio;

public record Incidencia(String fichero, Decision decision, String motivo) implements Resultado {
}
