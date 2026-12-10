package Presentacion;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.Border;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * Utilidades de estilo, componentes Swing y manejo centralizado de errores
 * con estetica minimalista de biblioteca clasica.
 */
public final class pUtil {

    // Paleta institucional azul marino y blanco
    public static final Color COLOR_FONDO = new Color(244, 246, 249);             // #F4F6F9 gris azulado muy suave
    public static final Color COLOR_TARJETA = Color.WHITE;                        // #FFFFFF blanco puro
    public static final Color COLOR_BORDE = new Color(214, 222, 232);             // #D6DEE8 borde azul-gris suave
    public static final Color COLOR_SIDEBAR = new Color(27, 54, 93);              // #1B365D azul marino oscuro
    public static final Color COLOR_SIDEBAR_HOVER = new Color(44, 82, 130);       // #2C5282 azul medio al pasar el mouse
    public static final Color COLOR_ACENTO = new Color(49, 130, 206);             // #3182CE azul acento para botones primarios y modulo activo
    public static final Color COLOR_ACENTO_HOVER = new Color(37, 99, 175);        // #2563AF azul acento hover
    public static final Color COLOR_PELIGRO = new Color(185, 28, 28);             // #B91C1C rojo para acciones destructivas y alertas
    public static final Color COLOR_PELIGRO_HOVER = new Color(153, 27, 27);       // #991B1B rojo hover
    public static final Color COLOR_EXITO = new Color(31, 122, 92);               // #1F7A5C verde exito (badge MySQL conectado)
    public static final Color COLOR_TEXTO = new Color(30, 41, 59);                // #1E293B azul pizarra oscuro
    public static final Color COLOR_TEXTO_SECUNDARIO = new Color(100, 116, 139);  // #64748B gris azulado secundario
    public static final Color COLOR_TEXTO_SIDEBAR = Color.WHITE;                  // #FFFFFF texto blanco en barra lateral
    public static final Color COLOR_FILA_CEBRA = new Color(248, 250, 252);        // #F8FAFC fila alterna muy clara
    public static final Color COLOR_SELECCION = new Color(219, 234, 254);         // #DBEAFE celeste claro de seleccion en tablas
    public static final Color COLOR_BOTON_SEC = new Color(238, 242, 247);         // #EEF2F7 fondo boton secundario
    public static final Color COLOR_BOTON_SEC_HOVER = new Color(219, 228, 240);   // #DBE4F0 hover boton secundario

    // Tipografias limpias
    public static final Font FUENTE_TITULO = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font FUENTE_SUBTITULO = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FUENTE_NORMAL = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FUENTE_NEGRITA = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FUENTE_PEQUENA = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FUENTE_KPI = new Font("Segoe UI", Font.BOLD, 26);
    public static final Font FUENTE_MONO = new Font("Consolas", Font.PLAIN, 13);
    public static final Font FUENTE_MONO_REPORTE = new Font("Consolas", Font.PLAIN, 12);

    private pUtil() {
    }

    public static Border crearBordeTarjeta() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDE, 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16));
    }

    public static JPanel crearTarjeta() {
        JPanel panel = new JPanel();
        panel.setBackground(COLOR_TARJETA);
        panel.setBorder(crearBordeTarjeta());
        return panel;
    }

    public static JLabel crearEtiquetaSeccion(String texto) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(FUENTE_SUBTITULO);
        lbl.setForeground(COLOR_TEXTO);
        return lbl;
    }

    public static JLabel crearEtiquetaCampo(String texto) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(FUENTE_NEGRITA);
        lbl.setForeground(COLOR_TEXTO);
        return lbl;
    }

    public static JTextField crearCampoTexto(int columnas) {
        return crearCampoTexto(columnas, false);
    }

    public static JTextField crearCampoTexto(int columnas, boolean monoespaciado) {
        JTextField campo = new JTextField(columnas);
        campo.setFont(monoespaciado ? FUENTE_MONO : FUENTE_NORMAL);
        campo.setForeground(COLOR_TEXTO);
        campo.setBackground(Color.WHITE);
        campo.setCaretColor(COLOR_TEXTO);
        campo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDE, 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        Dimension pref = campo.getPreferredSize();
        campo.setPreferredSize(new Dimension(Math.max(pref.width, 160), 36));
        campo.setMinimumSize(new Dimension(110, 36));
        return campo;
    }

    public static <T> JComboBox<T> crearCombo() {
        JComboBox<T> combo = new JComboBox<>();
        estilizarCombo(combo);
        return combo;
    }

    public static <T> JComboBox<T> crearCombo(T[] elementos) {
        JComboBox<T> combo = new JComboBox<>(elementos);
        estilizarCombo(combo);
        return combo;
    }

    private static <T> void estilizarCombo(JComboBox<T> combo) {
        combo.setFont(FUENTE_NORMAL);
        combo.setForeground(COLOR_TEXTO);
        combo.setBackground(Color.WHITE);
        Dimension pref = combo.getPreferredSize();
        combo.setPreferredSize(new Dimension(Math.max(pref.width, 150), 36));
        combo.setMinimumSize(new Dimension(120, 36));
    }

    public static JButton crearBotonPrimario(String texto, String tooltip) {
        return crearBoton(texto, tooltip, COLOR_ACENTO, COLOR_ACENTO_HOVER, Color.WHITE, null);
    }

    public static JButton crearBotonSecundario(String texto, String tooltip) {
        return crearBoton(texto, tooltip, COLOR_BOTON_SEC, COLOR_BOTON_SEC_HOVER, COLOR_TEXTO, COLOR_BORDE);
    }

    public static JButton crearBotonPeligro(String texto, String tooltip) {
        return crearBoton(texto, tooltip, COLOR_PELIGRO, COLOR_PELIGRO_HOVER, Color.WHITE, null);
    }

    private static JButton crearBoton(String texto, String tooltip, Color base, Color hover,
            Color textoColor, Color bordeColor) {
        JButton btn = new JButton(texto);
        btn.setFont(FUENTE_NEGRITA);
        btn.setForeground(textoColor);
        btn.setBackground(base);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setToolTipText(tooltip);
        btn.setMargin(new Insets(0, 14, 0, 14));
        if (bordeColor != null) {
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(bordeColor, 1),
                    BorderFactory.createEmptyBorder(7, 14, 7, 14)));
        } else {
            btn.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        }
        btn.setPreferredSize(new Dimension(Math.max(btn.getPreferredSize().width, 96), 36));

        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(hover);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(base);
            }
        });
        return btn;
    }

    public static DefaultTableModel crearModeloSoloLectura(String[] columnas) {
        return new DefaultTableModel(columnas, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable crearTabla(DefaultTableModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setFont(FUENTE_NORMAL);
        tabla.setRowHeight(30);
        tabla.setFillsViewportHeight(true);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setShowHorizontalLines(true);
        tabla.setShowVerticalLines(false);
        tabla.setGridColor(COLOR_BORDE);
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setSelectionBackground(COLOR_SELECCION);
        tabla.setSelectionForeground(COLOR_TEXTO);
        tabla.getTableHeader().setReorderingAllowed(false);

        JTableHeader header = tabla.getTableHeader();
        header.setFont(FUENTE_NEGRITA);
        header.setBackground(COLOR_SIDEBAR);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 34));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDE));

        DefaultTableCellRenderer renderizador = new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : COLOR_FILA_CEBRA);
                    c.setForeground(COLOR_TEXTO);
                } else {
                    c.setBackground(COLOR_SELECCION);
                    c.setForeground(COLOR_TEXTO);
                }
                if (c instanceof JLabel lbl) {
                    lbl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                }
                return c;
            }
        };
        tabla.setDefaultRenderer(Object.class, renderizador);
        return tabla;
    }

    public static JScrollPane crearScrollTabla(JTable tabla) {
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(COLOR_BORDE, 1));
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
    }

    public static JTextArea crearAreaMonoespaciada(int filas, int columnas) {
        JTextArea area = new JTextArea(filas, columnas);
        area.setFont(FUENTE_MONO_REPORTE);
        area.setForeground(COLOR_TEXTO);
        area.setBackground(Color.WHITE);
        area.setEditable(false);
        area.setLineWrap(false);
        area.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        return area;
    }

    public static void mostrarTextoEnDialogo(Component padre, String titulo, String contenido) {
        Window ventana = padre instanceof Window w ? w : javax.swing.SwingUtilities.getWindowAncestor(padre);
        JDialog dialogo = new JDialog(ventana, titulo, JDialog.ModalityType.APPLICATION_MODAL);
        dialogo.getContentPane().setBackground(COLOR_FONDO);
        dialogo.setLayout(new java.awt.BorderLayout(12, 12));

        JTextArea area = crearAreaMonoespaciada(22, 74);
        area.setText(contenido);
        area.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(12, 12, 0, 12),
                BorderFactory.createLineBorder(COLOR_BORDE, 1)));
        dialogo.add(scroll, java.awt.BorderLayout.CENTER);

        JPanel pie = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 12, 10));
        pie.setBackground(COLOR_FONDO);
        JButton btnCerrar = crearBotonPrimario("Cerrar", "Cerrar esta ventana");
        btnCerrar.addActionListener(e -> dialogo.dispose());
        pie.add(btnCerrar);
        dialogo.add(pie, java.awt.BorderLayout.SOUTH);

        dialogo.pack();
        dialogo.setLocationRelativeTo(ventana);
        dialogo.setVisible(true);
    }

    public static Path seleccionarArchivoGuardar(Component padre, String titulo, String nombreSugerido,
            String extension, String descripcionFiltro) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(titulo);
        chooser.setSelectedFile(new File(nombreSugerido));
        chooser.setFileFilter(new FileNameExtensionFilter(descripcionFiltro, extension));
        int opcion = chooser.showSaveDialog(padre);
        if (opcion == JFileChooser.APPROVE_OPTION && chooser.getSelectedFile() != null) {
            return chooser.getSelectedFile().toPath();
        }
        return null;
    }

    public static Path seleccionarArchivoAbrir(Component padre, String titulo,
            String extension, String descripcionFiltro) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(titulo);
        chooser.setFileFilter(new FileNameExtensionFilter(descripcionFiltro, extension));
        int opcion = chooser.showOpenDialog(padre);
        if (opcion == JFileChooser.APPROVE_OPTION && chooser.getSelectedFile() != null) {
            return chooser.getSelectedFile().toPath();
        }
        return null;
    }

    public static void mostrarInfo(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Biblioteca Escolar", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void mostrarAdvertencia(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Atención", JOptionPane.WARNING_MESSAGE);
    }

    public static void mostrarError(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirmar(Component padre, String mensaje) {
        int respuesta = JOptionPane.showConfirmDialog(
                padre, mensaje, "Confirmar acción", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return respuesta == JOptionPane.YES_OPTION;
    }

    public static void ejecutarSeguro(Component padre, Runnable accion) {
        try {
            accion.run();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            mostrarAdvertencia(padre, ex.getMessage());
        } catch (Exception ex) {
            mostrarError(padre, "Ocurrió un error inesperado: " + ex.getMessage());
        }
    }

    public static <T> void ejecutarAsincrono(Component padre, Supplier<T> tarea, Consumer<T> alCompletar) {
        if (padre != null) {
            padre.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override
            protected T doInBackground() {
                return tarea.get();
            }

            @Override
            protected void done() {
                if (padre != null) {
                    padre.setCursor(Cursor.getDefaultCursor());
                }
                try {
                    T resultado = get();
                    if (alCompletar != null) {
                        alCompletar.accept(resultado);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    mostrarError(padre, "La operación fue interrumpida.");
                } catch (ExecutionException ex) {
                    Throwable causa = ex.getCause();
                    if (causa instanceof IllegalArgumentException || causa instanceof IllegalStateException) {
                        mostrarAdvertencia(padre, causa.getMessage());
                    } else {
                        mostrarError(padre, "Error al procesar la operación: "
                                + (causa != null ? causa.getMessage() : ex.getMessage()));
                    }
                }
            }
        };
        worker.execute();
    }

    public static void alinearColumnaDerecha(JTable tabla, int indiceColumna) {
        DefaultTableCellRenderer derecha = new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : COLOR_FILA_CEBRA);
                    c.setForeground(COLOR_TEXTO);
                } else {
                    c.setBackground(COLOR_SELECCION);
                    c.setForeground(COLOR_TEXTO);
                }
                if (c instanceof JLabel lbl) {
                    lbl.setHorizontalAlignment(SwingConstants.RIGHT);
                    lbl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 10));
                    lbl.setFont(FUENTE_MONO);
                }
                return c;
            }
        };
        tabla.getColumnModel().getColumn(indiceColumna).setCellRenderer(derecha);
    }

    public static void aplicarFuenteMonoColumna(JTable tabla, int indiceColumna) {
        DefaultTableCellRenderer mono = new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : COLOR_FILA_CEBRA);
                    c.setForeground(COLOR_TEXTO);
                } else {
                    c.setBackground(COLOR_SELECCION);
                    c.setForeground(COLOR_TEXTO);
                }
                if (c instanceof JLabel lbl) {
                    lbl.setFont(FUENTE_MONO);
                    lbl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                }
                return c;
            }
        };
        tabla.getColumnModel().getColumn(indiceColumna).setCellRenderer(mono);
    }
}
