package Logica;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Multa asociada a una devolucion tardia. Agrega una estrategia ICalculoMulta
 * e implementa IReportable para emitir comprobantes en texto plano.
 */
public class Multa implements IReportable, Serializable {

    private static final long serialVersionUID = 1L;

    private int idMulta;
    private int diasRetraso;
    private double montoTotal;
    private boolean pagada;
    private ICalculoMulta estrategiaCalculo;

    private int idPrestamoReferencia;
    private String nombreSocioReferencia;
    private LocalDate fechaGeneracion;
    private LocalDate fechaPago;

    public Multa(int idMulta, int diasRetraso, ICalculoMulta estrategiaCalculo) {
        setIdMulta(idMulta);
        setDiasRetraso(diasRetraso);
        setEstrategiaCalculo(estrategiaCalculo);
        this.montoTotal = this.estrategiaCalculo.calcularMonto(this.diasRetraso);
        this.pagada = (this.montoTotal == 0.0 && this.estrategiaCalculo instanceof MultaExonerada);
        this.fechaGeneracion = LocalDate.now();
        if (this.pagada) {
            this.fechaPago = this.fechaGeneracion;
        }
    }

    public int getIdMulta() {
        return idMulta;
    }

    public final void setIdMulta(int idMulta) {
        if (idMulta < 0) {
            throw new IllegalArgumentException("El identificador de la multa no puede ser negativo.");
        }
        this.idMulta = idMulta;
    }

    public int getDiasRetraso() {
        return diasRetraso;
    }

    public final void setDiasRetraso(int diasRetraso) {
        if (diasRetraso < 0) {
            throw new IllegalArgumentException("Los días de retraso no pueden ser negativos.");
        }
        this.diasRetraso = diasRetraso;
    }

    public double getMontoTotal() {
        return montoTotal;
    }

    public void setMontoTotal(double montoTotal) {
        if (montoTotal < 0.0) {
            throw new IllegalArgumentException("El monto total de la multa no puede ser negativo.");
        }
        this.montoTotal = Math.round(montoTotal * 100.0) / 100.0;
    }

    public boolean isPagada() {
        return pagada;
    }

    public void setPagada(boolean pagada) {
        this.pagada = pagada;
    }

    public ICalculoMulta getEstrategiaCalculo() {
        return estrategiaCalculo;
    }

    public final void setEstrategiaCalculo(ICalculoMulta estrategiaCalculo) {
        if (estrategiaCalculo == null) {
            throw new IllegalArgumentException("Debe indicar una estrategia de cálculo de multa.");
        }
        this.estrategiaCalculo = estrategiaCalculo;
    }

    public int getIdPrestamoReferencia() {
        return idPrestamoReferencia;
    }

    public void setIdPrestamoReferencia(int idPrestamoReferencia) {
        this.idPrestamoReferencia = idPrestamoReferencia;
    }

    public String getNombreSocioReferencia() {
        return nombreSocioReferencia;
    }

    public void setNombreSocioReferencia(String nombreSocioReferencia) {
        this.nombreSocioReferencia = nombreSocioReferencia;
    }

    public LocalDate getFechaGeneracion() {
        return fechaGeneracion;
    }

    public void setFechaGeneracion(LocalDate fechaGeneracion) {
        this.fechaGeneracion = fechaGeneracion;
    }

    public LocalDate getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDate fechaPago) {
        this.fechaPago = fechaPago;
    }

    public String getTipoEstrategiaTexto() {
        if (estrategiaCalculo instanceof MultaExonerada) {
            return "EXONERADA";
        }
        return "ESTÁNDAR";
    }

    public String getDetalleEstrategiaTexto() {
        if (estrategiaCalculo instanceof MultaExonerada exonerada) {
            return exonerada.getMotivoJustificacion();
        }
        if (estrategiaCalculo instanceof MultaEstandar estandar) {
            return String.format("Tarifa Bs. %.2f / día", estandar.getTarifaPorDia());
        }
        return "No especificado";
    }

    public void registrarPago() {
        if (this.pagada) {
            throw new IllegalStateException("La multa #" + idMulta + " ya se encuentra pagada o exonerada.");
        }
        this.pagada = true;
        this.fechaPago = LocalDate.now();
    }

    @Override
    public String generarFormatoTexto() {
        String linea = "============================================================";
        String subLinea = "------------------------------------------------------------";
        StringBuilder sb = new StringBuilder();
        sb.append(linea).append('\n');
        sb.append("            BIBLIOTECA ESCOLAR — COMPROBANTE DE MULTA       ").append('\n');
        sb.append(linea).append('\n');
        sb.append(String.format("N° de Multa       : %d%n", idMulta));
        if (idPrestamoReferencia > 0) {
            sb.append(String.format("N° de Préstamo    : %d%n", idPrestamoReferencia));
        }
        if (nombreSocioReferencia != null && !nombreSocioReferencia.isBlank()) {
            sb.append(String.format("Socio             : %s%n", nombreSocioReferencia));
        }
        sb.append(String.format("Fecha Emisión     : %s%n", fechaGeneracion != null ? fechaGeneracion : "N/D"));
        sb.append(subLinea).append('\n');
        sb.append(String.format("Días de Retraso   : %d día(s)%n", diasRetraso));
        sb.append(String.format("Modalidad Cálculo : %s%n", getTipoEstrategiaTexto()));
        sb.append(String.format("Detalle           : %s%n", getDetalleEstrategiaTexto()));
        sb.append(String.format("Monto Total       : Bs. %.2f%n", montoTotal));
        sb.append(subLinea).append('\n');
        String estadoTexto;
        if (estrategiaCalculo instanceof MultaExonerada) {
            estadoTexto = "EXONERADA (SIN COBRO)";
        } else {
            estadoTexto = pagada ? "PAGADA" : "PENDIENTE DE PAGO";
        }
        sb.append(String.format("Estado            : %s%n", estadoTexto));
        if (pagada && fechaPago != null && !(estrategiaCalculo instanceof MultaExonerada)) {
            sb.append(String.format("Fecha de Pago     : %s%n", fechaPago));
        }
        sb.append(linea).append('\n');
        return sb.toString();
    }
}
