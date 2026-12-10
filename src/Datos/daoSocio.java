package Datos;

import Logica.Docente;
import Logica.Estudiante;
import Logica.Socio;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO JDBC para la gestion de socios (Estudiantes y Docentes) en MySQL.
 */
public class daoSocio {

    private static final String COLUMNAS_SOCIO =
            "id_socio, ci, nombre_completo, telefono, estado_activo, tipo_socio, "
            + "rude, curso, paralelo, item, especialidad";

    public List<Socio> listarTodos() throws SQLException {
        String sql = "SELECT " + COLUMNAS_SOCIO + " FROM socios ORDER BY id_socio ASC";
        List<Socio> lista = new ArrayList<>();
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapearSocio(rs));
            }
        }
        return lista;
    }

    public List<Socio> listarActivos() throws SQLException {
        String sql = "SELECT " + COLUMNAS_SOCIO + " FROM socios WHERE estado_activo = 1 ORDER BY nombre_completo ASC";
        List<Socio> lista = new ArrayList<>();
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapearSocio(rs));
            }
        }
        return lista;
    }

    public Socio buscarPorId(int idSocio) throws SQLException {
        String sql = "SELECT " + COLUMNAS_SOCIO + " FROM socios WHERE id_socio = ?";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSocio);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearSocio(rs);
                }
            }
        }
        return null;
    }

    public List<Socio> buscarPorTexto(String texto) throws SQLException {
        String sql = "SELECT " + COLUMNAS_SOCIO + " FROM socios "
                + "WHERE LOWER(nombre_completo) LIKE ? OR LOWER(ci) LIKE ? "
                + "OR LOWER(tipo_socio) LIKE ? OR LOWER(COALESCE(rude, '')) LIKE ? "
                + "OR LOWER(COALESCE(item, '')) LIKE ? OR LOWER(COALESCE(especialidad, '')) LIKE ? "
                + "ORDER BY id_socio ASC";
        String filtro = "%" + (texto == null ? "" : texto.trim().toLowerCase()) + "%";
        List<Socio> lista = new ArrayList<>();
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 1; i <= 6; i++) {
                ps.setString(i, filtro);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearSocio(rs));
                }
            }
        }
        return lista;
    }

    public boolean existeCi(String ci, int idExcluir) throws SQLException {
        String sql = "SELECT COUNT(*) FROM socios WHERE UPPER(ci) = UPPER(?) AND id_socio <> ?";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ci);
            ps.setInt(2, idExcluir);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public boolean existeRude(String rude, int idExcluir) throws SQLException {
        String sql = "SELECT COUNT(*) FROM socios WHERE UPPER(rude) = UPPER(?) AND id_socio <> ?";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rude);
            ps.setInt(2, idExcluir);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public boolean existeItem(String item, int idExcluir) throws SQLException {
        String sql = "SELECT COUNT(*) FROM socios WHERE UPPER(item) = UPPER(?) AND id_socio <> ?";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, item);
            ps.setInt(2, idExcluir);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public int insertar(Socio socio) throws SQLException {
        String sql = "INSERT INTO socios (ci, nombre_completo, telefono, estado_activo, tipo_socio, "
                + "rude, curso, paralelo, item, especialidad) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, socio.getCi());
            ps.setString(2, socio.getNombreCompleto());
            ps.setString(3, socio.getTelefono());
            ps.setInt(4, socio.isEstadoActivo() ? 1 : 0);
            ps.setString(5, socio.getTipoSocio());
            if (socio instanceof Estudiante est) {
                ps.setString(6, est.getRude());
                ps.setString(7, est.getCurso());
                ps.setString(8, est.getParalelo());
                ps.setNull(9, Types.VARCHAR);
                ps.setNull(10, Types.VARCHAR);
            } else if (socio instanceof Docente doc) {
                ps.setNull(6, Types.VARCHAR);
                ps.setNull(7, Types.VARCHAR);
                ps.setNull(8, Types.VARCHAR);
                ps.setString(9, doc.getItem());
                ps.setString(10, doc.getEspecialidad());
            } else {
                throw new SQLException("Tipo de socio no soportado: " + socio.getClass().getName());
            }
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int idGenerado = rs.getInt(1);
                    socio.setIdSocio(idGenerado);
                    return idGenerado;
                }
            }
        }
        throw new SQLException("No se pudo obtener el ID generado para el nuevo socio.");
    }

    public void actualizar(Socio socio) throws SQLException {
        String sql = "UPDATE socios SET ci = ?, nombre_completo = ?, telefono = ?, "
                + "rude = ?, curso = ?, paralelo = ?, item = ?, especialidad = ? "
                + "WHERE id_socio = ?";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, socio.getCi());
            ps.setString(2, socio.getNombreCompleto());
            ps.setString(3, socio.getTelefono());
            if (socio instanceof Estudiante est) {
                ps.setString(4, est.getRude());
                ps.setString(5, est.getCurso());
                ps.setString(6, est.getParalelo());
                ps.setNull(7, Types.VARCHAR);
                ps.setNull(8, Types.VARCHAR);
            } else if (socio instanceof Docente doc) {
                ps.setNull(4, Types.VARCHAR);
                ps.setNull(5, Types.VARCHAR);
                ps.setNull(6, Types.VARCHAR);
                ps.setString(7, doc.getItem());
                ps.setString(8, doc.getEspecialidad());
            } else {
                throw new SQLException("Tipo de socio no soportado.");
            }
            ps.setInt(9, socio.getIdSocio());
            int filas = ps.executeUpdate();
            if (filas == 0) {
                throw new SQLException("No se encontró el socio #" + socio.getIdSocio() + " para actualizar.");
            }
        }
    }

    public void cambiarEstado(int idSocio, boolean activo) throws SQLException {
        String sql = "UPDATE socios SET estado_activo = ? WHERE id_socio = ?";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activo ? 1 : 0);
            ps.setInt(2, idSocio);
            int filas = ps.executeUpdate();
            if (filas == 0) {
                throw new SQLException("No se encontró el socio #" + idSocio + ".");
            }
        }
    }

    public boolean tieneHistorialPrestamos(int idSocio) throws SQLException {
        String sql = "SELECT COUNT(*) FROM prestamos WHERE id_socio = ?";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSocio);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public void eliminar(int idSocio) throws SQLException {
        String sql = "DELETE FROM socios WHERE id_socio = ?";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSocio);
            int filas = ps.executeUpdate();
            if (filas == 0) {
                throw new SQLException("No se encontró el socio #" + idSocio + " para eliminar.");
            }
        }
    }

    public static Socio mapearSocio(ResultSet rs) throws SQLException {
        int id = rs.getInt("id_socio");
        String ci = rs.getString("ci");
        String nombre = rs.getString("nombre_completo");
        String telefono = rs.getString("telefono");
        boolean activo = rs.getInt("estado_activo") == 1;
        String tipo = rs.getString("tipo_socio");

        if ("DOCENTE".equalsIgnoreCase(tipo)) {
            return new Docente(id, ci, nombre, telefono, activo,
                    rs.getString("item"), rs.getString("especialidad"));
        }
        return new Estudiante(id, ci, nombre, telefono, activo,
                rs.getString("rude"), rs.getString("curso"), rs.getString("paralelo"));
    }
}
