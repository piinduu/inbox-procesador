# Clasificador documental

CLI que procesa los documentos aduaneros de `inbox/`, los clasifica por cliente y expediente (MRN), los archiva y genera un informe con el estado de cada expediente y sus incidencias.

## Requisitos

- Java 21.
- No hace falta tener Maven instalado: el proyecto incluye Maven Wrapper (`mvnw`).

## Ejecución

```bash
./mvnw package
java -jar target/clasificador.jar
```

En Windows (PowerShell o cmd), usa `.\mvnw.cmd` en lugar de `./mvnw`.

## Tests

```bash
./mvnw verify
```
