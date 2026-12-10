package Datos;

import Logica.IReportable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Gestor nativo de archivos de texto UTF-8 para exportar comprobantes,
 * reportes IReportable y administrar la bitacora de eventos del sistema.
 */
public class dArchivoTexto {

    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String ARCHIVO_BITACORA = "bitacora.txt";

    private final Path rutaBitacora;

    public dArchivoTexto() {
        this(Paths.get("datos_biblioteca"));
    }

    public dArchivoTexto(Path directorioDatos) {
        Path base = directorioDatos == null ? Paths.get("datos_biblioteca") : directorioDatos;
        this.rutaBitacora = base.resolve(ARCHIVO_BITACORA);
    }

    public void exportarReportable(IReportable reportable, Path destino) {
        if (reportable == null) {
            throw new IllegalArgumentException("No hay ningún reporte o comprobante generado para exportar.");
        }
        exportarTexto(reportable.generarFormatoTexto(), destino);
    }

    public void exportarTexto(String contenido, Path destino) {
        if (destino == null) {
            throw new IllegalArgumentException("Debe indicar una ruta válida para exportar el archivo de texto.");
        }
        if (contenido == null || contenido.isBlank()) {
            throw new IllegalArgumentException("No existe contenido disponible para exportar.");
        }
        Path rutaFinal = asegurarExtensionTxt(destino);
        try {
            Path padre = rutaFinal.toAbsolutePath().getParent();
            if (padre != null) {
                Files.createDirectories(padre);
            }
            Files.writeString(rutaFinal, contenido, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "No se pudo guardar el archivo de texto en la ruta seleccionada: " + ex.getMessage(), ex);
        }
    }

    public void registrarEvento(String descripcion) {
        if (descripcion == null || descripcion.isBlank()) {
            return;
        }
        try {
            Path padre = rutaBitacora.toAbsolutePath().getParent();
            if (padre != null) {
                Files.createDirectories(padre);
            }
            String linea = "[" + LocalDateTime.now().format(FORMATO_FECHA_HORA) + "] " + descripcion.trim()
                    + System.lineSeparator();
            Files.writeString(
                    rutaBitacora,
                    linea,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // La bitacora no debe bloquear operaciones principales si el sistema restringe escritura
        }
    }

    public String leerBitacora() {
        if (!Files.exists(rutaBitacora)) {
            return "Aún no existen eventos registrados en la bitácora del sistema.";
        }
        try {
            String contenido = Files.readString(rutaBitacora, StandardCharsets.UTF_8);
            if (contenido.isBlank()) {
                return "La bitácora se encuentra vacía.";
            }
            return contenido;
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo leer la bitácora del sistema: " + ex.getMessage(), ex);
        }
    }

    private Path asegurarExtensionTxt(Path ruta) {
        String nombre = ruta.getFileName().toString();
        if (!nombre.toLowerCase().endsWith(".txt")) {
            return ruta.resolveSibling(nombre + ".txt");
        }
        return ruta;
    }
}
