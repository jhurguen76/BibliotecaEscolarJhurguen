package Presentacion;

import Logica.Prestamo;
import Logica.SistemaBiblioteca;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * Panel principal con tarjetas de indicadores clave y listado de prestamos activos.
 */
public final class pDashboard extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient SistemaBiblioteca sistema;

    private JLabel lblTitulos;
    private JLabel lblEjemplares;
    private JLabel lblSocios;
    private JLabel lblActivos;
    private JLabel lblVencidos;
    private JLabel lblMultas;
    private DefaultTableModel modeloAlertas;

    public pDashboard(SistemaBiblioteca sistema) {
        this.sistema = sistema;
        inicializarComponentes();
    }

    private void inicializarComponentes() {
        setLayout(new BorderLayout(16, 16));
        setBackground(pUtil.COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // Encabezado con boton Refrescar
        JPanel barraSuperior = new JPanel(new BorderLayout());
        barraSuperior.setOpaque(false);
        JLabel lblResumen = pUtil.crearEtiquetaSeccion("Resumen general de la biblioteca");
        barraSuperior.add(lblResumen, BorderLayout.WEST);

        JPanel panelBtn = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        panelBtn.setOpaque(false);
        JButton btnRefrescar = pUtil.crearBotonSecundario("Refrescar", "Actualizar indicadores y alertas");
        btnRefrescar.addActionListener(e -> refrescar());
        panelBtn.add(btnRefrescar);
        barraSuperior.add(panelBtn, BorderLayout.EAST);

        // Grilla de 6 tarjetas KPI
        JPanel panelKpis = new JPanel(new GridLayout(2, 3, 14, 14));
        panelKpis.setOpaque(false);

        lblTitulos = new JLabel("0");
        lblEjemplares = new JLabel("0");
        lblSocios = new JLabel("0");
        lblActivos = new JLabel("0");
        lblVencidos = new JLabel("0");
        lblMultas = new JLabel("0");

        panelKpis.add(crearTarjetaKpi("Títulos en Catálogo", lblTitulos, pUtil.COLOR_ACENTO));
        panelKpis.add(crearTarjetaKpi("Ejemplares Disponibles", lblEjemplares, pUtil.COLOR_ACENTO));
        panelKpis.add(crearTarjetaKpi("Socios Activos", lblSocios, pUtil.COLOR_TEXTO));
        panelKpis.add(crearTarjetaKpi("Préstamos Activos", lblActivos, pUtil.COLOR_TEXTO));
        panelKpis.add(crearTarjetaKpi("Préstamos Vencidos", lblVencidos, pUtil.COLOR_PELIGRO));
        panelKpis.add(crearTarjetaKpi("Multas Pendientes", lblMultas, pUtil.COLOR_PELIGRO));

        JPanel cabeceraCompleta = new JPanel(new BorderLayout(0, 14));
        cabeceraCompleta.setOpaque(false);
        cabeceraCompleta.add(barraSuperior, BorderLayout.NORTH);
        cabeceraCompleta.add(panelKpis, BorderLayout.CENTER);
        add(cabeceraCompleta, BorderLayout.NORTH);

        // Tarjeta con tabla de prestamos activos / vencidos
        JPanel tarjetaTabla = pUtil.crearTarjeta();
        tarjetaTabla.setLayout(new BorderLayout(0, 10));
        tarjetaTabla.add(pUtil.crearEtiquetaSeccion("Préstamos activos y alertas de vencimiento"), BorderLayout.NORTH);

        modeloAlertas = pUtil.crearModeloSoloLectura(new String[] {
                "N°", "Socio", "Tipo", "Fecha Préstamo", "Devolución Prevista", "Ejemplares", "Situación"
        });
        JTable tablaAlertas = pUtil.crearTabla(modeloAlertas);
        pUtil.alinearColumnaDerecha(tablaAlertas, 0);
        pUtil.aplicarFuenteMonoColumna(tablaAlertas, 3);
        pUtil.aplicarFuenteMonoColumna(tablaAlertas, 4);
        pUtil.alinearColumnaDerecha(tablaAlertas, 5);

        tarjetaTabla.add(pUtil.crearScrollTabla(tablaAlertas), BorderLayout.CENTER);
        add(tarjetaTabla, BorderLayout.CENTER);
    }

    private JPanel crearTarjetaKpi(String titulo, JLabel lblValor, Color colorValor) {
        JPanel tarjeta = pUtil.crearTarjeta();
        tarjeta.setLayout(new BorderLayout(0, 6));

        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(pUtil.FUENTE_PEQUENA);
        lblTitulo.setForeground(pUtil.COLOR_TEXTO_SECUNDARIO);

        lblValor.setFont(pUtil.FUENTE_KPI);
        lblValor.setForeground(colorValor);

        tarjeta.add(lblTitulo, BorderLayout.NORTH);
        tarjeta.add(lblValor, BorderLayout.CENTER);
        return tarjeta;
    }

    public final void refrescar() {
        pUtil.ejecutarSeguro(this, () -> {
            SistemaBiblioteca.ResumenDashboard resumen = sistema.obtenerResumenDashboard();
            lblTitulos.setText(String.valueOf(resumen.getTotalTitulos()));
            lblEjemplares.setText(String.valueOf(resumen.getTotalEjemplaresDisponibles()));
            lblSocios.setText(String.valueOf(resumen.getSociosActivos()));
            lblActivos.setText(String.valueOf(resumen.getPrestamosActivos()));
            lblVencidos.setText(String.valueOf(resumen.getPrestamosVencidos()));
            lblMultas.setText(String.format(Locale.US, "%d (Bs. %.2f)",
                    resumen.getMultasPendientes(), resumen.getMontoMultasPendientes()));

            modeloAlertas.setRowCount(0);
            List<Prestamo> activos = sistema.listarPrestamosActivos();
            for (Prestamo p : activos) {
                modeloAlertas.addRow(new Object[] {
                        p.getIdPrestamo(),
                        p.getSocio().getNombreCompleto(),
                        p.getSocio().getTipoSocio(),
                        p.getFechaPrestamo(),
                        p.getFechaDevolucionPrevista(),
                        p.getTotalEjemplares(),
                        sistema.obtenerEstadoPrestamoVisual(p)
                });
            }
        });
    }
}
