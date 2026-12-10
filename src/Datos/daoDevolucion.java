package Datos;

import Logica.DetallePrestamo;
import Logica.Devolucion;
import Logica.Multa;
import Logica.MultaEstandar;
import Logica.MultaExonerada;
import Logica.Prestamo;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

/**
 * DAO JDBC para registrar devoluciones con transaccion completa:
 * inserta devolucion, marca prestamo DEVUELTO, repone stock e inserta multa si corresponde.
 */
public class daoDevolucion {

    public void registrarConTransaccion(Prestamo prestamo, Devolucion devolucion, Multa multa) throws SQLException {
        String sqlActualizarPrestamo = "UPDATE prestamos SET estado = 'DEVUELTO' WHERE id_prestamo = ? AND estado = 'ACTIVO'";
        String sqlInsertDevolucion = "INSERT INTO devoluciones (id_prestamo, fecha_entrega_real, observaciones) VALUES (?, ?, ?)";
        String sqlReponerStock = "UPDATE libros SET stock_disponible = stock_disponible + ? WHERE id_libro = ?";
        String sqlInsertMulta = "INSERT INTO multas (id_devolucion, dias_retraso, monto_total, pagada, "
                + "tipo_calculo, detalle_calculo, tarifa_por_dia, fecha_generacion, fecha_pago) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = dConexion.obtenerConexion()) {
            boolean autoCommitPrevio = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                // 1. Marcar prestamo como DEVUELTO (evita doble devolucion concurrente)
                try (PreparedStatement psPrestamo = conn.prepareStatement(sqlActualizarPrestamo)) {
                    psPrestamo.setInt(1, prestamo.getIdPrestamo());
                    int filas = psPrestamo.executeUpdate();
                    if (filas == 0) {
                        throw new IllegalStateException(
                                "El préstamo #" + prestamo.getIdPrestamo() + " ya fue devuelto o no existe.");
                    }
                }

                // 2. Insertar devolucion
                int idDevolucionGenerado;
                try (PreparedStatement psDev = conn.prepareStatement(sqlInsertDevolucion, Statement.RETURN_GENERATED_KEYS)) {
                    psDev.setInt(1, prestamo.getIdPrestamo());
                    psDev.setDate(2, Date.valueOf(devolucion.getFechaEntregaReal()));
                    psDev.setString(3, devolucion.getObservaciones());
                    psDev.executeUpdate();
                    try (ResultSet rs = psDev.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException("No se pudo obtener el ID de la devolución registrada.");
                        }
                        idDevolucionGenerado = rs.getInt(1);
                    }
                }
                devolucion.setIdDevolucion(idDevolucionGenerado);

                // 3. Reponer stock de todos los ejemplares devueltos
                try (PreparedStatement psStock = conn.prepareStatement(sqlReponerStock)) {
                    for (DetallePrestamo detalle : prestamo.getDetalles()) {
                        psStock.setInt(1, detalle.getCantidad());
                        psStock.setInt(2, detalle.getLibro().getIdLibro());
                        psStock.executeUpdate();
                    }
                }

                // 4. Insertar multa si corresponde
                if (multa != null) {
                    try (PreparedStatement psMulta = conn.prepareStatement(sqlInsertMulta, Statement.RETURN_GENERATED_KEYS)) {
                        psMulta.setInt(1, idDevolucionGenerado);
                        psMulta.setInt(2, multa.getDiasRetraso());
                        psMulta.setDouble(3, multa.getMontoTotal());
                        psMulta.setInt(4, multa.isPagada() ? 1 : 0);

                        if (multa.getEstrategiaCalculo() instanceof MultaExonerada exonerada) {
                            psMulta.setString(5, "EXONERADA");
                            psMulta.setString(6, exonerada.getMotivoJustificacion());
                            psMulta.setNull(7, Types.DECIMAL);
                        } else if (multa.getEstrategiaCalculo() instanceof MultaEstandar estandar) {
                            psMulta.setString(5, "ESTANDAR");
                            psMulta.setString(6, multa.getDetalleEstrategiaTexto());
                            psMulta.setDouble(7, estandar.getTarifaPorDia());
                        } else {
                            psMulta.setString(5, "ESTANDAR");
                            psMulta.setString(6, multa.getDetalleEstrategiaTexto());
                            psMulta.setNull(7, Types.DECIMAL);
                        }

                        psMulta.setDate(8, Date.valueOf(
                                multa.getFechaGeneracion() != null
                                        ? multa.getFechaGeneracion()
                                        : devolucion.getFechaEntregaReal()));
                        if (multa.getFechaPago() != null) {
                            psMulta.setDate(9, Date.valueOf(multa.getFechaPago()));
                        } else {
                            psMulta.setNull(9, Types.DATE);
                        }

                        psMulta.executeUpdate();
                        try (ResultSet rsMulta = psMulta.getGeneratedKeys()) {
                            if (rsMulta.next()) {
                                multa.setIdMulta(rsMulta.getInt(1));
                            }
                        }
                    }
                }

                conn.commit();
            } catch (SQLException | RuntimeException ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(autoCommitPrevio);
                } catch (SQLException ignored) {
                    // Restauracion segura de autoCommit
                }
            }
        }
    }
}
