package Presentacion;

import Logica.Libro;
import Logica.ReporteLibrosSolicitados;
import Logica.SistemaBiblioteca;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.nio.file.Path;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Modulo de reportes analiticos (ranking de libros mas solicitados),
 * exportacion a texto UTF-8, bitacora y respaldos binarios (.dat).
 */
public final class pReportes extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient SistemaBiblioteca sistema;
    private ReporteLibrosSolicitados ultimoReporte;

    private JTextField txtFechaInicio;
    private JTextField txtFechaFin;
    private DefaultTableModel modeloRanking;
    private JTextArea txtVistaTexto;

    public pReportes(SistemaBiblioteca sistema) {
        this.sistema = sistema;
        inicializarComponentes();
    }

    private void inicializarComponentes() {
        setLayout(new BorderLayout(14, 14));
        setBackground(pUtil.COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // Panel superior de rango de fechas y botones separados
        JPanel tarjetaControles = pUtil.crearTarjeta();
        tarjetaControles.setLayout(new BorderLayout(12, 10));

        JPanel filaFechas = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filaFechas.setOpaque(false);
        filaFechas.add(pUtil.crearEtiquetaCampo("Desde (AAAA-MM-DD):"));
        txtFechaInicio = pUtil.crearCampoTexto(12, true);
        txtFechaInicio.setText(sistema.obtenerInicioPeriodoReporteIso());

        filaFechas.add(txtFechaInicio);
        filaFechas.add(pUtil.crearEtiquetaCampo("Hasta (AAAA-MM-DD):"));
        txtFechaFin = pUtil.crearCampoTexto(12, true);
        txtFechaFin.setText(sistema.obtenerFechaHoyIso());
        filaFechas.add(txtFechaFin);

        JButton btnGenerar = pUtil.crearBotonPrimario("Generar Ranking", "Calcular libros más solicitados en el rango");
        JButton btnLimpiar = pUtil.crearBotonSecundario("Limpiar", "Restablecer fechas por defecto y limpiar vista");

        btnGenerar.addActionListener(e -> generarRanking());
        btnLimpiar.addActionListener(e -> limpiarVista());

        filaFechas.add(btnGenerar);
        filaFechas.add(btnLimpiar);

        JPanel filaUtilidades = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filaUtilidades.setOpaque(false);
        JButton btnExportarTxt = pUtil.crearBotonSecundario("Exportar Reporte TXT", "Guardar el reporte actual en texto UTF-8");
        JButton btnVerBitacora = pUtil.crearBotonSecundario("Ver Bitácora", "Mostrar registro cronológico de eventos");
        JButton btnGuardarRespaldo = pUtil.crearBotonSecundario("Guardar Respaldo (.dat)", "Crear copia binaria de respaldo");
        JButton btnLeerRespaldo = pUtil.crearBotonSecundario("Leer Respaldo (.dat)", "Inspeccionar el contenido de un respaldo binario");

        btnExportarTxt.addActionListener(e -> exportarReporteTxt());
        btnVerBitacora.addActionListener(e -> mostrarBitacora());
        btnGuardarRespaldo.addActionListener(e -> guardarRespaldo());
        btnLeerRespaldo.addActionListener(e -> leerRespaldo());

        filaUtilidades.add(btnExportarTxt);
        filaUtilidades.add(btnVerBitacora);
        filaUtilidades.add(btnGuardarRespaldo);
        filaUtilidades.add(btnLeerRespaldo);

        tarjetaControles.add(filaFechas, BorderLayout.NORTH);
        tarjetaControles.add(filaUtilidades, BorderLayout.SOUTH);
        add(tarjetaControles, BorderLayout.NORTH);

        // Area central dividida: tabla de ranking arriba + visor monoespaciado abajo
        JPanel centro = new JPanel(new GridLayout(2, 1, 0, 14));
        centro.setOpaque(false);

        JPanel tarjetaRanking = pUtil.crearTarjeta();
        tarjetaRanking.setLayout(new BorderLayout(0, 10));
        tarjetaRanking.add(pUtil.crearEtiquetaSeccion("Ranking de libros más solicitados"), BorderLayout.NORTH);

        modeloRanking = pUtil.crearModeloSoloLectura(new String[] {
                "Pos.", "ISBN", "Título", "Autor", "Categoría", "Ejemplares", "Préstamos"
        });
        JTable tablaRanking = pUtil.crearTabla(modeloRanking);
        pUtil.alinearColumnaDerecha(tablaRanking, 0);
        pUtil.aplicarFuenteMonoColumna(tablaRanking, 1);
        pUtil.alinearColumnaDerecha(tablaRanking, 5);
        pUtil.alinearColumnaDerecha(tablaRanking, 6);

        tarjetaRanking.add(pUtil.crearScrollTabla(tablaRanking), BorderLayout.CENTER);
        centro.add(tarjetaRanking);

        JPanel tarjetaVisor = pUtil.crearTarjeta();
        tarjetaVisor.setLayout(new BorderLayout(0, 10));
        tarjetaVisor.add(pUtil.crearEtiquetaSeccion("Vista previa en texto plano (Consolas / UTF-8)"), BorderLayout.NORTH);

        txtVistaTexto = pUtil.crearAreaMonoespaciada(12, 85);
        JScrollPane scrollTexto = new JScrollPane(txtVistaTexto);
        scrollTexto.setBorder(BorderFactory.createLineBorder(pUtil.COLOR_BORDE, 1));
        tarjetaVisor.add(scrollTexto, BorderLayout.CENTER);
        centro.add(tarjetaVisor);

        add(centro, BorderLayout.CENTER);
    }

    public final void refrescar() {
        generarRanking();
    }

    private void generarRanking() {
        String inicio = txtFechaInicio.getText();
        String fin = txtFechaFin.getText();
        pUtil.ejecutarAsincrono(this, () -> sistema.generarReporteMasSolicitados(inicio, fin), reporte -> {
            this.ultimoReporte = reporte;
            modeloRanking.setRowCount(0);
            int posicion = 1;
            for (ReporteLibrosSolicitados.ItemRanking item : reporte.getRanking()) {
                Libro l = item.getLibro();
                modeloRanking.addRow(new Object[] {
                        posicion++,
                        l.getIsbn(),
                        l.getTitulo(),
                        l.getAutor(),
                        l.getCategoria(),
                        item.getTotalEjemplares(),
                        item.getTotalPrestamos()
                });
            }
            txtVistaTexto.setText(reporte.generarFormatoTexto());
            txtVistaTexto.setCaretPosition(0);
        });
    }

    private void limpiarVista() {
        txtFechaInicio.setText(sistema.obtenerInicioPeriodoReporteIso());
        txtFechaFin.setText(sistema.obtenerFechaHoyIso());
        modeloRanking.setRowCount(0);
        txtVistaTexto.setText("");
        ultimoReporte = null;
    }

    private void exportarReporteTxt() {
        if (ultimoReporte == null) {
            pUtil.mostrarAdvertencia(this, "Primero genere el ranking antes de exportar el reporte.");
            return;
        }
        Path destino = pUtil.seleccionarArchivoGuardar(
                this,
                "Exportar reporte de libros más solicitados",
                "reporte_libros_solicitados.txt",
                "txt",
                "Archivos de texto (*.txt)");
        if (destino == null) {
            return;
        }
        ReporteLibrosSolicitados reporteAExportar = this.ultimoReporte;
        pUtil.ejecutarAsincrono(this, () -> {
            sistema.exportarReporteTxt(reporteAExportar, destino);
            return destino;
        }, ruta -> pUtil.mostrarInfo(this, "Reporte exportado correctamente en:\n" + ruta.toAbsolutePath()));
    }

    private void mostrarBitacora() {
        pUtil.ejecutarAsincrono(this, sistema::leerBitacora, texto -> {
            txtVistaTexto.setText(texto);
            txtVistaTexto.setCaretPosition(0);
        });
    }

    private void guardarRespaldo() {
        Path destino = pUtil.seleccionarArchivoGuardar(
                this,
                "Guardar respaldo binario de la biblioteca",
                "respaldo_biblioteca.dat",
                "dat",
                "Archivo binario de respaldo (*.dat)");
        if (destino == null) {
            return;
        }
        pUtil.ejecutarAsincrono(this, () -> {
            sistema.guardarRespaldoBinario(destino);
            return destino;
        }, ruta -> pUtil.mostrarInfo(this, "Respaldo binario guardado exitosamente en:\n" + ruta.toAbsolutePath()));
    }

    private void leerRespaldo() {
        Path origen = pUtil.seleccionarArchivoAbrir(
                this,
                "Seleccionar archivo de respaldo binario",
                "dat",
                "Archivo binario de respaldo (*.dat)");
        if (origen == null) {
            return;
        }
        pUtil.ejecutarAsincrono(this, () -> sistema.leerResumenRespaldoBinario(origen), resumen -> {
            txtVistaTexto.setText(resumen);
            txtVistaTexto.setCaretPosition(0);
        });
    }
}
