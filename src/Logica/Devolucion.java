package Logica;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Registro de devolucion de un prestamo. Compone opcionalmente una Multa.
 */
public class Devolucion implements Serializable {

    private static final long serialVersionUID = 1L;

    private int idDevolucion;
    private LocalDate fechaEntregaReal;
    private String observaciones;
    private Multa multa;
    private int diasRetrasoCalculado;

    public Devolucion(int idDevolucion, LocalDate fechaEntregaReal, String observaciones) {
        setIdDevolucion(idDevolucion);
        setFechaEntregaReal(fechaEntregaReal);
        setObservaciones(observaciones);
    }

    public Devolucion(LocalDate fechaEntregaReal, String observaciones) {
        this(0, fechaEntregaReal, observaciones);
    }

    public int getIdDevolucion() {
        return idDevolucion;
    }

    public final void setIdDevolucion(int idDevolucion) {
        if (idDevolucion < 0) {
            throw new IllegalArgumentException("El identificador de devolución no puede ser negativo.");
        }
        this.idDevolucion = idDevolucion;
    }

    public LocalDate getFechaEntregaReal() {
        return fechaEntregaReal;
    }

    public final void setFechaEntregaReal(LocalDate fechaEntregaReal) {
        if (fechaEntregaReal == null) {
            throw new IllegalArgumentException("La fecha real de entrega es obligatoria.");
        }
        this.fechaEntregaReal = fechaEntregaReal;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public final void setObservaciones(String observaciones) {
        String limpio = observaciones == null ? "" : observaciones.trim();
        if (limpio.length() > 300) {
            throw new IllegalArgumentException("Las observaciones no pueden exceder 300 caracteres.");
        }
        this.observaciones = limpio;
    }

    public Multa getMulta() {
        return multa;
    }

    public void setMulta(Multa multa) {
        this.multa = multa;
    }

    public int getDiasRetrasoCalculado() {
        return diasRetrasoCalculado;
    }

    public void setDiasRetrasoCalculado(int diasRetrasoCalculado) {
        if (diasRetrasoCalculado < 0) {
            throw new IllegalArgumentException("Los días de retraso no pueden ser negativos.");
        }
        this.diasRetrasoCalculado = diasRetrasoCalculado;
    }

    public int calcularDiasRetraso(LocalDate fechaPrevista) {
        if (fechaPrevista == null) {
            throw new IllegalArgumentException("La fecha de devolución prevista no puede ser nula.");
        }
        if (fechaEntregaReal == null) {
            throw new IllegalStateException("No se ha establecido la fecha de entrega real.");
        }
        long diferencia = ChronoUnit.DAYS.between(fechaPrevista, fechaEntregaReal);
        this.diasRetrasoCalculado = (int) Math.max(0L, diferencia);
        return this.diasRetrasoCalculado;
    }

    public Multa generarMulta(ICalculoMulta estrategia) {
        if (estrategia == null) {
            throw new IllegalArgumentException("Debe proporcionar una estrategia de cálculo de multa.");
        }
        if (diasRetrasoCalculado <= 0) {
            this.multa = null;
            return null;
        }
        this.multa = new Multa(0, diasRetrasoCalculado, estrategia);
        return this.multa;
    }
}
