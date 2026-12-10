package Logica;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Prestamo realizado a un Socio. Compone sus DetallePrestamo y su Devolucion.
 */
public class Prestamo implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String ESTADO_ACTIVO = "ACTIVO";
    public static final String ESTADO_DEVUELTO = "DEVUELTO";

    private int idPrestamo;
    private LocalDate fechaPrestamo;
    private LocalDate fechaDevolucionPrevista;
    private String estado;
    private Socio socio;
    private List<DetallePrestamo> detalles;
    private Devolucion devolucion;

    public Prestamo(int idPrestamo, LocalDate fechaPrestamo, LocalDate fechaDevolucionPrevista, Socio socio) {
        setIdPrestamo(idPrestamo);
        setFechaPrestamo(fechaPrestamo);
        setFechaDevolucionPrevista(fechaDevolucionPrevista);
        setSocio(socio);
        this.estado = ESTADO_ACTIVO;
        this.detalles = new ArrayList<>();
    }

    public int getIdPrestamo() {
        return idPrestamo;
    }

    public final void setIdPrestamo(int idPrestamo) {
        if (idPrestamo < 0) {
            throw new IllegalArgumentException("El identificador del préstamo no puede ser negativo.");
        }
        this.idPrestamo = idPrestamo;
    }

    public LocalDate getFechaPrestamo() {
        return fechaPrestamo;
    }

    public final void setFechaPrestamo(LocalDate fechaPrestamo) {
        if (fechaPrestamo == null) {
            throw new IllegalArgumentException("La fecha de préstamo es obligatoria.");
        }
        this.fechaPrestamo = fechaPrestamo;
    }

    public LocalDate getFechaDevolucionPrevista() {
        return fechaDevolucionPrevista;
    }

    public final void setFechaDevolucionPrevista(LocalDate fechaDevolucionPrevista) {
        if (fechaDevolucionPrevista == null) {
            throw new IllegalArgumentException("La fecha de devolución prevista es obligatoria.");
        }
        if (this.fechaPrestamo != null && fechaDevolucionPrevista.isBefore(this.fechaPrestamo)) {
            throw new IllegalArgumentException(
                    "La fecha de devolución prevista no puede ser anterior a la fecha del préstamo.");
        }
        this.fechaDevolucionPrevista = fechaDevolucionPrevista;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        if (!ESTADO_ACTIVO.equals(estado) && !ESTADO_DEVUELTO.equals(estado)) {
            throw new IllegalArgumentException("Estado de préstamo no válido. Use ACTIVO o DEVUELTO.");
        }
        this.estado = estado;
    }

    public Socio getSocio() {
        return socio;
    }

    public final void setSocio(Socio socio) {
        if (socio == null) {
            throw new IllegalArgumentException("Debe seleccionar un socio válido para el préstamo.");
        }
        this.socio = socio;
    }

    public List<DetallePrestamo> getDetalles() {
        return Collections.unmodifiableList(detalles);
    }

    public List<DetallePrestamo> getDetallesModificables() {
        return detalles;
    }

    public Devolucion getDevolucion() {
        return devolucion;
    }

    public void setDevolucion(Devolucion devolucion) {
        this.devolucion = devolucion;
    }

    public void agregarDetalle(DetallePrestamo detalle) {
        if (detalle == null || detalle.getLibro() == null) {
            throw new IllegalArgumentException("El detalle del préstamo y su libro son obligatorios.");
        }
        if (!detalle.validarCantidad()) {
            throw new IllegalArgumentException(
                    "Stock insuficiente o cantidad inválida para el libro \"" + detalle.getLibro().getTitulo()
                            + "\" (disponibles: " + detalle.getLibro().getStockDisponible() + ").");
        }
        for (DetallePrestamo existente : detalles) {
            if (existente.getLibro().equals(detalle.getLibro())) {
                int nuevaCantidad = existente.getCantidad() + detalle.getCantidad();
                if (nuevaCantidad > detalle.getLibro().getStockDisponible()) {
                    throw new IllegalArgumentException(
                            "La cantidad acumulada (" + nuevaCantidad + ") para \"" + detalle.getLibro().getTitulo()
                                    + "\" supera el stock disponible (" + detalle.getLibro().getStockDisponible() + ").");
                }
                existente.setCantidad(nuevaCantidad);
                return;
            }
        }
        detalles.add(detalle);
    }

    public Devolucion registrarDevolucion(LocalDate fechaReal) {
        if (ESTADO_DEVUELTO.equals(this.estado)) {
            throw new IllegalStateException("El préstamo #" + idPrestamo + " ya fue devuelto anteriormente.");
        }
        if (fechaReal == null) {
            throw new IllegalArgumentException("La fecha real de devolución es obligatoria.");
        }
        if (fechaReal.isBefore(this.fechaPrestamo)) {
            throw new IllegalArgumentException(
                    "La fecha real de devolución (" + fechaReal + ") no puede ser anterior a la fecha del préstamo ("
                            + this.fechaPrestamo + ").");
        }
        Devolucion nuevaDevolucion = new Devolucion(0, fechaReal, "");
        nuevaDevolucion.calcularDiasRetraso(this.fechaDevolucionPrevista);
        this.devolucion = nuevaDevolucion;
        this.estado = ESTADO_DEVUELTO;
        return nuevaDevolucion;
    }

    public int getTotalEjemplares() {
        int total = 0;
        for (DetallePrestamo d : detalles) {
            total += d.getCantidad();
        }
        return total;
    }

    public boolean estaVencido(LocalDate fechaReferencia) {
        if (!ESTADO_ACTIVO.equals(this.estado) || fechaReferencia == null) {
            return false;
        }
        return fechaReferencia.isAfter(this.fechaDevolucionPrevista);
    }

    public int calcularDiasRetrasoActual(LocalDate fechaReferencia) {
        if (!estaVencido(fechaReferencia)) {
            return 0;
        }
        return (int) ChronoUnit.DAYS.between(this.fechaDevolucionPrevista, fechaReferencia);
    }

    public String generarComprobanteTexto() {
        String linea = "==================================================================";
        String subLinea = "------------------------------------------------------------------";
        StringBuilder sb = new StringBuilder();
        sb.append(linea).append('\n');
        sb.append("              BIBLIOTECA ESCOLAR — COMPROBANTE DE PRÉSTAMO        ").append('\n');
        sb.append(linea).append('\n');
        sb.append(String.format("N° de Préstamo          : %d%n", idPrestamo));
        sb.append(String.format("Estado                  : %s%n", estado));
        sb.append(String.format("Fecha de Préstamo       : %s%n", fechaPrestamo));
        sb.append(String.format("Devolución Prevista     : %s%n", fechaDevolucionPrevista));
        sb.append(subLinea).append('\n');
        sb.append(String.format("Socio                   : %s (%s)%n", socio.getNombreCompleto(), socio.getTipoSocio()));
        sb.append(String.format("CI                      : %s%n", socio.getCi()));
        sb.append(String.format("Detalle Socio           : %s%n", socio.getDetalleEspecifico()));
        sb.append(subLinea).append('\n');
        sb.append(String.format("%-18s %-36s %8s%n", "ISBN", "TÍTULO", "CANT."));
        sb.append(subLinea).append('\n');
        for (DetallePrestamo d : detalles) {
            String tituloCorto = d.getLibro().getTitulo();
            if (tituloCorto.length() > 35) {
                tituloCorto = tituloCorto.substring(0, 32) + "...";
            }
            sb.append(String.format("%-18s %-36s %8d%n", d.getLibro().getIsbn(), tituloCorto, d.getCantidad()));
        }
        sb.append(subLinea).append('\n');
        sb.append(String.format("Total de Ejemplares     : %d%n", getTotalEjemplares()));
        if (devolucion != null) {
            sb.append(subLinea).append('\n');
            sb.append(String.format("Fecha Entrega Real      : %s%n", devolucion.getFechaEntregaReal()));
            sb.append(String.format("Días de Retraso         : %d%n", devolucion.getDiasRetrasoCalculado()));
            if (!devolucion.getObservaciones().isEmpty()) {
                sb.append(String.format("Observaciones           : %s%n", devolucion.getObservaciones()));
            }
            if (devolucion.getMulta() != null) {
                sb.append(String.format("Multa Asociada          : #%d — Bs. %.2f (%s)%n",
                        devolucion.getMulta().getIdMulta(),
                        devolucion.getMulta().getMontoTotal(),
                        devolucion.getMulta().isPagada() ? "PAGADA/EXONERADA" : "PENDIENTE"));
            }
        }
        sb.append(linea).append('\n');
        return sb.toString();
    }
}
