package Presentacion;

import Logica.Libro;
import Logica.SistemaBiblioteca;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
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
 * Modulo de gestion del catalogo de libros con busqueda y formulario modal.
 */
public final class pLibros extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient SistemaBiblioteca sistema;
    private transient List<Libro> librosMostrados;

    private JComboBox<String> cboCriterio;
    private JTextField txtBusqueda;
    private DefaultTableModel modeloTabla;
    private JTable tablaLibros;

    public pLibros(SistemaBiblioteca sistema) {
        this.sistema = sistema;
        this.librosMostrados = new ArrayList<>();
        inicializarComponentes();
    }

    private void inicializarComponentes() {
        setLayout(new BorderLayout(14, 14));
        setBackground(pUtil.COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // Panel superior de busqueda y acciones separadas
        JPanel tarjetaFiltros = pUtil.crearTarjeta();
        tarjetaFiltros.setLayout(new BorderLayout(12, 10));

        JPanel filaBusqueda = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filaBusqueda.setOpaque(false);
        filaBusqueda.add(pUtil.crearEtiquetaCampo("Buscar por:"));
        cboCriterio = pUtil.crearCombo(new String[] { "Título", "Autor", "Categoría" });
        txtBusqueda = pUtil.crearCampoTexto(22);

        JButton btnBuscar = pUtil.crearBotonPrimario("Buscar", "Filtrar libros según el criterio elegido");
        JButton btnLimpiar = pUtil.crearBotonSecundario("Limpiar", "Borrar texto de búsqueda y mostrar todo");
        JButton btnRefrescar = pUtil.crearBotonSecundario("Refrescar", "Recargar el catálogo completo");

        btnBuscar.addActionListener(e -> ejecutarBusqueda());
        btnLimpiar.addActionListener(e -> limpiarBusqueda());
        btnRefrescar.addActionListener(e -> refrescar());

        filaBusqueda.add(cboCriterio);
        filaBusqueda.add(txtBusqueda);
        filaBusqueda.add(btnBuscar);
        filaBusqueda.add(btnLimpiar);
        filaBusqueda.add(btnRefrescar);

        JPanel filaAcciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filaAcciones.setOpaque(false);
        JButton btnNuevo = pUtil.crearBotonPrimario("Nuevo", "Registrar un nuevo título en el catálogo");
        JButton btnEditar = pUtil.crearBotonSecundario("Editar", "Modificar el libro seleccionado");
        JButton btnEliminar = pUtil.crearBotonPeligro("Eliminar", "Dar de baja el libro seleccionado");

        btnNuevo.addActionListener(e -> abrirDialogoLibro(null));
        btnEditar.addActionListener(e -> editarSeleccionado());
        btnEliminar.addActionListener(e -> eliminarSeleccionado());

        filaAcciones.add(btnNuevo);
        filaAcciones.add(btnEditar);
        filaAcciones.add(btnEliminar);

        tarjetaFiltros.add(filaBusqueda, BorderLayout.NORTH);
        tarjetaFiltros.add(filaAcciones, BorderLayout.SOUTH);
        add(tarjetaFiltros, BorderLayout.NORTH);

        // Tabla de catalogo
        JPanel tarjetaTabla = pUtil.crearTarjeta();
        tarjetaTabla.setLayout(new BorderLayout(0, 10));
        tarjetaTabla.add(pUtil.crearEtiquetaSeccion("Catálogo de libros registrados"), BorderLayout.NORTH);

        modeloTabla = pUtil.crearModeloSoloLectura(new String[] {
                "ID", "ISBN", "Título", "Autor", "Categoría", "Stock", "Disponibilidad"
        });
        tablaLibros = pUtil.crearTabla(modeloTabla);
        pUtil.alinearColumnaDerecha(tablaLibros, 0);
        pUtil.aplicarFuenteMonoColumna(tablaLibros, 1);
        pUtil.alinearColumnaDerecha(tablaLibros, 5);

        tarjetaTabla.add(pUtil.crearScrollTabla(tablaLibros), BorderLayout.CENTER);
        add(tarjetaTabla, BorderLayout.CENTER);
    }

    public final void refrescar() {
        pUtil.ejecutarSeguro(this, () -> cargarEnTabla(sistema.listarLibros()));
    }

    private void ejecutarBusqueda() {
        pUtil.ejecutarSeguro(this, () -> {
            String criterio = String.valueOf(cboCriterio.getSelectedItem());
            cargarEnTabla(sistema.buscarLibros(criterio, txtBusqueda.getText()));
        });
    }

    private void limpiarBusqueda() {
        txtBusqueda.setText("");
        cboCriterio.setSelectedIndex(0);
        refrescar();
    }

    private void editarSeleccionado() {
        Libro libro = obtenerLibroSeleccionado();
        if (libro == null) {
            pUtil.mostrarAdvertencia(this, "Seleccione un libro de la tabla para editar.");
            return;
        }
        abrirDialogoLibro(libro);
    }

    private void eliminarSeleccionado() {
        Libro libro = obtenerLibroSeleccionado();
        if (libro == null) {
            pUtil.mostrarAdvertencia(this, "Seleccione un libro de la tabla para eliminar.");
            return;
        }
        boolean ok = pUtil.confirmar(this, "¿Desea dar de baja el libro \"" + libro.getTitulo() + "\"?");
        if (!ok) {
            return;
        }
        pUtil.ejecutarSeguro(this, () -> {
            sistema.eliminarLibro(libro.getIdLibro());
            refrescar();
            pUtil.mostrarInfo(this, "Libro eliminado del catálogo correctamente.");
        });
    }

    private void abrirDialogoLibro(Libro libroEditar) {
        Window ventana = SwingUtilities.getWindowAncestor(this);
        dDialogoLibro dialogo = new dDialogoLibro(ventana, sistema, libroEditar, this::refrescar);
        dialogo.setVisible(true);
    }

    private Libro obtenerLibroSeleccionado() {
        int fila = tablaLibros.getSelectedRow();
        if (fila < 0 || fila >= librosMostrados.size()) {
            return null;
        }
        return librosMostrados.get(fila);
    }

    private void cargarEnTabla(List<Libro> libros) {
        this.librosMostrados = new ArrayList<>(libros);
        modeloTabla.setRowCount(0);
        for (Libro l : librosMostrados) {
            modeloTabla.addRow(new Object[] {
                    l.getIdLibro(),
                    l.getIsbn(),
                    l.getTitulo(),
                    l.getAutor(),
                    l.getCategoria(),
                    l.getStockDisponible(),
                    l.verificarDisponibilidad() ? "DISPONIBLE" : "AGOTADO"
            });
        }
    }

    /**
     * Dialogo modal con GridBagLayout para crear o editar un libro.
     */
    private static final class dDialogoLibro extends JDialog {

        private static final long serialVersionUID = 1L;

        private final transient SistemaBiblioteca sistema;
        private final Libro libroEditar;
        private final transient Runnable alGuardar;

        private JTextField txtIsbn;
        private JTextField txtTitulo;
        private JTextField txtAutor;
        private JTextField txtCategoria;
        private JTextField txtStock;

        dDialogoLibro(Window padre, SistemaBiblioteca sistema, Libro libroEditar, Runnable alGuardar) {
            super(padre, libroEditar == null ? "Registrar Nuevo Libro" : "Editar Libro", ModalityType.APPLICATION_MODAL);
            this.sistema = sistema;
            this.libroEditar = libroEditar;
            this.alGuardar = alGuardar;
            construirInterfaz();
            cargarDatos();
            pack();
            setResizable(false);
            setLocationRelativeTo(padre);
        }

        private void construirInterfaz() {
            getContentPane().setBackground(pUtil.COLOR_FONDO);
            setLayout(new BorderLayout(0, 12));

            JPanel formulario = pUtil.crearTarjeta();
            formulario.setLayout(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(7, 8, 7, 8);
            gbc.anchor = GridBagConstraints.WEST;
            gbc.fill = GridBagConstraints.HORIZONTAL;

            txtIsbn = pUtil.crearCampoTexto(24, true);
            txtTitulo = pUtil.crearCampoTexto(24);
            txtAutor = pUtil.crearCampoTexto(24);
            txtCategoria = pUtil.crearCampoTexto(24);
            txtStock = pUtil.crearCampoTexto(24, true);

            agregarFila(formulario, gbc, 0, "ISBN (10 o 13 dígitos):", txtIsbn);
            agregarFila(formulario, gbc, 1, "Título del libro:", txtTitulo);
            agregarFila(formulario, gbc, 2, "Autor:", txtAutor);
            agregarFila(formulario, gbc, 3, "Categoría:", txtCategoria);
            agregarFila(formulario, gbc, 4, "Stock disponible:", txtStock);

            JPanel contenedor = new JPanel(new BorderLayout());
            contenedor.setBackground(pUtil.COLOR_FONDO);
            contenedor.setBorder(BorderFactory.createEmptyBorder(14, 16, 4, 16));
            contenedor.add(formulario, BorderLayout.CENTER);
            add(contenedor, BorderLayout.CENTER);

            JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
            panelBotones.setBackground(pUtil.COLOR_FONDO);
            panelBotones.setBorder(BorderFactory.createEmptyBorder(0, 16, 8, 16));

            JButton btnCancelar = pUtil.crearBotonSecundario("Cancelar", "Descartar y cerrar");
            JButton btnGuardar = pUtil.crearBotonPrimario(
                    libroEditar == null ? "Registrar Libro" : "Guardar Cambios",
                    "Confirmar y guardar en el catálogo");

            btnCancelar.addActionListener(e -> dispose());
            btnGuardar.addActionListener(e -> guardar());

            panelBotones.add(btnCancelar);
            panelBotones.add(btnGuardar);
            add(panelBotones, BorderLayout.SOUTH);
        }

        private void agregarFila(JPanel panel, GridBagConstraints gbc, int fila, String etiqueta, JTextField campo) {
            gbc.gridx = 0;
            gbc.gridy = fila;
            gbc.weightx = 0.0;
            panel.add(pUtil.crearEtiquetaCampo(etiqueta), gbc);

            gbc.gridx = 1;
            gbc.weightx = 1.0;
            panel.add(campo, gbc);
        }

        private void cargarDatos() {
            if (libroEditar != null) {
                txtIsbn.setText(libroEditar.getIsbn());
                txtTitulo.setText(libroEditar.getTitulo());
                txtAutor.setText(libroEditar.getAutor());
                txtCategoria.setText(libroEditar.getCategoria());
                txtStock.setText(String.valueOf(libroEditar.getStockDisponible()));
            }
        }

        private void guardar() {
            pUtil.ejecutarSeguro(this, () -> {
                if (libroEditar == null) {
                    sistema.registrarLibro(
                            txtIsbn.getText(),
                            txtTitulo.getText(),
                            txtAutor.getText(),
                            txtCategoria.getText(),
                            txtStock.getText());
                    pUtil.mostrarInfo(this, "Libro registrado exitosamente.");
                } else {
                    sistema.actualizarLibro(
                            libroEditar.getIdLibro(),
                            txtIsbn.getText(),
                            txtTitulo.getText(),
                            txtAutor.getText(),
                            txtCategoria.getText(),
                            txtStock.getText());
                    pUtil.mostrarInfo(this, "Libro actualizado exitosamente.");
                }
                if (alGuardar != null) {
                    alGuardar.run();
                }
                dispose();
            });
        }
    }
}
