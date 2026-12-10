package Presentacion;

import Logica.SistemaBiblioteca;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Ventana principal del Sistema de Gestion de Biblioteca Escolar.
 * Administra la navegacion lateral mediante CardLayout, el indicador visual
 * de conexion MySQL y una unica instancia de la fachada SistemaBiblioteca.
 */
public final class pInicio extends JFrame {

    private static final long serialVersionUID = 1L;

    private static final String MOD_DASHBOARD = "DASHBOARD";
    private static final String MOD_LIBROS = "LIBROS";
    private static final String MOD_SOCIOS = "SOCIOS";
    private static final String MOD_PRESTAMOS = "PRESTAMOS";
    private static final String MOD_DEVOLUCIONES = "DEVOLUCIONES";
    private static final String MOD_REPORTES = "REPORTES";

    private final transient SistemaBiblioteca sistema;

    private CardLayout cardLayout;
    private JPanel panelContenido;
    private JLabel lblTituloModulo;
    private JLabel lblEstadoMySQL;

    private pDashboard panelDashboard;
    private pLibros panelLibros;
    private pSocios panelSocios;
    private pPrestamos panelPrestamos;
    private pDevolucionesMultas panelDevoluciones;
    private pReportes panelReportes;

    private final transient Map<String, JButton> botonesMenu = new LinkedHashMap<>();
    private String moduloActivo = MOD_DASHBOARD;

    public pInicio() {
        this.sistema = new SistemaBiblioteca();
        inicializarVentana();
        inicializarInterfaz();
        actualizarIndicadorMySQL(sistema.probarConexionBD());

        if (sistema.getAdvertenciaInicio() != null) {
            SwingUtilities.invokeLater(() -> pUtil.mostrarAdvertencia(this, sistema.getAdvertenciaInicio()));
        } else {
            seleccionarModulo(MOD_DASHBOARD, "Panel de Inicio");
        }
    }

    private void inicializarVentana() {
        setTitle("Sistema de Gestión de Biblioteca Escolar");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 740));
        setPreferredSize(new Dimension(1260, 780));
        getContentPane().setBackground(pUtil.COLOR_FONDO);
        setLayout(new BorderLayout());
    }

    private void inicializarInterfaz() {
        // Barra lateral izquierda (carbon calido #24201C)
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(pUtil.COLOR_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(245, 760));
        sidebar.setBorder(BorderFactory.createEmptyBorder(22, 16, 18, 16));

        JPanel marca = new JPanel();
        marca.setLayout(new BoxLayout(marca, BoxLayout.Y_AXIS));
        marca.setOpaque(false);
        marca.setBorder(BorderFactory.createEmptyBorder(0, 6, 22, 6));

        JLabel lblMarca = new JLabel("Biblioteca Escolar");
        lblMarca.setFont(new Font("Segoe UI", Font.BOLD, 19));
        lblMarca.setForeground(pUtil.COLOR_TEXTO_SIDEBAR);

        JLabel lblSubmarca = new JLabel("Gestión Bibliotecaria");
        lblSubmarca.setFont(pUtil.FUENTE_PEQUENA);
        lblSubmarca.setForeground(new Color(186, 210, 238));

        marca.add(lblMarca);
        marca.add(Box.createVerticalStrut(4));
        marca.add(lblSubmarca);
        sidebar.add(marca, BorderLayout.NORTH);

        JPanel listaBotones = new JPanel(new GridLayout(6, 1, 0, 8));
        listaBotones.setOpaque(false);

        agregarBotonMenu(listaBotones, MOD_DASHBOARD, "Inicio", "Resumen general y alertas");
        agregarBotonMenu(listaBotones, MOD_LIBROS, "Catálogo de Libros", "Gestionar títulos y ejemplares");
        agregarBotonMenu(listaBotones, MOD_SOCIOS, "Socios Lectores", "Gestionar estudiantes y docentes");
        agregarBotonMenu(listaBotones, MOD_PRESTAMOS, "Préstamos", "Registrar y consultar préstamos");
        agregarBotonMenu(listaBotones, MOD_DEVOLUCIONES, "Devoluciones y Multas", "Procesar entregas y pagos de multas");
        agregarBotonMenu(listaBotones, MOD_REPORTES, "Reportes y Respaldos", "Rankings, bitácora y respaldos .dat");

        JPanel contenedorMenu = new JPanel(new BorderLayout());
        contenedorMenu.setOpaque(false);
        contenedorMenu.add(listaBotones, BorderLayout.NORTH);
        sidebar.add(contenedorMenu, BorderLayout.CENTER);

        // Botones inferiores separados: Probar Conexion BD y Salir
        JPanel pieSidebar = new JPanel(new GridLayout(2, 1, 0, 8));
        pieSidebar.setOpaque(false);
        pieSidebar.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));

        JButton btnProbarBD = pUtil.crearBotonPrimario(
                "Probar Conexión BD",
                "Verificar conexión con el servidor MySQL (XAMPP puerto 3306)");
        btnProbarBD.addActionListener(e -> probarConexionMySQL());

        JButton btnSalir = pUtil.crearBotonPeligro("Salir", "Cerrar la aplicación");
        btnSalir.addActionListener(e -> cerrarAplicacion());

        pieSidebar.add(btnProbarBD);
        pieSidebar.add(btnSalir);
        sidebar.add(pieSidebar, BorderLayout.SOUTH);

        add(sidebar, BorderLayout.WEST);

        // Contenedor derecho (encabezado + CardLayout + pie)
        JPanel areaDerecha = new JPanel(new BorderLayout());
        areaDerecha.setBackground(pUtil.COLOR_FONDO);

        // Barra superior sobria con indicador visual de estado MySQL
        JPanel barraSuperior = new JPanel(new BorderLayout());
        barraSuperior.setBackground(pUtil.COLOR_TARJETA);
        barraSuperior.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, pUtil.COLOR_BORDE),
                BorderFactory.createEmptyBorder(12, 22, 12, 22)));

        lblTituloModulo = new JLabel("Panel de Inicio");
        lblTituloModulo.setFont(pUtil.FUENTE_TITULO);
        lblTituloModulo.setForeground(pUtil.COLOR_SIDEBAR);

        JPanel panelEstadoDerecho = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        panelEstadoDerecho.setOpaque(false);

        lblEstadoMySQL = new JLabel("MySQL: Verificando...");
        lblEstadoMySQL.setFont(pUtil.FUENTE_NEGRITA);
        lblEstadoMySQL.setForeground(Color.WHITE);
        lblEstadoMySQL.setOpaque(true);
        lblEstadoMySQL.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));

        JLabel lblFecha = new JLabel("Fecha: " + sistema.obtenerFechaHoyIso());
        lblFecha.setFont(pUtil.FUENTE_MONO);
        lblFecha.setForeground(pUtil.COLOR_TEXTO_SECUNDARIO);

        panelEstadoDerecho.add(lblEstadoMySQL);
        panelEstadoDerecho.add(lblFecha);

        barraSuperior.add(lblTituloModulo, BorderLayout.WEST);
        barraSuperior.add(panelEstadoDerecho, BorderLayout.EAST);
        areaDerecha.add(barraSuperior, BorderLayout.NORTH);

        // Panel central con CardLayout
        cardLayout = new CardLayout();
        panelContenido = new JPanel(cardLayout);
        panelContenido.setBackground(pUtil.COLOR_FONDO);

        panelDashboard = new pDashboard(sistema);
        panelLibros = new pLibros(sistema);
        panelSocios = new pSocios(sistema);
        panelPrestamos = new pPrestamos(sistema);
        panelDevoluciones = new pDevolucionesMultas(sistema);
        panelReportes = new pReportes(sistema);

        panelContenido.add(panelDashboard, MOD_DASHBOARD);
        panelContenido.add(panelLibros, MOD_LIBROS);
        panelContenido.add(panelSocios, MOD_SOCIOS);
        panelContenido.add(panelPrestamos, MOD_PRESTAMOS);
        panelContenido.add(panelDevoluciones, MOD_DEVOLUCIONES);
        panelContenido.add(panelReportes, MOD_REPORTES);
        areaDerecha.add(panelContenido, BorderLayout.CENTER);

        // Pie de ventana discreto
        JPanel barraInferior = new JPanel(new BorderLayout());
        barraInferior.setBackground(pUtil.COLOR_TARJETA);
        barraInferior.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, pUtil.COLOR_BORDE),
                BorderFactory.createEmptyBorder(8, 22, 8, 22)));

        JLabel lblAutor = new JLabel("Chanez Aranibar Jhurguen Carlos — Programación II (UCB, Gestión 2026)");
        lblAutor.setFont(pUtil.FUENTE_PEQUENA);
        lblAutor.setForeground(pUtil.COLOR_TEXTO_SECUNDARIO);

        JLabel lblPersistencia = new JLabel("Base de datos: MySQL (db_biblioteca_escolar — XAMPP :3306)");
        lblPersistencia.setFont(pUtil.FUENTE_MONO_REPORTE);
        lblPersistencia.setForeground(pUtil.COLOR_TEXTO_SECUNDARIO);

        barraInferior.add(lblAutor, BorderLayout.WEST);
        barraInferior.add(lblPersistencia, BorderLayout.EAST);
        areaDerecha.add(barraInferior, BorderLayout.SOUTH);

        add(areaDerecha, BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }

    private void agregarBotonMenu(JPanel contenedor, String clave, String texto, String tooltip) {
        JButton btn = new JButton(texto);
        btn.setFont(pUtil.FUENTE_NEGRITA);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setForeground(pUtil.COLOR_TEXTO_SIDEBAR);
        btn.setBackground(pUtil.COLOR_SIDEBAR);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setToolTipText(tooltip);

        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!clave.equals(moduloActivo)) {
                    btn.setBackground(pUtil.COLOR_SIDEBAR_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!clave.equals(moduloActivo)) {
                    btn.setBackground(pUtil.COLOR_SIDEBAR);
                }
            }
        });

        btn.addActionListener(e -> seleccionarModulo(clave, texto));
        botonesMenu.put(clave, btn);
        contenedor.add(btn);
    }

    private void seleccionarModulo(String clave, String titulo) {
        this.moduloActivo = clave;
        lblTituloModulo.setText(titulo);
        cardLayout.show(panelContenido, clave);

        for (Map.Entry<String, JButton> entry : botonesMenu.entrySet()) {
            boolean activo = entry.getKey().equals(clave);
            JButton btn = entry.getValue();
            btn.setBackground(activo ? pUtil.COLOR_ACENTO : pUtil.COLOR_SIDEBAR);
            btn.setForeground(Color.WHITE);
        }

        refrescarModuloActivo();
    }

    private void refrescarModuloActivo() {
        boolean conectado = sistema.probarConexionBD();
        actualizarIndicadorMySQL(conectado);
        if (!conectado) {
            return;
        }
        switch (moduloActivo) {
            case MOD_DASHBOARD -> panelDashboard.refrescar();
            case MOD_LIBROS -> panelLibros.refrescar();
            case MOD_SOCIOS -> panelSocios.refrescar();
            case MOD_PRESTAMOS -> panelPrestamos.refrescar();
            case MOD_DEVOLUCIONES -> panelDevoluciones.refrescar();
            case MOD_REPORTES -> panelReportes.refrescar();
            default -> {
            }
        }
    }

    private void actualizarIndicadorMySQL(boolean conectado) {
        if (conectado) {
            lblEstadoMySQL.setText("MySQL: Conectado");
            lblEstadoMySQL.setBackground(pUtil.COLOR_EXITO);
        } else {
            lblEstadoMySQL.setText("MySQL: Sin conexión");
            lblEstadoMySQL.setBackground(pUtil.COLOR_PELIGRO);
        }
    }

    private void probarConexionMySQL() {
        pUtil.ejecutarAsincrono(this, () -> {
            boolean ok = sistema.probarConexionBD();
            String detalle = sistema.obtenerDetalleConexionBD();
            return new Object[] { ok, detalle };
        }, resultado -> {
            boolean ok = (Boolean) resultado[0];
            String detalle = (String) resultado[1];
            actualizarIndicadorMySQL(ok);
            if (ok) {
                refrescarModuloActivo();
                pUtil.mostrarInfo(this, detalle);
            } else {
                pUtil.mostrarAdvertencia(this, detalle);
            }
        });
    }

    private void cerrarAplicacion() {
        if (pUtil.confirmar(this, "¿Desea salir del Sistema de Gestión de Biblioteca Escolar?")) {
            dispose();
            System.exit(0);
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // Se mantiene el Look and Feel predeterminado de Swing
        }

        SwingUtilities.invokeLater(() -> {
            pInicio ventana = new pInicio();
            ventana.setVisible(true);
        });
    }
}
