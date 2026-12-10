package Logica;

import java.io.Serializable;

/**
 * Estrategia polimorfica para el calculo del monto de una multa por retraso.
 */
public interface ICalculoMulta extends Serializable {

    double calcularMonto(int diasRetraso);
}
