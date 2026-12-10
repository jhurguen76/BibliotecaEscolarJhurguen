package Logica;

/**
 * Contrato para entidades o reportes capaces de generar una representacion
 * legible en texto plano UTF-8 para visualizacion o exportacion.
 */
public interface IReportable {

    String generarFormatoTexto();
}
