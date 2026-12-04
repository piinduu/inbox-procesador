package clasificador.dominio;

public sealed interface Resultado permits Documento, Incidencia {

    String fichero();
}
