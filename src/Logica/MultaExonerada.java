package Logica;

import java.io.Serializable;

/**
 * Estrategia de multa exonerada con justificacion documentada.
 */
public class MultaExonerada implements ICalculoMulta, Serializable {

    private static final long serialVersionUID = 1L;

    private String motivoJustificacion;

    public MultaExonerada(String motivoJustificacion) {
        setMotivoJustificacion(motivoJustificacion);
    }

    public String getMotivoJustificacion() {
        return motivoJustificacion;
    }

    public final void setMotivoJustificacion(String motivoJustificacion) {
        if (motivoJustificacion == null || motivoJustificacion.trim().isEmpty()) {
            throw new IllegalArgumentException("Debe especificar el motivo de justificación para exonerar la multa.");
        }
        String limpio = motivoJustificacion.trim();
        if (limpio.length() < 5 || limpio.length() > 200) {
            throw new IllegalArgumentException("El motivo de justificación debe tener entre 5 y 200 caracteres.");
        }
        this.motivoJustificacion = limpio;
    }

    @Override
    public double calcularMonto(int diasRetraso) {
        return 0.0;
    }

    @Override
    public String toString() {
        return "Multa Exonerada (" + motivoJustificacion + ")";
    }
}
