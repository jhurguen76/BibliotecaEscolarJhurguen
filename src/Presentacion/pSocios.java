package Presentacion;

import Logica.Docente;
import Logica.Estudiante;
import Logica.SistemaBiblioteca;
import Logica.Socio;

import java.awt.BorderLayout;
import java.awt.CardLayout;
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
 * Modulo de gestion de socios lectores (Estudiantes y Docentes).
 */
public final class pSocios extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient SistemaBiblioteca sistema;
    private transient List<Socio> sociosMostrados;

    private JTextField txtBusqueda;
    private DefaultTableModel modeloTabla;
    private JTable tablaSocios;

    public pSocios(SistemaBiblioteca sistema) {
        this.sistema = sistema;
        this.sociosMostrados = new ArrayList<>();
        inicializarComponentes();
    }

    private void inicializarComponentes() {
        setLayout(new BorderLayout(14, 14));
        setBackground(pUtil.COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel tarjetaControles = pUtil.crearTarjeta();
        tarjetaControles.setLayout(new BorderLayout(12, 10));

        JPanel filaBusqueda = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filaBusqueda.setOpaque(false);
        filaBusqueda.add(pUtil.crearEtiquetaCampo("Buscar socio:"));
        txtBusqueda = pUtil.crearCampoTexto(24);
        JButton btnBuscar = pUtil.crearBotonPrimario("Buscar", "Buscar por nombre, CI, RUDE o ítem");
        JButton btnLimpiar = pUtil.crearBotonSecundario("Limpiar", "Limpiar filtro de búsqueda");
        JButton btnRefrescar = pUtil.crearBotonSecundario("Refrescar", "Recargar listado completo de socios");

        btnBuscar.addActionListener(e -> ejecutarBusqueda());
        btnLimpiar.addActionListener(e -> limpiarBusqueda());
        btnRefrescar.addActionListener(e -> refrescar());

        filaBusqueda.add(txtBusqueda);
        filaBusqueda.add(btnBuscar);
        filaBusqueda.add(btnLimpiar);
        filaBusqueda.add(btnRefrescar);

        JPanel filaAcciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filaAcciones.setOpaque(false);
        JButton btnNuevo = pUtil.crearBotonPrimario("Nuevo", "Registrar un nuevo estudiante o docente");
        JButton btnEditar = pUtil.crearBotonSecundario("Editar", "Modificar los datos del socio seleccionado");
        JButton btnVerFicha = pUtil.crearBotonSecundario("Ver Ficha", "Ver ficha detallada del socio");
        JButton btnActivar = pUtil.crearBotonSecundario("Activar", "Reactivar un socio inactivo");
        JButton btnDesactivar = pUtil.crearBotonSecundario("Desactivar", "Desactivar un socio activo");
        JButton btnEliminar = pUtil.crearBotonPeligro("Eliminar", "Eliminar socio sin historial de préstamos");

        btnNuevo.addActionListener(e -> abrirDialogoSocio(null));
        btnEditar.addActionListener(e -> editarSeleccionado());
        btnVerFicha.addActionListener(e -> verFichaSeleccionado());
        btnActivar.addActionListener(e -> cambiarEstadoSeleccionado(true));
        btnDesactivar.addActionListener(e -> cambiarEstadoSeleccionado(false));
        btnEliminar.addActionListener(e -> eliminarSeleccionado());

        filaAcciones.add(btnNuevo);
        filaAcciones.add(btnEditar);
        filaAcciones.add(btnVerFicha);
        filaAcciones.add(btnActivar);
        filaAcciones.add(btnDesactivar);
        filaAcciones.add(btnEliminar);

        tarjetaControles.add(filaBusqueda, BorderLayout.NORTH);
        tarjetaControles.add(filaAcciones, BorderLayout.SOUTH);
        add(tarjetaControles, BorderLayout.NORTH);

        JPanel tarjetaTabla = pUtil.crearTarjeta();
        tarjetaTabla.setLayout(new BorderLayout(0, 10));
        tarjetaTabla.add(pUtil.crearEtiquetaSeccion("Registro de socios (Estudiantes y Docentes)"), BorderLayout.NORTH);

        modeloTabla = pUtil.crearModeloSoloLectura(new String[] {
                "ID", "CI", "Nombre Completo", "Tipo", "Teléfono", "Detalle Académico", "Límite", "Estado"
        });
        tablaSocios = pUtil.crearTabla(modeloTabla);
        pUtil.alinearColumnaDerecha(tablaSocios, 0);
        pUtil.aplicarFuenteMonoColumna(tablaSocios, 1);
        pUtil.aplicarFuenteMonoColumna(tablaSocios, 4);
        pUtil.alinearColumnaDerecha(tablaSocios, 6);

        tarjetaTabla.add(pUtil.crearScrollTabla(tablaSocios), BorderLayout.CENTER);
        add(tarjetaTabla, BorderLayout.CENTER);
    }

    public final void refrescar() {
        pUtil.ejecutarSeguro(this, () -> cargarEnTabla(sistema.listarSocios()));
    }

    private void ejecutarBusqueda() {
        pUtil.ejecutarSeguro(this, () -> cargarEnTabla(sistema.buscarSocios(txtBusqueda.getText())));
    }

    private void limpiarBusqueda() {
        txtBusqueda.setText("");
        refrescar();
    }

    private void editarSeleccionado() {
        Socio socio = obtenerSocioSeleccionado();
        if (socio == null) {
            pUtil.mostrarAdvertencia(this, "Seleccione un socio de la tabla para editar.");
            return;
        }
        abrirDialogoSocio(socio);
    }

    private void verFichaSeleccionado() {
        Socio socio = obtenerSocioSeleccionado();
        if (socio == null) {
            pUtil.mostrarAdvertencia(this, "Seleccione un socio para visualizar su ficha.");
            return;
        }
        pUtil.ejecutarSeguro(this, () -> {
            String ficha = sistema.obtenerFichaCompletaSocio(socio.getIdSocio());
            pUtil.mostrarTextoEnDialogo(this, "Ficha del Socio — " + socio.getNombreCompleto(), ficha);
        });
    }

    private void cambiarEstadoSeleccionado(boolean activar) {
        Socio socio = obtenerSocioSeleccionado();
        if (socio == null) {
            pUtil.mostrarAdvertencia(this, "Seleccione un socio de la tabla.");
            return;
        }
        String accion = activar ? "activar" : "desactivar";
        if (!pUtil.confirmar(this, "¿Desea " + accion + " al socio \"" + socio.getNombreCompleto() + "\"?")) {
            return;
        }
        pUtil.ejecutarSeguro(this, () -> {
            sistema.cambiarEstadoSocio(socio.getIdSocio(), activar);
            refrescar();
            pUtil.mostrarInfo(this, "Estado del socio actualizado correctamente.");
        });
    }

    private void eliminarSeleccionado() {
        Socio socio = obtenerSocioSeleccionado();
        if (socio == null) {
            pUtil.mostrarAdvertencia(this, "Seleccione un socio de la tabla para eliminar.");
            return;
        }
        if (!pUtil.confirmar(this, "¿Desea eliminar permanentemente al socio \"" + socio.getNombreCompleto() + "\"?")) {
            return;
        }
        pUtil.ejecutarSeguro(this, () -> {
            sistema.eliminarSocio(socio.getIdSocio());
            refrescar();
            pUtil.mostrarInfo(this, "Socio eliminado correctamente.");
        });
    }

    private void abrirDialogoSocio(Socio socioEditar) {
        Window ventana = SwingUtilities.getWindowAncestor(this);
        dDialogoSocio dialogo = new dDialogoSocio(ventana, sistema, socioEditar, this::refrescar);
        dialogo.setVisible(true);
    }

    private Socio obtenerSocioSeleccionado() {
        int fila = tablaSocios.getSelectedRow();
        if (fila < 0 || fila >= sociosMostrados.size()) {
            return null;
        }
        return sociosMostrados.get(fila);
    }

    private void cargarEnTabla(List<Socio> socios) {
        this.sociosMostrados = new ArrayList<>(socios);
        modeloTabla.setRowCount(0);
        for (Socio s : sociosMostrados) {
            modeloTabla.addRow(new Object[] {
                    s.getIdSocio(),
                    s.getCi(),
                    s.getNombreCompleto(),
                    s.getTipoSocio(),
                    s.getTelefono(),
                    s.getDetalleEspecifico(),
                    s.obtenerLimitePrestamos(),
                    s.isEstadoActivo() ? "ACTIVO" : "INACTIVO"
            });
        }
    }

    /**
     * Dialogo modal con GridBagLayout y subpanel dinamico CardLayout para Estudiante o Docente.
     */
    private static final class dDialogoSocio extends JDialog {

        private static final long serialVersionUID = 1L;
        private static final String CARD_ESTUDIANTE = "ESTUDIANTE";
        private static final String CARD_DOCENTE = "DOCENTE";

        private final transient SistemaBiblioteca sistema;
        private final Socio socioEditar;
        private final transient Runnable alGuardar;

        private JComboBox<String> cboTipo;
        private JTextField txtCi;
        private JTextField txtNombre;
        private JTextField txtTelefono;

        private CardLayout cardEspecifico;
        private JPanel panelEspecifico;

        private JTextField txtRude;
        private JTextField txtCurso;
        private JTextField txtParalelo;

        private JTextField txtItem;
        private JTextField txtEspecialidad;

        dDialogoSocio(Window padre, SistemaBiblioteca sistema, Socio socioEditar, Runnable alGuardar) {
            super(padre, socioEditar == null ? "Registrar Nuevo Socio" : "Editar Socio", ModalityType.APPLICATION_MODAL);
            this.sistema = sistema;
            this.socioEditar = socioEditar;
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

            JPanel tarjeta = pUtil.crearTarjeta();
            tarjeta.setLayout(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(7, 8, 7, 8);
            gbc.anchor = GridBagConstraints.WEST;
            gbc.fill = GridBagConstraints.HORIZONTAL;

            cboTipo = pUtil.crearCombo(new String[] { CARD_ESTUDIANTE, CARD_DOCENTE });
            txtCi = pUtil.crearCampoTexto(24, true);
            txtNombre = pUtil.crearCampoTexto(24);
            txtTelefono = pUtil.crearCampoTexto(24, true);

            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 0.0;
            tarjeta.add(pUtil.crearEtiquetaCampo("Tipo de socio:"), gbc);
            gbc.gridx = 1;
            gbc.weightx = 1.0;
            tarjeta.add(cboTipo, gbc);

            agregarFila(tarjeta, gbc, 1, "Cédula de Identidad (CI):", txtCi);
            agregarFila(tarjeta, gbc, 2, "Nombre completo:", txtNombre);
            agregarFila(tarjeta, gbc, 3, "Teléfono:", txtTelefono);

            // Subpanel dinamico para campos de Estudiante o Docente
            cardEspecifico = new CardLayout();
            panelEspecifico = new JPanel(cardEspecifico);
            panelEspecifico.setOpaque(false);

            JPanel panelEstudiante = new JPanel(new GridBagLayout());
            panelEstudiante.setOpaque(false);
            GridBagConstraints gEst = new GridBagConstraints();
            gEst.insets = new Insets(7, 0, 7, 0);
            gEst.anchor = GridBagConstraints.WEST;
            gEst.fill = GridBagConstraints.HORIZONTAL;

            txtRude = pUtil.crearCampoTexto(24, true);
            txtCurso = pUtil.crearCampoTexto(24);
            txtParalelo = pUtil.crearCampoTexto(24, true);

            agregarFilaSubpanel(panelEstudiante, gEst, 0, "Código RUDE:", txtRude);
            agregarFilaSubpanel(panelEstudiante, gEst, 1, "Curso:", txtCurso);
            agregarFilaSubpanel(panelEstudiante, gEst, 2, "Paralelo:", txtParalelo);

            JPanel panelDocente = new JPanel(new GridBagLayout());
            panelDocente.setOpaque(false);
            GridBagConstraints gDoc = new GridBagConstraints();
            gDoc.insets = new Insets(7, 0, 7, 0);
            gDoc.anchor = GridBagConstraints.WEST;
            gDoc.fill = GridBagConstraints.HORIZONTAL;

            txtItem = pUtil.crearCampoTexto(24, true);
            txtEspecialidad = pUtil.crearCampoTexto(24);

            agregarFilaSubpanel(panelDocente, gDoc, 0, "Ítem docente:", txtItem);
            agregarFilaSubpanel(panelDocente, gDoc, 1, "Especialidad:", txtEspecialidad);

            panelEspecifico.add(panelEstudiante, CARD_ESTUDIANTE);
            panelEspecifico.add(panelDocente, CARD_DOCENTE);

            gbc.gridx = 0;
            gbc.gridy = 4;
            gbc.gridwidth = 2;
            gbc.weightx = 1.0;
            tarjeta.add(panelEspecifico, gbc);

            cboTipo.addActionListener(e -> {
                String seleccionado = String.valueOf(cboTipo.getSelectedItem());
                cardEspecifico.show(panelEspecifico, seleccionado);
                pack();
            });

            JPanel contenedor = new JPanel(new BorderLayout());
            contenedor.setBackground(pUtil.COLOR_FONDO);
            contenedor.setBorder(BorderFactory.createEmptyBorder(14, 16, 4, 16));
            contenedor.add(tarjeta, BorderLayout.CENTER);
            add(contenedor, BorderLayout.CENTER);

            JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
            panelBotones.setBackground(pUtil.COLOR_FONDO);
            panelBotones.setBorder(BorderFactory.createEmptyBorder(0, 16, 8, 16));

            JButton btnCancelar = pUtil.crearBotonSecundario("Cancelar", "Cerrar sin guardar");
            JButton btnGuardar = pUtil.crearBotonPrimario(
                    socioEditar == null ? "Registrar Socio" : "Guardar Cambios",
                    "Guardar información del socio");

            btnCancelar.addActionListener(e -> dispose());
            btnGuardar.addActionListener(e -> guardar());

            panelBotones.add(btnCancelar);
            panelBotones.add(btnGuardar);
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

        private void agregarFilaSubpanel(JPanel panel, GridBagConstraints gbc, int fila, String etiqueta, JTextField campo) {
            gbc.gridx = 0;
            gbc.gridy = fila;
            gbc.weightx = 0.0;
            gbc.insets = new Insets(7, 0, 7, 14);
            panel.add(pUtil.crearEtiquetaCampo(etiqueta), gbc);

            gbc.gridx = 1;
            gbc.weightx = 1.0;
            gbc.insets = new Insets(7, 0, 7, 0);
            panel.add(campo, gbc);
        }

        private void cargarDatos() {
            if (socioEditar == null) {
                cardEspecifico.show(panelEspecifico, CARD_ESTUDIANTE);
                return;
            }
            txtCi.setText(socioEditar.getCi());
            txtNombre.setText(socioEditar.getNombreCompleto());
            txtTelefono.setText(socioEditar.getTelefono());
            cboTipo.setEnabled(false);

            if (socioEditar instanceof Estudiante est) {
                cboTipo.setSelectedItem(CARD_ESTUDIANTE);
                cardEspecifico.show(panelEspecifico, CARD_ESTUDIANTE);
                txtRude.setText(est.getRude());
                txtCurso.setText(est.getCurso());
                txtParalelo.setText(est.getParalelo());
            } else if (socioEditar instanceof Docente doc) {
                cboTipo.setSelectedItem(CARD_DOCENTE);
                cardEspecifico.show(panelEspecifico, CARD_DOCENTE);
                txtItem.setText(doc.getItem());
                txtEspecialidad.setText(doc.getEspecialidad());
            }
        }

        private void guardar() {
            pUtil.ejecutarSeguro(this, () -> {
                boolean esEstudiante = CARD_ESTUDIANTE.equals(cboTipo.getSelectedItem());
                if (socioEditar == null) {
                    if (esEstudiante) {
                        sistema.registrarEstudiante(
                                txtCi.getText(), txtNombre.getText(), txtTelefono.getText(),
                                txtRude.getText(), txtCurso.getText(), txtParalelo.getText());
                    } else {
                        sistema.registrarDocente(
                                txtCi.getText(), txtNombre.getText(), txtTelefono.getText(),
                                txtItem.getText(), txtEspecialidad.getText());
                    }
                    pUtil.mostrarInfo(this, "Socio registrado exitosamente.");
                } else {
                    if (esEstudiante) {
                        sistema.actualizarEstudiante(
                                socioEditar.getIdSocio(),
                                txtCi.getText(), txtNombre.getText(), txtTelefono.getText(),
                                txtRude.getText(), txtCurso.getText(), txtParalelo.getText());
                    } else {
                        sistema.actualizarDocente(
                                socioEditar.getIdSocio(),
                                txtCi.getText(), txtNombre.getText(), txtTelefono.getText(),
                                txtItem.getText(), txtEspecialidad.getText());
                    }
                    pUtil.mostrarInfo(this, "Datos del socio actualizados correctamente.");
                }
                if (alGuardar != null) {
                    alGuardar.run();
                }
                dispose();
            });
        }
    }
}
