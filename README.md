# Clasificador documental

CLI que lee los documentos aduaneros de `inbox/` sin modificarlo, los archiva por cliente
y expediente (MRN) y genera un informe con el estado de cada expediente y las incidencias.

## Requisitos

- JDK 21 (se comprueba con `java -version`). Si no está instalado:
  - Windows: `winget install EclipseAdoptium.Temurin.21.JDK`
  - macOS: `brew install --cask temurin@21`
  - Ubuntu/Debian: `sudo apt install openjdk-21-jdk`
- Nada más: `mvnw` descarga Maven y JUnit la primera vez, y el jar no tiene dependencias.

## Ejecución

Linux y macOS:

```bash
./mvnw package
java -jar target/clasificador.jar
```

Windows (PowerShell):

```powershell
.\mvnw.cmd package
java -jar target\clasificador.jar
```

Opciones: `--inbox <dir>` (por defecto `inbox/`) y `--salida <dir>` (por defecto `salida/`).

Códigos de salida: `0` si termina (aunque haya incidencias), `1` si hay un error de uso
y `2` si hay un error de E/S.

## Tests

```bash
./mvnw verify
```

En Windows, `.\mvnw.cmd verify`. Hay tests unitarios, tests de disco con `@TempDir` y un
test de integración que compara la salida del `inbox/` real con la `salida/` versionada.
La CI los ejecuta en Ubuntu y Windows.

## Salida

```
salida/
├── informe.md
└── archivo/
    └── <NIF>/
        └── <MRN>/
            ├── DUA.txt
            ├── FACTURA.txt
            └── ...
```

Informe generado con el `inbox/` de este repositorio: [salida/informe.md](salida/informe.md).

## Decisiones

- Se clasifica por el contenido, porque los nombres de fichero no son fiables.
- Un fichero sin los campos obligatorios no es un documento y se descarta.
- Van a revisión manual: tipo desconocido, MRN mal formado, NIF no válido y fecha inexistente.
- El cliente se identifica por su NIF; el nombre solo se muestra en el informe.
- Si los NIF de un expediente no coinciden, manda el del DUA.
- Un expediente está completo con DUA, FACTURA y PACKING.
- Las copias idénticas se descartan y una rectificación sustituye a su original.
- Dos versiones distintas de un documento sin una rectificación clara van a revisión manual.
- Una fecha de un año distinto al del MRN se archiva con un aviso.
- Cada incidencia acaba en *Archivado*, *Revisión manual* o *Descartado*.
- La salida se regenera entera y solo se borra si la creó el clasificador.
- El resultado es idéntico en cualquier sistema y en cada ejecución.
- Las reglas no tocan el disco, así que se prueban sin ficheros.
- Sin más dependencias que JUnit.

## Suposiciones y límites

- Solo se admiten NIF con formato DNI, como en los datos de ejemplo.
- No se valida el dígito de control del MRN.
- Se detectan fechas inexistentes o de otro año, pero no una fecha posible y equivocada.
- Las subcarpetas del inbox no se recorren: se reportan como descartadas.
- No se admiten dos ejecuciones a la vez.
