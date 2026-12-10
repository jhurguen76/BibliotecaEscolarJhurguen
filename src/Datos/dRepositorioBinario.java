package Datos;

import Logica.Libro;
import Logica.Prestamo;
import Logica.Socio;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Utilidad nativa para generar y leer respaldos binarios manuales (.dat)
 * desde el modulo de Reportes. La persistencia principal reside en MySQL.
 */
public class dRepositorioBinario {

    /**
     * Contenedor serializable utilizado para respaldos completos en un unico archivo .dat.
     */
    public static class DatosRespaldo implements Serializable {
        private static final long serialVersionUID = 1L;

        private final String fechaRespaldo;
        private final ArrayList<Libro> libros;
        private final ArrayList<Socio> socios;
        private final ArrayList<Prestamo> prestamos;

        public DatosRespaldo(List<Libro> libros, List<Socio> socios, List<Prestamo> prestamos) {
            this.fechaRespaldo = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            this.libros = new ArrayList<>(libros);
            this.socios = new ArrayList<>(socios);
            this.prestamos = new ArrayList<>(prestamos);
        }

        public String getFechaRespaldo() {
            return fechaRespaldo;
        }

        public List<Libro> getLibros() {
            return libros;
        }

        public List<Socio> getSocios() {
            return socios;
        }

        public List<Prestamo> getPrestamos() {
            return prestamos;
        }
    }

    public void guardarRespaldoCompleto(Path destino, List<Libro> libros, List<Socio> socios, List<Prestamo> prestamos) {
        if (destino == null) {
            throw new IllegalArgumentException("Debe seleccionar una ruta válida para el archivo de respaldo (.dat).");
        }
        Path rutaNormalizada = asegurarExtensionDat(destino);
        Path padre = rutaNormalizada.toAbsolutePath().getParent();
        if (padre != null) {
            try {
                Files.createDirectories(padre);
            } catch (IOException ex) {
                throw new IllegalStateException(
                        "No se pudo crear la carpeta destino del respaldo: " + ex.getMessage(), ex);
            }
        }
        DatosRespaldo respaldo = new DatosRespaldo(libros, socios, prestamos);
        escribirObjetoSeguro(rutaNormalizada, respaldo);
    }

    public DatosRespaldo leerRespaldoCompleto(Path origen) {
        if (origen == null || !Files.exists(origen)) {
            throw new IllegalArgumentException("El archivo de respaldo seleccionado no existe.");
        }
        try (ObjectInputStream ois = new ObjectInputStream(new BufferedInputStream(Files.newInputStream(origen)))) {
            Object obj = ois.readObject();
            if (obj instanceof DatosRespaldo respaldo) {
                return respaldo;
            }
            throw new IllegalStateException(
                    "El archivo seleccionado no corresponde a un respaldo válido del Sistema de Biblioteca Escolar.");
        } catch (IOException | ClassNotFoundException ex) {
            throw new IllegalStateException(
                    "No se pudo leer el archivo de respaldo (.dat). Puede estar dañado o tener un formato incompatible.", ex);
        }
    }

    private void escribirObjetoSeguro(Path destino, Object objeto) {
        Path temporal = destino.resolveSibling(destino.getFileName().toString() + ".tmp");
        try {
            try (ObjectOutputStream oos = new ObjectOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(temporal)))) {
                oos.writeObject(objeto);
                oos.flush();
            }
            Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            try {
                Files.deleteIfExists(temporal);
            } catch (IOException ignored) {
                // Limpieza silenciosa de archivo temporal
            }
            throw new IllegalStateException(
                    "Error al guardar el respaldo en " + destino.getFileName() + ": " + ex.getMessage(), ex);
        }
    }

    private Path asegurarExtensionDat(Path ruta) {
        String nombre = ruta.getFileName().toString();
        if (!nombre.toLowerCase().endsWith(".dat")) {
            return ruta.resolveSibling(nombre + ".dat");
        }
        return ruta;
    }
}
