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

- Se clasifica por el contenido, porque los nombres de fichero usan alias y a veces mienten.
- Un fichero sin ningún campo obligatorio no es un documento y se descarta.
- Un documento con datos que faltan o no son válidos va a revisión manual: tipo desconocido,
  MRN mal formado, NIF no válido, fecha inexistente o algún campo vacío.
- CMR, B/L y AWB se archivan como TRANSPORTE, porque el enunciado los define así.
- El cliente se identifica por su NIF, que es único; el nombre solo se muestra en el informe.
- Si los NIF de un expediente no coinciden, manda el del DUA, porque el MRN es su declaración.
- Sin un DUA que sirva de referencia y con NIF distintos, todo el expediente va a revisión.
- Un expediente está completo con DUA, FACTURA y PACKING, como pide el enunciado.
- Un documento obligatorio que está en revisión sale como ausente "(en revisión)",
  para que no se pida al cliente algo que ya se tiene.
- Las copias idénticas se descartan y una rectificación sustituye a su original.
- Dos versiones distintas sin una rectificación clara van a revisión, para no elegir al azar.
- Una fecha de un año distinto al del MRN se archiva con aviso, porque puede ser legítima
  (una factura de diciembre para un DUA de enero).
- Cada incidencia acaba en *Archivado*, *Revisión manual* o *Descartado*; el inbox no se toca.
- La salida se genera en `salida.tmp` y la anterior solo se borra si la creó el clasificador,
  para no perder la salida si algo falla ni borrar carpetas ajenas.
- El resultado es idéntico en cualquier sistema y en cada ejecución: orden fijo,
  UTF-8, saltos de línea `\n` y sin fechas de ejecución.
- Las reglas no tocan el disco, así que se prueban sin ficheros.
- Sin más dependencias que JUnit, porque la librería estándar basta para leer y copiar texto.

## Suposiciones y límites

- Solo se admiten NIF con formato DNI, como en los datos de ejemplo.
- No se valida el dígito de control del MRN, porque los datos de ejemplo no lo cumplen.
- Se detectan fechas inexistentes o de otro año, pero no una fecha posible y equivocada.
- Una copia solo es idéntica si coincide byte a byte: con otros saltos de línea va a revisión.
- Las subcarpetas del inbox no se recorren y no se admiten dos ejecuciones a la vez.
