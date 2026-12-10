package Datos;

import Logica.ICalculoMulta;
import Logica.Multa;
import Logica.MultaEstandar;
import Logica.MultaExonerada;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO JDBC para la consulta y gestion de pagos de multas en MySQL.
 */
public class daoMulta {

    private static final String SELECT_MULTAS =
            "SELECT m.id_multa, m.id_devolucion, m.dias_retraso, m.monto_total, m.pagada, "
            + "m.tipo_calculo, m.detalle_calculo, m.tarifa_por_dia, m.fecha_generacion, m.fecha_pago, "
            + "p.id_prestamo, s.nombre_completo "
            + "FROM multas m "
            + "INNER JOIN devoluciones d ON m.id_devolucion = d.id_devolucion "
            + "INNER JOIN prestamos p ON d.id_prestamo = p.id_prestamo "
            + "INNER JOIN socios s ON p.id_socio = s.id_socio ";

    public List<Multa> listarTodas() throws SQLException {
        String sql = SELECT_MULTAS + "ORDER BY m.id_multa DESC";
        List<Multa> lista = new ArrayList<>();
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapearMulta(rs));
            }
        }
        return lista;
    }

    public Multa buscarPorId(int idMulta) throws SQLException {
        String sql = SELECT_MULTAS + "WHERE m.id_multa = ?";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMulta);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearMulta(rs);
                }
            }
        }
        return null;
    }

    public boolean tieneMultasPendientesSocio(int idSocio) throws SQLException {
        String sql = "SELECT COUNT(*) FROM multas m "
                + "INNER JOIN devoluciones d ON m.id_devolucion = d.id_devolucion "
                + "INNER JOIN prestamos p ON d.id_prestamo = p.id_prestamo "
                + "WHERE p.id_socio = ? AND m.pagada = 0";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSocio);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public void registrarPago(int idMulta, LocalDate fechaPago) throws SQLException {
        String sql = "UPDATE multas SET pagada = 1, fecha_pago = ? WHERE id_multa = ? AND pagada = 0";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fechaPago));
            ps.setInt(2, idMulta);
            int filas = ps.executeUpdate();
            if (filas == 0) {
                throw new SQLException("La multa #" + idMulta + " no existe o ya fue pagada.");
            }
        }
    }

    public static Multa mapearMulta(ResultSet rs) throws SQLException {
        int idMulta = rs.getInt("id_multa");
        int diasRetraso = rs.getInt("dias_retraso");
        double montoTotal = rs.getDouble("monto_total");
        boolean pagada = rs.getInt("pagada") == 1;
        String tipoCalculo = rs.getString("tipo_calculo");
        String detalleCalculo = rs.getString("detalle_calculo");
        double tarifa = rs.getDouble("tarifa_por_dia");
        boolean tarifaNull = rs.wasNull();

        ICalculoMulta estrategia;
        if ("EXONERADA".equalsIgnoreCase(tipoCalculo)) {
            String motivo = (detalleCalculo == null || detalleCalculo.trim().length() < 5)
                    ? "Exoneración autorizada"
                    : detalleCalculo;
            estrategia = new MultaExonerada(motivo);
        } else {
            double tarifaValida = (!tarifaNull && tarifa > 0.0)
                    ? tarifa
                    : (diasRetraso > 0 && montoTotal > 0.0 ? montoTotal / diasRetraso : 2.50);
            estrategia = new MultaEstandar(tarifaValida);
        }

        Multa multa = new Multa(idMulta, diasRetraso, estrategia);
        multa.setMontoTotal(montoTotal);
        multa.setPagada(pagada);
        multa.setIdPrestamoReferencia(rs.getInt("id_prestamo"));
        multa.setNombreSocioReferencia(rs.getString("nombre_completo"));

        Date fechaGen = rs.getDate("fecha_generacion");
        if (fechaGen != null) {
            multa.setFechaGeneracion(fechaGen.toLocalDate());
        }
        Date fechaPag = rs.getDate("fecha_pago");
        multa.setFechaPago(fechaPag != null ? fechaPag.toLocalDate() : null);
        return multa;
    }
}
