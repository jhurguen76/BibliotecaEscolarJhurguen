# Sistema de Gestión de Biblioteca Escolar

Proyecto individual desarrollado en **Java 21**, **MySQL (JDBC)** y **Java Swing puro** bajo arquitectura estricta de 3 capas.

- **Autor:** Chanez Aranibar Jhurguen Carlos
- **Materia:** Programación II — Universidad Católica Boliviana (UCB)
- **Gestión:** 2026

---

## Estructura del proyecto

```text
ProyectoBiblioteca_Jhurguen/
├── .classpath
├── .gitignore
├── .project
├── .vscode/
│   ├── launch.json
│   └── settings.json
├── README.md
├── adds/
│   ├── README.txt
│   └── mysql-connector-j-8.4.0.jar
├── sql/
│   └── db_biblioteca_escolar.sql
└── src/
    ├── Datos/          # Conexión JDBC MySQL, DAOs transaccionales, exportación TXT y respaldo .dat
    ├── Logica/         # 14 clases e interfaces exactas del diagrama UML + fachada SistemaBiblioteca
    └── Presentacion/   # Interfaces gráficas en Java Swing puro (sin imports de Datos ni java.sql)
```

---

## Requisitos previos

1. **JDK 21** instalado.
2. **XAMPP** (servicio **MySQL** activo en el puerto `3306`, usuario `root`, clave vacía `""`).
3. Conector JDBC en `adds/mysql-connector-j-8.4.0.jar` (ya incluido).

---

## 1. Crear la base de datos en MySQL (XAMPP)

### Opción A — Desde phpMyAdmin
1. Inicia **Apache** y **MySQL** desde el panel de control de XAMPP.
2. Abre `http://localhost/phpmyadmin`.
3. Ingresa a la pestaña **Importar**, selecciona `sql/db_biblioteca_escolar.sql` y ejecuta la importación.

### Opción B — Desde PowerShell (CLI de MySQL en XAMPP)
```powershell
Get-Content -Raw -Encoding UTF8 "sql\db_biblioteca_escolar.sql" | & "C:\xampp\mysql\bin\mysql.exe" --default-character-set=utf8mb4 -u root
```

El script crea la base `db_biblioteca_escolar` (`utf8mb4` / `InnoDB`), las 6 tablas normalizadas (`libros`, `socios`, `prestamos`, `detalle_prestamo`, `devoluciones`, `multas`) e inserta datos de prueba realistas (12 libros, 4 estudiantes, 2 docentes y 5 préstamos en distintos estados).

---

## 2. Compilar y ejecutar desde PowerShell (VS Code)

```powershell
$archivos = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac --release 21 -encoding UTF-8 -cp "adds\mysql-connector-j-8.4.0.jar" -d bin $archivos
java -cp "bin;adds\mysql-connector-j-8.4.0.jar" Presentacion.pInicio
```

También puede abrirse y ejecutarse directamente desde **VS Code** (`F5` con `.vscode/launch.json`) o importarse como proyecto Java existente en **Eclipse**.
