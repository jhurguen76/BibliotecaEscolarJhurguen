package Logica;

import java.io.Serializable;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Entidad que representa un titulo bibliografico disponible en el catalogo escolar.
 */
public class Libro implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final Pattern PATRON_AUTOR = Pattern.compile("^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+([\\s.,'&/()\\-]+[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+)*\\.?$");
    private static final Pattern PATRON_CATEGORIA = Pattern.compile("^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+([\\s.,&/()\\-]+[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+)*\\.?$");

    private int idLibro;
    private String isbn;
    private String titulo;
    private String autor;
    private String categoria;
    private int stockDisponible;
    private boolean activo;

    public Libro(int idLibro, String isbn, String titulo, String autor, String categoria, int stockDisponible) {
        setIdLibro(idLibro);
        setIsbn(isbn);
        setTitulo(titulo);
        setAutor(autor);
        setCategoria(categoria);
        setStockDisponible(stockDisponible);
        this.activo = true;
    }

    public int getIdLibro() {
        return idLibro;
    }

    public final void setIdLibro(int idLibro) {
        if (idLibro < 0) {
            throw new IllegalArgumentException("El identificador del libro no puede ser negativo.");
        }
        this.idLibro = idLibro;
    }

    public String getIsbn() {
        return isbn;
    }

    public final void setIsbn(String isbn) {
        if (isbn == null || isbn.trim().isEmpty()) {
            throw new IllegalArgumentException("El código ISBN es obligatorio.");
        }
        String limpio = isbn.trim().toUpperCase();
        String compacto = limpio.replace("-", "").replace(" ", "");
        boolean isbn10 = compacto.matches("^[0-9]{9}[0-9X]$");
        boolean isbn13 = compacto.matches("^[0-9]{13}$");
        if (!isbn10 && !isbn13) {
            throw new IllegalArgumentException(
                    "El ISBN no tiene un formato válido (ISBN-10 o ISBN-13, ej. 978-99905-1-001-2).");
        }
        this.isbn = limpio;
    }

    public String getTitulo() {
        return titulo;
    }

    public final void setTitulo(String titulo) {
        if (titulo == null || titulo.trim().isEmpty()) {
            throw new IllegalArgumentException("El título del libro es obligatorio.");
        }
        String limpio = titulo.trim().replaceAll("\\s+", " ");
        if (limpio.length() < 2 || limpio.length() > 140) {
            throw new IllegalArgumentException("El título debe tener entre 2 y 140 caracteres.");
        }
        this.titulo = limpio;
    }

    public String getAutor() {
        return autor;
    }

    public final void setAutor(String autor) {
        if (autor == null || autor.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del autor es obligatorio.");
        }
        String limpio = autor.trim().replaceAll("\\s+", " ");
        if (limpio.length() < 3 || limpio.length() > 100) {
            throw new IllegalArgumentException("El nombre del autor debe tener entre 3 y 100 caracteres.");
        }
        if (!PATRON_AUTOR.matcher(limpio).matches()) {
            throw new IllegalArgumentException(
                    "El nombre del autor solo puede contener letras, acentos, ñ, espacios y signos de nombre (sin números).");
        }
        this.autor = limpio;
    }

    public String getCategoria() {
        return categoria;
    }

    public final void setCategoria(String categoria) {
        if (categoria == null || categoria.trim().isEmpty()) {
            throw new IllegalArgumentException("La categoría es obligatoria.");
        }
        String limpio = categoria.trim().replaceAll("\\s+", " ");
        if (limpio.length() < 2 || limpio.length() > 60) {
            throw new IllegalArgumentException("La categoría debe tener entre 2 y 60 caracteres.");
        }
        if (!PATRON_CATEGORIA.matcher(limpio).matches()) {
            throw new IllegalArgumentException(
                    "La categoría solo debe contener letras, acentos y espacios (sin números).");
        }
        this.categoria = limpio;
    }

    public int getStockDisponible() {
        return stockDisponible;
    }

    public final void setStockDisponible(int stockDisponible) {
        if (stockDisponible < 0) {
            throw new IllegalArgumentException("El stock disponible no puede ser negativo.");
        }
        if (stockDisponible > 10000) {
            throw new IllegalArgumentException("El stock disponible no puede superar 10,000 ejemplares.");
        }
        this.stockDisponible = stockDisponible;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public boolean verificarDisponibilidad() {
        return activo && stockDisponible > 0;
    }

    public void actualizarStock(int cantidad) {
        int nuevoStock = this.stockDisponible + cantidad;
        if (nuevoStock < 0) {
            throw new IllegalStateException(
                    "Stock insuficiente para \"" + titulo + "\". Disponible: " + stockDisponible + ".");
        }
        this.stockDisponible = nuevoStock;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Libro otro)) {
            return false;
        }
        if (this.idLibro > 0 && otro.idLibro > 0) {
            return this.idLibro == otro.idLibro;
        }
        return Objects.equals(this.isbn, otro.isbn);
    }

    @Override
    public int hashCode() {
        return idLibro > 0 ? Integer.hashCode(idLibro) : Objects.hash(isbn);
    }

    @Override
    public String toString() {
        return titulo + " — " + autor + " (Disp.: " + stockDisponible + ")";
    }
}
