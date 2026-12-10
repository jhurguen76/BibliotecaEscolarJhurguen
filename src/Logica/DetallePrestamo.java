package Logica;

import java.io.Serializable;

/**
 * Detalle individual de un prestamo que agrega un Libro y su cantidad solicitada.
 */
public class DetallePrestamo implements Serializable {

    private static final long serialVersionUID = 1L;

    private int idDetalle;
    private int cantidad;
    private Libro libro;

    public DetallePrestamo(int idDetalle, Libro libro, int cantidad) {
        setIdDetalle(idDetalle);
        setLibro(libro);
        setCantidad(cantidad);
    }

    public DetallePrestamo(Libro libro, int cantidad) {
        this(0, libro, cantidad);
    }

    public int getIdDetalle() {
        return idDetalle;
    }

    public final void setIdDetalle(int idDetalle) {
        if (idDetalle < 0) {
            throw new IllegalArgumentException("El identificador del detalle no puede ser negativo.");
        }
        this.idDetalle = idDetalle;
    }

    public int getCantidad() {
        return cantidad;
    }

    public final void setCantidad(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad de ejemplares debe ser mayor a cero.");
        }
        this.cantidad = cantidad;
    }

    public Libro getLibro() {
        return libro;
    }

    public final void setLibro(Libro libro) {
        if (libro == null) {
            throw new IllegalArgumentException("Debe seleccionar un libro válido para el detalle del préstamo.");
        }
        this.libro = libro;
    }

    public boolean validarCantidad() {
        return libro != null
                && cantidad > 0
                && libro.verificarDisponibilidad()
                && cantidad <= libro.getStockDisponible();
    }

    @Override
    public String toString() {
        String nombreLibro = libro != null ? libro.getTitulo() : "Sin libro";
        return nombreLibro + " x" + cantidad;
    }
}
