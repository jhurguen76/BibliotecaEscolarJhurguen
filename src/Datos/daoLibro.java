package Datos;

import Logica.Libro;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO JDBC para la gestion de libros en MySQL (con baja logica).
 */
public class daoLibro {

    public List<Libro> listarActivos() throws SQLException {
        String sql = "SELECT id_libro, isbn, titulo, autor, categoria, stock_disponible, activo "
                + "FROM libros WHERE activo = 1 ORDER BY id_libro ASC";
        List<Libro> lista = new ArrayList<>();
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapearLibro(rs));
            }
        }
        return lista;
    }

    public List<Libro> listarDisponibles() throws SQLException {
        String sql = "SELECT id_libro, isbn, titulo, autor, categoria, stock_disponible, activo "
                + "FROM libros WHERE activo = 1 AND stock_disponible > 0 ORDER BY titulo ASC";
        List<Libro> lista = new ArrayList<>();
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapearLibro(rs));
            }
        }
        return lista;
    }

    public Libro buscarPorId(int idLibro) throws SQLException {
        String sql = "SELECT id_libro, isbn, titulo, autor, categoria, stock_disponible, activo "
                + "FROM libros WHERE id_libro = ?";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idLibro);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearLibro(rs);
                }
            }
        }
        return null;
    }

    public List<Libro> buscarPorTitulo(String titulo) throws SQLException {
        return buscarPorColumna("titulo", titulo);
    }

    public List<Libro> buscarPorAutor(String autor) throws SQLException {
        return buscarPorColumna("autor", autor);
    }

    public List<Libro> buscarPorCategoria(String categoria) throws SQLException {
        return buscarPorColumna("categoria", categoria);
    }

    private List<Libro> buscarPorColumna(String columna, String texto) throws SQLException {
        String sql = "SELECT id_libro, isbn, titulo, autor, categoria, stock_disponible, activo "
                + "FROM libros WHERE activo = 1 AND LOWER(" + columna + ") LIKE ? ORDER BY id_libro ASC";
        List<Libro> lista = new ArrayList<>();
        String filtro = "%" + (texto == null ? "" : texto.trim().toLowerCase()) + "%";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, filtro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearLibro(rs));
                }
            }
        }
        return lista;
    }

    public boolean existeIsbn(String isbn, int idExcluir) throws SQLException {
        String sql = "SELECT COUNT(*) FROM libros "
                + "WHERE REPLACE(REPLACE(UPPER(isbn), '-', ''), ' ', '') = ? AND id_libro <> ?";
        String compacto = isbn.replace("-", "").replace(" ", "").toUpperCase();
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, compacto);
            ps.setInt(2, idExcluir);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public int insertar(Libro libro) throws SQLException {
        String sql = "INSERT INTO libros (isbn, titulo, autor, categoria, stock_disponible, activo) "
                + "VALUES (?, ?, ?, ?, ?, 1)";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, libro.getIsbn());
            ps.setString(2, libro.getTitulo());
            ps.setString(3, libro.getAutor());
            ps.setString(4, libro.getCategoria());
            ps.setInt(5, libro.getStockDisponible());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int idGenerado = rs.getInt(1);
                    libro.setIdLibro(idGenerado);
                    return idGenerado;
                }
            }
        }
        throw new SQLException("No se pudo obtener el ID generado para el nuevo libro.");
    }

    public void actualizar(Libro libro) throws SQLException {
        String sql = "UPDATE libros SET isbn = ?, titulo = ?, autor = ?, categoria = ?, stock_disponible = ? "
                + "WHERE id_libro = ? AND activo = 1";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, libro.getIsbn());
            ps.setString(2, libro.getTitulo());
            ps.setString(3, libro.getAutor());
            ps.setString(4, libro.getCategoria());
            ps.setInt(5, libro.getStockDisponible());
            ps.setInt(6, libro.getIdLibro());
            int filas = ps.executeUpdate();
            if (filas == 0) {
                throw new SQLException("No se encontró el libro activo #" + libro.getIdLibro() + " para actualizar.");
            }
        }
    }

    public boolean estaEnPrestamoActivo(int idLibro) throws SQLException {
        String sql = "SELECT COUNT(*) FROM detalle_prestamo dp "
                + "INNER JOIN prestamos p ON dp.id_prestamo = p.id_prestamo "
                + "WHERE dp.id_libro = ? AND p.estado = 'ACTIVO'";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idLibro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public void darDeBajaLogica(int idLibro) throws SQLException {
        String sql = "UPDATE libros SET activo = 0 WHERE id_libro = ? AND activo = 1";
        try (Connection conn = dConexion.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idLibro);
            int filas = ps.executeUpdate();
            if (filas == 0) {
                throw new SQLException("No se encontró el libro activo #" + idLibro + " para dar de baja.");
            }
        }
    }

    public static Libro mapearLibro(ResultSet rs) throws SQLException {
        Libro libro = new Libro(
                rs.getInt("id_libro"),
                rs.getString("isbn"),
                rs.getString("titulo"),
                rs.getString("autor"),
                rs.getString("categoria"),
                rs.getInt("stock_disponible"));
        libro.setActivo(rs.getInt("activo") == 1);
        return libro;
    }
}
