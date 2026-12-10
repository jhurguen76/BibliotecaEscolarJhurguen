package Presentacion;

import Logica.DetallePrestamo;
import Logica.Libro;
import Logica.Prestamo;
import Logica.SistemaBiblioteca;
import Logica.Socio;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Modulo de gestion de prestamos bibliotecarios y emision de comprobantes.
 */
public final class pPrestamos extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient SistemaBiblioteca sistema;
    private transient List<Prestamo> prestamosMostrados;

    private DefaultTableModel modeloTabla;
    private JTable tablaPrestamos;

    public pPrestamos(SistemaBiblioteca sistema) {
        this.sistema = sistema;
        this.prestamosMostrados = new ArrayList<>();
        inicializarComponentes();
    }

    private void inicializarComponentes() {
        setLayout(new BorderLayout(14, 14));
        setBackground(pUtil.COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel tarjetaAcciones = pUtil.crearTarjeta();
        tarjetaAcciones.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 0));

        JButton btnNuevo = pUtil.crearBotonPrimario("Nuevo", "Registrar un nuevo préstamo escolar");
        JButton btnVerDetalle = pUtil.crearBotonSecundario("Ver Detalle", "Consultar el comprobante completo del préstamo");
        JButton btnExportar = pUtil.crearBotonSecundario("Exportar Comprobante TXT", "Guardar comprobante del préstamo en UTF-8");
        JButton btnRefrescar = pUtil.crearBotonSecundario("Refrescar", "Actualizar historial de préstamos");

        btnNuevo.addActionListener(e -> abrirDialogoNuevoPrestamo());
        btnVerDetalle.addActionListener(e -> verDetalleSeleccionado());
        btnExportar.addActionListener(e -> exportarComprobanteSeleccionado());
        btnRefrescar.addActionListener(e -> refrescar());

        tarjetaAcciones.add(btnNuevo);
        tarjetaAcciones.add(btnVerDetalle);
        tarjetaAcciones.add(btnExportar);
        tarjetaAcciones.add(btnRefrescar);
        add(tarjetaAcciones, BorderLayout.NORTH);

        JPanel tarjetaTabla = pUtil.crearTarjeta();
        tarjetaTabla.setLayout(new BorderLayout(0, 10));
        tarjetaTabla.add(pUtil.crearEtiquetaSeccion("Historial de préstamos registrados"), BorderLayout.NORTH);

        modeloTabla = pUtil.crearModeloSoloLectura(new String[] {
                "N°", "Socio", "Tipo", "Fecha Préstamo", "Devolución Prevista", "Ejemplares", "Estado"
        });
        tablaPrestamos = pUtil.crearTabla(modeloTabla);
        pUtil.alinearColumnaDerecha(tablaPrestamos, 0);
        pUtil.aplicarFuenteMonoColumna(tablaPrestamos, 3);
        pUtil.aplicarFuenteMonoColumna(tablaPrestamos, 4);
        pUtil.alinearColumnaDerecha(tablaPrestamos, 5);

        tarjetaTabla.add(pUtil.crearScrollTabla(tablaPrestamos), BorderLayout.CENTER);
        add(tarjetaTabla, BorderLayout.CENTER);
    }

    public final void refrescar() {
        pUtil.ejecutarSeguro(this, () -> {
            prestamosMostrados = new ArrayList<>(sistema.listarPrestamos());
            modeloTabla.setRowCount(0);
            for (Prestamo p : prestamosMostrados) {
                modeloTabla.addRow(new Object[] {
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

    private void abrirDialogoNuevoPrestamo() {
        Window ventana = SwingUtilities.getWindowAncestor(this);
        dDialogoPrestamo dialogo = new dDialogoPrestamo(ventana, sistema, this::refrescar);
        dialogo.setVisible(true);
    }

    private void verDetalleSeleccionado() {
        Prestamo prestamo = obtenerPrestamoSeleccionado();
        if (prestamo == null) {
            pUtil.mostrarAdvertencia(this, "Seleccione un préstamo de la tabla para ver su detalle.");
            return;
        }
        pUtil.ejecutarSeguro(this, () -> {
            String comprobante = sistema.generarComprobantePrestamoTexto(prestamo.getIdPrestamo());
            pUtil.mostrarTextoEnDialogo(this, "Comprobante de Préstamo #" + prestamo.getIdPrestamo(), comprobante);
        });
    }

    private void exportarComprobanteSeleccionado() {
        Prestamo prestamo = obtenerPrestamoSeleccionado();
        if (prestamo == null) {
            pUtil.mostrarAdvertencia(this, "Seleccione un préstamo de la tabla para exportar su comprobante.");
            return;
        }
        Path destino = pUtil.seleccionarArchivoGuardar(
                this,
                "Exportar comprobante de préstamo",
                "comprobante_prestamo_" + prestamo.getIdPrestamo() + ".txt",
                "txt",
                "Archivos de texto (*.txt)");
        if (destino == null) {
            return;
        }
        pUtil.ejecutarAsincrono(this, () -> {
            sistema.exportarComprobantePrestamoTxt(prestamo.getIdPrestamo(), destino);
            return destino;
        }, ruta -> pUtil.mostrarInfo(this, "Comprobante exportado correctamente en:\n" + ruta.toAbsolutePath()));
    }

    private Prestamo obtenerPrestamoSeleccionado() {
        int fila = tablaPrestamos.getSelectedRow();
        if (fila < 0 || fila >= prestamosMostrados.size()) {
            return null;
        }
        return prestamosMostrados.get(fila);
    }

    /**
     * Dialogo modal con GridBagLayout para construir y confirmar un prestamo con multiples libros.
     */
    private static final class dDialogoPrestamo extends JDialog {

        private static final long serialVersionUID = 1L;

        private final transient SistemaBiblioteca sistema;
        private final transient Runnable alGuardar;
        private final transient List<DetallePrestamo> carrito;

        private JComboBox<Socio> cboSocio;
        private JTextField txtFechaPrestamo;
        private JTextField txtFechaPrevista;
        private JComboBox<Libro> cboLibro;
        private JTextField txtCantidad;
        private DefaultTableModel modeloCarrito;
        private JTable tablaCarrito;

        dDialogoPrestamo(Window padre, SistemaBiblioteca sistema, Runnable alGuardar) {
            super(padre, "Registrar Nuevo Préstamo", ModalityType.APPLICATION_MODAL);
            this.sistema = sistema;
            this.alGuardar = alGuardar;
            this.carrito = new ArrayList<>();
            construirInterfaz();
            cargarCombos();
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
            gbc.insets = new Insets(6, 8, 6, 8);
            gbc.anchor = GridBagConstraints.WEST;
            gbc.fill = GridBagConstraints.HORIZONTAL;

            cboSocio = pUtil.crearCombo();
            txtFechaPrestamo = pUtil.crearCampoTexto(14, true);
            txtFechaPrevista = pUtil.crearCampoTexto(14, true);
            cboLibro = pUtil.crearCombo();
            txtCantidad = pUtil.crearCampoTexto(8, true);
            txtCantidad.setText("1");

            txtFechaPrestamo.setText(sistema.obtenerFechaHoyIso());
            txtFechaPrevista.setText(sistema.obtenerFechaEnDiasIso(7));

            // Fila 0: Socio
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 0.0;
            tarjeta.add(pUtil.crearEtiquetaCampo("Socio activo:"), gbc);
            gbc.gridx = 1;
            gbc.gridwidth = 3;
            gbc.weightx = 1.0;
            tarjeta.add(cboSocio, gbc);

            // Fila 1: Fechas
            gbc.gridwidth = 1;
            gbc.gridx = 0;
            gbc.gridy = 1;
            gbc.weightx = 0.0;
            tarjeta.add(pUtil.crearEtiquetaCampo("Fecha préstamo (AAAA-MM-DD):"), gbc);
            gbc.gridx = 1;
            gbc.weightx = 0.5;
            tarjeta.add(txtFechaPrestamo, gbc);

            gbc.gridx = 2;
            gbc.weightx = 0.0;
            tarjeta.add(pUtil.crearEtiquetaCampo("Devolución prevista:"), gbc);
            gbc.gridx = 3;
            gbc.weightx = 0.5;
            tarjeta.add(txtFechaPrevista, gbc);

            // Fila 2: Seleccion de libro + cantidad
            gbc.gridx = 0;
            gbc.gridy = 2;
            gbc.weightx = 0.0;
            tarjeta.add(pUtil.crearEtiquetaCampo("Libro disponible:"), gbc);
            gbc.gridx = 1;
            gbc.weightx = 0.6;
            tarjeta.add(cboLibro, gbc);

            gbc.gridx = 2;
            gbc.weightx = 0.0;
            tarjeta.add(pUtil.crearEtiquetaCampo("Cantidad:"), gbc);
            gbc.gridx = 3;
            gbc.weightx = 0.4;
            tarjeta.add(txtCantidad, gbc);

            // Fila 3: Botones separados de carrito
            JPanel barraCarrito = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            barraCarrito.setOpaque(false);
            JButton btnAgregar = pUtil.crearBotonPrimario("Agregar Libro", "Añadir ejemplar(es) a la lista del préstamo");
            JButton btnQuitar = pUtil.crearBotonSecundario("Quitar Libro", "Quitar la fila seleccionada del préstamo");
            JButton btnVaciar = pUtil.crearBotonPeligro("Vaciar Lista", "Quitar todos los libros de la lista");

            btnAgregar.addActionListener(e -> agregarLibro());
            btnQuitar.addActionListener(e -> quitarLibroSeleccionado());
            btnVaciar.addActionListener(e -> vaciarCarrito());

            barraCarrito.add(btnAgregar);
            barraCarrito.add(btnQuitar);
            barraCarrito.add(btnVaciar);

            gbc.gridx = 0;
            gbc.gridy = 3;
            gbc.gridwidth = 4;
            gbc.weightx = 1.0;
            tarjeta.add(barraCarrito, gbc);

            // Fila 4: Tabla de carrito
            modeloCarrito = pUtil.crearModeloSoloLectura(new String[] { "ISBN", "Título", "Autor", "Cantidad" });
            tablaCarrito = pUtil.crearTabla(modeloCarrito);
            pUtil.aplicarFuenteMonoColumna(tablaCarrito, 0);
            pUtil.alinearColumnaDerecha(tablaCarrito, 3);
            javax.swing.JScrollPane scroll = pUtil.crearScrollTabla(tablaCarrito);
            scroll.setPreferredSize(new Dimension(680, 180));

            gbc.gridx = 0;
            gbc.gridy = 4;
            gbc.gridwidth = 4;
            gbc.fill = GridBagConstraints.BOTH;
            gbc.weighty = 1.0;
            tarjeta.add(scroll, gbc);

            JPanel contenedor = new JPanel(new BorderLayout());
            contenedor.setBackground(pUtil.COLOR_FONDO);
            contenedor.setBorder(BorderFactory.createEmptyBorder(14, 16, 4, 16));
            contenedor.add(tarjeta, BorderLayout.CENTER);
            add(contenedor, BorderLayout.CENTER);

            JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
            panelBotones.setBackground(pUtil.COLOR_FONDO);
            panelBotones.setBorder(BorderFactory.createEmptyBorder(0, 16, 8, 16));

            JButton btnCancelar = pUtil.crearBotonSecundario("Cancelar", "Cancelar registro de préstamo");
            JButton btnConfirmar = pUtil.crearBotonPrimario("Confirmar Préstamo", "Guardar préstamo y descontar stock");

            btnCancelar.addActionListener(e -> dispose());
            btnConfirmar.addActionListener(e -> confirmarPrestamo());

            panelBotones.add(btnCancelar);
            panelBotones.add(btnConfirmar);
            add(panelBotones, BorderLayout.SOUTH);
        }

        private void cargarCombos() {
            cboSocio.removeAllItems();
            for (Socio s : sistema.listarSociosActivos()) {
                cboSocio.addItem(s);
            }
            cboLibro.removeAllItems();
            for (Libro l : sistema.listarLibrosDisponibles()) {
                cboLibro.addItem(l);
            }
        }

        private void agregarLibro() {
            pUtil.ejecutarSeguro(this, () -> {
                Libro libro = (Libro) cboLibro.getSelectedItem();
                sistema.agregarLibroACarrito(carrito, libro, txtCantidad.getText());
                actualizarTablaCarrito();
                txtCantidad.setText("1");
            });
        }

        private void quitarLibroSeleccionado() {
            int fila = tablaCarrito.getSelectedRow();
            if (fila < 0 || fila >= carrito.size()) {
                pUtil.mostrarAdvertencia(this, "Seleccione un libro de la lista del préstamo para quitarlo.");
                return;
            }
            carrito.remove(fila);
            actualizarTablaCarrito();
        }

        private void vaciarCarrito() {
            carrito.clear();
            actualizarTablaCarrito();
        }

        private void actualizarTablaCarrito() {
            modeloCarrito.setRowCount(0);
            for (DetallePrestamo d : carrito) {
                modeloCarrito.addRow(new Object[] {
                        d.getLibro().getIsbn(),
                        d.getLibro().getTitulo(),
                        d.getLibro().getAutor(),
                        d.getCantidad()
                });
            }
        }

        private void confirmarPrestamo() {
            pUtil.ejecutarSeguro(this, () -> {
                Socio socio = (Socio) cboSocio.getSelectedItem();
                Prestamo registrado = sistema.registrarPrestamoDesdeFormulario(
                        socio,
                        txtFechaPrestamo.getText(),
                        txtFechaPrevista.getText(),
                        carrito);
                pUtil.mostrarInfo(this, "Préstamo #" + registrado.getIdPrestamo() + " registrado correctamente.");
                if (alGuardar != null) {
                    alGuardar.run();
                }
                dispose();
            });
        }
    }
}
