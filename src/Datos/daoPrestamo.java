package Datos;

import Logica.DetallePrestamo;
import Logica.Devolucion;
import Logica.Libro;
import Logica.Multa;
import Logica.Prestamo;
import Logica.Socio;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO JDBC para la gestion de prestamos y sus detalles con soporte transaccional.
 */
public class daoPrestamo {

    private static final String SELECT_PRESTAMOS =
            "SELECT p.id_prestamo, p.fecha_prestamo, p.fecha_devolucion_prevista, p.estado, "
            + "s.id_socio, s.ci, s.nombre_completo, s.telefono, s.estado_activo, s.tipo_socio, "
            + "s.rude, s.curso, s.paralelo, s.item, s.especialidad "
            + "FROM prestamos p "
            + "INNER JOIN socios s ON p.id_socio = s.id_socio ";

    public int registrarConTransaccion(Prestamo prestamo) throws SQLException {
        String sqlStock = "SELECT stock_disponible, titulo FROM libros WHERE id_libro = ? AND activo = 1 FOR UPDATE";
        String sqlPrestamo = "INSERT INTO prestamos (id_socio, fecha_prestamo, fecha_devolucion_prevista, estado) "
                + "VALUES (?, ?, ?, 'ACTIVO')";
        String sqlDetalle = "INSERT INTO detalle_prestamo (id_prestamo, id_libro, cantidad) VALUES (?, ?, ?)";
        String sqlDescontar = "UPDATE libros SET stock_disponible = stock_disponible - ? WHERE id_libro = ?";

        try (Connection conn = dConexion.obtenerConexion()) {
            boolean autoCommitPrevio = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                // 1. Verificar stock real con bloqueo de fila
                for (DetallePrestamo detalle : prestamo.getDetalles()) {
                    try (PreparedStatement psStock = conn.prepareStatement(sqlStock)) {
                        psStock.setInt(1, detalle.getLibro().getIdLibro());
                        try (ResultSet rs = psStock.executeQuery()) {
                            if (!rs.next()) {
                                throw new IllegalStateException(
                                        "El libro \"" + detalle.getLibro().getTitulo()
                                                + "\" ya no se encuentra activo en el catálogo.");
                            }
                            int stockReal = rs.getInt("stock_disponible");
                            if (detalle.getCantidad() > stockReal) {
                                throw new IllegalStateException(
                                        "Stock insuficiente para \"" + rs.getString("titulo")
                                                + "\". Disponible en BD: " + stockReal + ".");
                            }
                        }
                    }
                }

                // 2. Insertar cabecera de prestamo
                int idPrestamoGenerado;
                try (PreparedStatement psPrestamo = conn.prepareStatement(sqlPrestamo, Statement.RETURN_GENERATED_KEYS)) {
                    psPrestamo.setInt(1, prestamo.getSocio().getIdSocio());
                    psPrestamo.setDate(2, Date.valueOf(prestamo.getFechaPrestamo()));
                    psPrestamo.setDate(3, Date.valueOf(prestamo.getFechaDevolucionPrevista()));
                    psPrestamo.executeUpdate();
                    try (ResultSet rs = psPrestamo.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException("No se pudo obtener el ID del préstamo registrado.");
                        }
                        idPrestamoGenerado = rs.getInt(1);
                    }
                }
                prestamo.setIdPrestamo(idPrestamoGenerado);
                prestamo.setEstado(Prestamo.ESTADO_ACTIVO);

                // 3. Insertar detalles y descontar stock
                try (PreparedStatement psDetalle = conn.prepareStatement(sqlDetalle, Statement.RETURN_GENERATED_KEYS);
                     PreparedStatement psDescontar = conn.prepareStatement(sqlDescontar)) {
                    for (DetallePrestamo detalle : prestamo.getDetallesModificables()) {
                        psDetalle.setInt(1, idPrestamoGenerado);
                        psDetalle.setInt(2, detalle.getLibro().getIdLibro());
                        psDetalle.setInt(3, detalle.getCantidad());
                        psDetalle.executeUpdate();
                        try (ResultSet rsDet = psDetalle.getGeneratedKeys()) {
                            if (rsDet.next()) {
                                detalle.setIdDetalle(rsDet.getInt(1));
                            }
                        }

                        psDescontar.setInt(1, detalle.getCantidad());
                        psDescontar.setInt(2, detalle.getLibro().getIdLibro());
                        psDescontar.executeUpdate();
                    }
                }

                conn.commit();
                return idPrestamoGenerado;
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

    public List<Prestamo> listarTodos() throws SQLException {
        return consultarPrestamos(SELECT_PRESTAMOS + "ORDER BY p.id_prestamo DESC", null);
    }

    public List<Prestamo> listarActivos() throws SQLException {
        return consultarPrestamos(
                SELECT_PRESTAMOS + "WHERE p.estado = 'ACTIVO' ORDER BY p.fecha_devolucion_prevista ASC", null);
    }

    public Prestamo buscarPorId(int idPrestamo) throws SQLException {
        List<Prestamo> lista = consultarPrestamos(SELECT_PRESTAMOS + "WHERE p.id_prestamo = ?", idPrestamo);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public int contarActivosPorSocio(int idSocio) throws SQLException {
        String sql = "SELECT COUNT(*) FROM prestamos WHERE id_socio = ? AND estado = 'ACTIVO'";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSocio);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private List<Prestamo> consultarPrestamos(String sql, Integer idPrestamoFiltro) throws SQLException {
        List<Prestamo> prestamos = new ArrayList<>();
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (idPrestamoFiltro != null) {
                ps.setInt(1, idPrestamoFiltro);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Socio socio = daoSocio.mapearSocio(rs);
                    LocalDate fechaPrestamo = rs.getDate("fecha_prestamo").toLocalDate();
                    LocalDate fechaPrevista = rs.getDate("fecha_devolucion_prevista").toLocalDate();
                    Prestamo prestamo = new Prestamo(
                            rs.getInt("id_prestamo"),
                            fechaPrestamo,
                            fechaPrevista,
                            socio);
                    prestamo.setEstado(rs.getString("estado"));
                    prestamos.add(prestamo);
                }
            }

            for (Prestamo prestamo : prestamos) {
                cargarDetalles(conn, prestamo);
                cargarDevolucionYMulta(conn, prestamo);
            }
        }
        return prestamos;
    }

    private void cargarDetalles(Connection conn, Prestamo prestamo) throws SQLException {
        String sql = "SELECT dp.id_detalle, dp.cantidad, "
                + "l.id_libro, l.isbn, l.titulo, l.autor, l.categoria, l.stock_disponible, l.activo "
                + "FROM detalle_prestamo dp "
                + "INNER JOIN libros l ON dp.id_libro = l.id_libro "
                + "WHERE dp.id_prestamo = ? ORDER BY dp.id_detalle ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, prestamo.getIdPrestamo());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Libro libro = daoLibro.mapearLibro(rs);
                    DetallePrestamo detalle = new DetallePrestamo(
                            rs.getInt("id_detalle"),
                            libro,
                            rs.getInt("cantidad"));
                    prestamo.getDetallesModificables().add(detalle);
                }
            }
        }
    }

    private void cargarDevolucionYMulta(Connection conn, Prestamo prestamo) throws SQLException {
        String sql = "SELECT d.id_devolucion, d.fecha_entrega_real, d.observaciones, "
                + "m.id_multa, m.dias_retraso, m.monto_total, m.pagada, m.tipo_calculo, "
                + "m.detalle_calculo, m.tarifa_por_dia, m.fecha_generacion, m.fecha_pago, "
                + "p.id_prestamo, s.nombre_completo "
                + "FROM devoluciones d "
                + "INNER JOIN prestamos p ON d.id_prestamo = p.id_prestamo "
                + "INNER JOIN socios s ON p.id_socio = s.id_socio "
                + "LEFT JOIN multas m ON d.id_devolucion = m.id_devolucion "
                + "WHERE d.id_prestamo = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, prestamo.getIdPrestamo());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    LocalDate fechaEntrega = rs.getDate("fecha_entrega_real").toLocalDate();
                    Devolucion devolucion = new Devolucion(
                            rs.getInt("id_devolucion"),
                            fechaEntrega,
                            rs.getString("observaciones"));
                    long dias = ChronoUnit.DAYS.between(prestamo.getFechaDevolucionPrevista(), fechaEntrega);
                    devolucion.setDiasRetrasoCalculado((int) Math.max(0L, dias));

                    int idMulta = rs.getInt("id_multa");
                    if (!rs.wasNull() && idMulta > 0) {
                        Multa multa = daoMulta.mapearMulta(rs);
                        devolucion.setMulta(multa);
                    }
                    prestamo.setDevolucion(devolucion);
                }
            }
        }
    }
}
