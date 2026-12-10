package Logica;

import java.io.Serializable;

/**
 * Estrategia de multa estandar basada en una tarifa fija por dia de retraso.
 */
public class MultaEstandar implements ICalculoMulta, Serializable {

    private static final long serialVersionUID = 1L;

    private double tarifaPorDia;

    public MultaEstandar() {
        this.tarifaPorDia = 2.50;
    }

    public MultaEstandar(double tarifaPorDia) {
        setTarifaPorDia(tarifaPorDia);
    }

    public double getTarifaPorDia() {
        return tarifaPorDia;
    }

    public final void setTarifaPorDia(double tarifaPorDia) {
        if (Double.isNaN(tarifaPorDia) || Double.isInfinite(tarifaPorDia) || tarifaPorDia <= 0.0) {
            throw new IllegalArgumentException("La tarifa por día debe ser un número mayor a 0.");
        }
        if (tarifaPorDia > 1000.0) {
            throw new IllegalArgumentException("La tarifa por día no puede exceder Bs. 1000.00.");
        }
        this.tarifaPorDia = Math.round(tarifaPorDia * 100.0) / 100.0;
    }

    @Override
    public double calcularMonto(int diasRetraso) {
        if (diasRetraso <= 0) {
            return 0.0;
        }
        return Math.round(diasRetraso * tarifaPorDia * 100.0) / 100.0;
    }

    @Override
    public String toString() {
        return String.format("Multa Estándar (Bs. %.2f / día)", tarifaPorDia);
    }
}
