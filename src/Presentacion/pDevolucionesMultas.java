package Presentacion;

import Logica.Devolucion;
import Logica.Multa;
import Logica.Prestamo;
import Logica.SistemaBiblioteca;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Modulo de procesamiento de devoluciones (con calculo de multas polimorfico)
 * y administracion de pagos y comprobantes de multas.
 */
public final class pDevolucionesMultas extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient SistemaBiblioteca sistema;
    private transient List<Prestamo> prestamosActivos;
    private transient List<Multa> multasRegistradas;

    private DefaultTableModel modeloActivos;
    private JTable tablaActivos;
    private DefaultTableModel modeloMultas;
    private JTable tablaMultas;

    public pDevolucionesMultas(SistemaBiblioteca sistema) {
        this.sistema = sistema;
        this.prestamosActivos = new ArrayList<>();
        this.multasRegistradas = new ArrayList<>();
        inicializarComponentes();
    }

    private void inicializarComponentes() {
        setLayout(new GridLayout(2, 1, 0, 14));
        setBackground(pUtil.COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // Seccion superior: Prestamos activos pendientes de devolucion
        JPanel tarjetaActivos = pUtil.crearTarjeta();
        tarjetaActivos.setLayout(new BorderLayout(0, 10));

        JPanel cabeceraActivos = new JPanel(new BorderLayout());
        cabeceraActivos.setOpaque(false);
        cabeceraActivos.add(pUtil.crearEtiquetaSeccion("Préstamos activos pendientes de devolución"), BorderLayout.WEST);

        JPanel botonesActivos = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botonesActivos.setOpaque(false);
        JButton btnDevolver = pUtil.crearBotonPrimario("Registrar Devolución", "Procesar devolución del préstamo seleccionado");
        JButton btnRefrescarActivos = pUtil.crearBotonSecundario("Refrescar", "Actualizar lista de préstamos activos");

        btnDevolver.addActionListener(e -> abrirDialogoDevolucion());
        btnRefrescarActivos.addActionListener(e -> refrescar());

        botonesActivos.add(btnDevolver);
        botonesActivos.add(btnRefrescarActivos);
        cabeceraActivos.add(botonesActivos, BorderLayout.EAST);

        modeloActivos = pUtil.crearModeloSoloLectura(new String[] {
                "N° Préstamo", "Socio", "Fecha Préstamo", "Devolución Prevista", "Ejemplares", "Situación"
        });
        tablaActivos = pUtil.crearTabla(modeloActivos);
        pUtil.alinearColumnaDerecha(tablaActivos, 0);
        pUtil.aplicarFuenteMonoColumna(tablaActivos, 2);
        pUtil.aplicarFuenteMonoColumna(tablaActivos, 3);
        pUtil.alinearColumnaDerecha(tablaActivos, 4);

        tarjetaActivos.add(cabeceraActivos, BorderLayout.NORTH);
        tarjetaActivos.add(pUtil.crearScrollTabla(tablaActivos), BorderLayout.CENTER);
        add(tarjetaActivos);

        // Seccion inferior: Multas generadas
        JPanel tarjetaMultas = pUtil.crearTarjeta();
        tarjetaMultas.setLayout(new BorderLayout(0, 10));

        JPanel cabeceraMultas = new JPanel(new BorderLayout());
        cabeceraMultas.setOpaque(false);
        cabeceraMultas.add(pUtil.crearEtiquetaSeccion("Multas generadas y control de pagos"), BorderLayout.WEST);

        JPanel botonesMultas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botonesMultas.setOpaque(false);
        JButton btnVerComprobante = pUtil.crearBotonSecundario("Ver Comprobante", "Ver comprobante en texto plano de la multa");
        JButton btnExportarComprobante = pUtil.crearBotonSecundario("Exportar Comprobante TXT", "Guardar comprobante de multa en UTF-8");
        JButton btnPagar = pUtil.crearBotonPrimario("Registrar Pago", "Marcar la multa seleccionada como pagada");

        btnVerComprobante.addActionListener(e -> verComprobanteMulta());
        btnExportarComprobante.addActionListener(e -> exportarComprobanteMulta());
        btnPagar.addActionListener(e -> registrarPagoSeleccionado());

        botonesMultas.add(btnVerComprobante);
        botonesMultas.add(btnExportarComprobante);
        botonesMultas.add(btnPagar);
        cabeceraMultas.add(botonesMultas, BorderLayout.EAST);

        modeloMultas = pUtil.crearModeloSoloLectura(new String[] {
                "N° Multa", "Préstamo", "Socio", "Retraso (días)", "Modalidad", "Monto (Bs.)", "Estado"
        });
        tablaMultas = pUtil.crearTabla(modeloMultas);
        pUtil.alinearColumnaDerecha(tablaMultas, 0);
        pUtil.alinearColumnaDerecha(tablaMultas, 1);
        pUtil.alinearColumnaDerecha(tablaMultas, 3);
        pUtil.alinearColumnaDerecha(tablaMultas, 5);

        tarjetaMultas.add(cabeceraMultas, BorderLayout.NORTH);
        tarjetaMultas.add(pUtil.crearScrollTabla(tablaMultas), BorderLayout.CENTER);
        add(tarjetaMultas);
    }

    public final void refrescar() {
        pUtil.ejecutarSeguro(this, () -> {
            prestamosActivos = new ArrayList<>(sistema.listarPrestamosActivos());
            modeloActivos.setRowCount(0);
            for (Prestamo p : prestamosActivos) {
                modeloActivos.addRow(new Object[] {
                        p.getIdPrestamo(),
                        p.getSocio().getNombreCompleto(),
                        p.getFechaPrestamo(),
                        p.getFechaDevolucionPrevista(),
                        p.getTotalEjemplares(),
                        sistema.obtenerEstadoPrestamoVisual(p)
                });
            }

            multasRegistradas = new ArrayList<>(sistema.listarMultas());
            modeloMultas.setRowCount(0);
            for (Multa m : multasRegistradas) {
                modeloMultas.addRow(new Object[] {
                        m.getIdMulta(),
                        m.getIdPrestamoReferencia(),
                        m.getNombreSocioReferencia(),
                        m.getDiasRetraso(),
                        m.getTipoEstrategiaTexto(),
                        String.format(Locale.US, "%.2f", m.getMontoTotal()),
                        m.isPagada() ? ("EXONERADA".equals(m.getTipoEstrategiaTexto()) ? "EXONERADA" : "PAGADA") : "PENDIENTE"
                });
            }
        });
    }

    private void abrirDialogoDevolucion() {
        int fila = tablaActivos.getSelectedRow();
        if (fila < 0 || fila >= prestamosActivos.size()) {
            pUtil.mostrarAdvertencia(this, "Seleccione un préstamo activo para registrar su devolución.");
            return;
        }
        Prestamo prestamo = prestamosActivos.get(fila);
        Window ventana = SwingUtilities.getWindowAncestor(this);
        dDialogoDevolucion dialogo = new dDialogoDevolucion(ventana, sistema, prestamo, this::refrescar);
        dialogo.setVisible(true);
    }

    private void verComprobanteMulta() {
        Multa multa = obtenerMultaSeleccionada();
        if (multa == null) {
            pUtil.mostrarAdvertencia(this, "Seleccione una multa de la tabla para ver su comprobante.");
            return;
        }
        pUtil.ejecutarSeguro(this, () -> {
            String texto = sistema.generarComprobanteMultaTexto(multa.getIdMulta());
            pUtil.mostrarTextoEnDialogo(this, "Comprobante de Multa #" + multa.getIdMulta(), texto);
        });
    }

    private void exportarComprobanteMulta() {
        Multa multa = obtenerMultaSeleccionada();
        if (multa == null) {
            pUtil.mostrarAdvertencia(this, "Seleccione una multa de la tabla para exportar su comprobante.");
            return;
        }
        Path destino = pUtil.seleccionarArchivoGuardar(
                this,
                "Exportar comprobante de multa",
                "comprobante_multa_" + multa.getIdMulta() + ".txt",
                "txt",
                "Archivos de texto (*.txt)");
        if (destino == null) {
            return;
        }
        pUtil.ejecutarAsincrono(this, () -> {
            sistema.exportarComprobanteMultaTxt(multa.getIdMulta(), destino);
            return destino;
        }, ruta -> pUtil.mostrarInfo(this, "Comprobante de multa exportado en:\n" + ruta.toAbsolutePath()));
    }

    private void registrarPagoSeleccionado() {
        Multa multa = obtenerMultaSeleccionada();
        if (multa == null) {
            pUtil.mostrarAdvertencia(this, "Seleccione una multa para registrar su pago.");
            return;
        }
        boolean ok = pUtil.confirmar(this,
                String.format(Locale.US, "¿Confirmar pago de la multa #%d por Bs. %.2f?",
                        multa.getIdMulta(), multa.getMontoTotal()));
        if (!ok) {
            return;
        }
        pUtil.ejecutarSeguro(this, () -> {
            sistema.registrarPagoMulta(multa.getIdMulta());
            refrescar();
            pUtil.mostrarInfo(this, "Pago de multa registrado exitosamente.");
        });
    }

    private Multa obtenerMultaSeleccionada() {
        int fila = tablaMultas.getSelectedRow();
        if (fila < 0 || fila >= multasRegistradas.size()) {
            return null;
        }
        return multasRegistradas.get(fila);
    }

    /**
     * Dialogo modal con GridBagLayout para procesar la devolucion y seleccionar
     * la estrategia de calculo de multa (MultaEstandar o MultaExonerada).
     */
    private static final class dDialogoDevolucion extends JDialog {

        private static final long serialVersionUID = 1L;

        private final transient SistemaBiblioteca sistema;
        private final Prestamo prestamo;
        private final transient Runnable alConfirmar;

        private JTextField txtFechaReal;
        private JTextField txtObservaciones;
        private JRadioButton rbEstandar;
        private JRadioButton rbExonerada;
        private JTextField txtTarifa;
        private JTextField txtMotivo;
        private JLabel lblVistaPrevia;

        dDialogoDevolucion(Window padre, SistemaBiblioteca sistema, Prestamo prestamo, Runnable alConfirmar) {
            super(padre, "Registrar Devolución — Préstamo #" + prestamo.getIdPrestamo(), ModalityType.APPLICATION_MODAL);
            this.sistema = sistema;
            this.prestamo = prestamo;
            this.alConfirmar = alConfirmar;
            construirInterfaz();
            actualizarCamposEstrategia();
            calcularVistaPrevia();
            pack();
            setResizable(false);
            setLocationRelativeTo(padre);
        }

        private void construirInterfaz() {
            getContentPane().setBackground(pUtil.COLOR_FONDO);
            setLayout(new BorderLayout(0, 12));

            JPanel tarjeta = pUtil.crearTarjeta();
            tarjeta.setLayout(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(7, 8, 7, 8);
            gbc.anchor = GridBagConstraints.WEST;
            gbc.fill = GridBagConstraints.HORIZONTAL;

            JLabel lblDatos = new JLabel(
                    "Socio: " + prestamo.getSocio().getNombreCompleto()
                            + "  |  Devolución prevista: " + prestamo.getFechaDevolucionPrevista());
            lblDatos.setFont(pUtil.FUENTE_NEGRITA);
            lblDatos.setForeground(pUtil.COLOR_ACENTO);

            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.gridwidth = 2;
            gbc.weightx = 1.0;
            tarjeta.add(lblDatos, gbc);

            txtFechaReal = pUtil.crearCampoTexto(24, true);
            txtFechaReal.setText(sistema.obtenerFechaHoyIso());
            txtObservaciones = pUtil.crearCampoTexto(24);

            agregarFila(tarjeta, gbc, 1, "Fecha entrega real (AAAA-MM-DD):", txtFechaReal);
            agregarFila(tarjeta, gbc, 2, "Observaciones:", txtObservaciones);

            // Selector de estrategia
            JPanel panelRadios = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
            panelRadios.setOpaque(false);
            rbEstandar = new JRadioButton("Multa Estándar", true);
            rbExonerada = new JRadioButton("Multa Exonerada", false);
            rbEstandar.setOpaque(false);
            rbExonerada.setOpaque(false);
            rbEstandar.setFont(pUtil.FUENTE_NORMAL);
            rbExonerada.setFont(pUtil.FUENTE_NORMAL);
            ButtonGroup grupo = new ButtonGroup();
            grupo.add(rbEstandar);
            grupo.add(rbExonerada);
            rbEstandar.addActionListener(e -> actualizarCamposEstrategia());
            rbExonerada.addActionListener(e -> actualizarCamposEstrategia());
            panelRadios.add(rbEstandar);
            panelRadios.add(rbExonerada);

            gbc.gridx = 0;
            gbc.gridy = 3;
            gbc.gridwidth = 1;
            gbc.weightx = 0.0;
            tarjeta.add(pUtil.crearEtiquetaCampo("Cálculo de multa:"), gbc);
            gbc.gridx = 1;
            gbc.weightx = 1.0;
            tarjeta.add(panelRadios, gbc);

            txtTarifa = pUtil.crearCampoTexto(24, true);
            txtTarifa.setText("2.50");
            txtMotivo = pUtil.crearCampoTexto(24);

            agregarFila(tarjeta, gbc, 4, "Tarifa por día (Bs.):", txtTarifa);
            agregarFila(tarjeta, gbc, 5, "Motivo de exoneración:", txtMotivo);

            // Vista previa del calculo
            lblVistaPrevia = new JLabel("Presione 'Calcular Retraso' para previsualizar el cálculo.");
            lblVistaPrevia.setFont(pUtil.FUENTE_MONO);
            lblVistaPrevia.setForeground(pUtil.COLOR_TEXTO);
            lblVistaPrevia.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(pUtil.COLOR_BORDE, 1),
                    BorderFactory.createEmptyBorder(10, 12, 10, 12)));
            lblVistaPrevia.setOpaque(true);
            lblVistaPrevia.setBackground(pUtil.COLOR_FONDO);

            gbc.gridx = 0;
            gbc.gridy = 6;
            gbc.gridwidth = 2;
            gbc.weightx = 1.0;
            tarjeta.add(lblVistaPrevia, gbc);

            JPanel contenedor = new JPanel(new BorderLayout());
            contenedor.setBackground(pUtil.COLOR_FONDO);
            contenedor.setBorder(BorderFactory.createEmptyBorder(14, 16, 4, 16));
            contenedor.add(tarjeta, BorderLayout.CENTER);
            add(contenedor, BorderLayout.CENTER);

            JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
            panelBotones.setBackground(pUtil.COLOR_FONDO);
            panelBotones.setBorder(BorderFactory.createEmptyBorder(0, 16, 8, 16));

            JButton btnCalcular = pUtil.crearBotonSecundario("Calcular Retraso", "Simular días de retraso y multa antes de confirmar");
            JButton btnCancelar = pUtil.crearBotonSecundario("Cancelar", "Cerrar sin registrar devolución");
            JButton btnConfirmar = pUtil.crearBotonPrimario("Confirmar Devolución", "Registrar devolución y reponer stock");

            btnCalcular.addActionListener(e -> calcularVistaPrevia());
            btnCancelar.addActionListener(e -> dispose());
            btnConfirmar.addActionListener(e -> confirmarDevolucion());

            panelBotones.add(btnCalcular);
            panelBotones.add(btnCancelar);
            panelBotones.add(btnConfirmar);
            add(panelBotones, BorderLayout.SOUTH);
        }

        private void agregarFila(JPanel panel, GridBagConstraints gbc, int fila, String etiqueta, JTextField campo) {
            gbc.gridx = 0;
            gbc.gridy = fila;
            gbc.gridwidth = 1;
            gbc.weightx = 0.0;
            panel.add(pUtil.crearEtiquetaCampo(etiqueta), gbc);

            gbc.gridx = 1;
            gbc.weightx = 1.0;
            panel.add(campo, gbc);
        }

        private void actualizarCamposEstrategia() {
            boolean exonerada = rbExonerada.isSelected();
            txtTarifa.setEnabled(!exonerada);
            txtMotivo.setEnabled(exonerada);
        }

        private void calcularVistaPrevia() {
            pUtil.ejecutarSeguro(this, () -> {
                SistemaBiblioteca.VistaPreviaDevolucion vista = sistema.previsualizarDevolucion(
                        prestamo.getIdPrestamo(),
                        txtFechaReal.getText(),
                        rbExonerada.isSelected(),
                        txtTarifa.getText(),
                        txtMotivo.getText());
                lblVistaPrevia.setText(vista.getResumenTexto());
                pack();
            });
        }

        private void confirmarDevolucion() {
            pUtil.ejecutarSeguro(this, () -> {
                Devolucion dev = sistema.procesarDevolucion(
                        prestamo.getIdPrestamo(),
                        txtFechaReal.getText(),
                        txtObservaciones.getText(),
                        rbExonerada.isSelected(),
                        txtTarifa.getText(),
                        txtMotivo.getText());
                String mensaje = "Devolución #" + dev.getIdDevolucion() + " registrada y stock repuesto.";
                if (dev.getMulta() != null) {
                    mensaje += String.format(Locale.US, "\nSe generó la multa #%d (%s) por Bs. %.2f.",
                            dev.getMulta().getIdMulta(),
                            dev.getMulta().getTipoEstrategiaTexto(),
                            dev.getMulta().getMontoTotal());
                }
                pUtil.mostrarInfo(this, mensaje);
                if (alConfirmar != null) {
                    alConfirmar.run();
                }
                dispose();
            });
        }
    }
}
