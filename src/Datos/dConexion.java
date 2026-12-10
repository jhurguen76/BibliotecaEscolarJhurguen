package Datos;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Gestor de conexion JDBC a MySQL (XAMPP, puerto 3306) para la base
 * de datos db_biblioteca_escolar.
 */
public final class dConexion {

    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String URL_DEFECTO =
            "jdbc:mysql://localhost:3306/db_biblioteca_escolar"
            + "?useSSL=false&serverTimezone=America/La_Paz&allowPublicKeyRetrieval=true&characterEncoding=UTF-8";
    private static final String USUARIO_DEFECTO = "root";
    private static final String CLAVE_DEFECTO = "";

    private static String url = URL_DEFECTO;
    private static String usuario = USUARIO_DEFECTO;
    private static String clave = CLAVE_DEFECTO;

    private dConexion() {
    }

    public static void configurar(String nuevaUrl, String nuevoUsuario, String nuevaClave) {
        if (nuevaUrl != null && !nuevaUrl.isBlank()) {
            url = nuevaUrl.trim();
        }
        if (nuevoUsuario != null) {
            usuario = nuevoUsuario;
        }
        if (nuevaClave != null) {
            clave = nuevaClave;
        }
    }

    public static String getUrl() {
        return url;
    }

    public static String getUsuario() {
        return usuario;
    }

    public static Connection obtenerConexion() throws SQLException {
        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException ex) {
            throw new SQLException(
                    "No se encontró el conector JDBC de MySQL (adds/mysql-connector-j-*.jar).", ex);
        }
        return DriverManager.getConnection(url, usuario, clave);
    }

    public static boolean probarConexion() {
        try (Connection conn = obtenerConexion()) {
            return conn != null && conn.isValid(3);
        } catch (SQLException ex) {
            return false;
        }
    }

    public static String probarConexionDetalle() {
        try (Connection conn = obtenerConexion()) {
            if (conn != null && conn.isValid(3)) {
                return "Conexión exitosa a MySQL (" + conn.getMetaData().getDatabaseProductName()
                        + " " + conn.getMetaData().getDatabaseProductVersion()
                        + ") — Base: db_biblioteca_escolar.";
            }
            return "No se pudo validar la conexión con MySQL.";
        } catch (SQLException ex) {
            return "Sin conexión a MySQL (XAMPP puerto 3306): " + ex.getMessage();
        }
    }
}
