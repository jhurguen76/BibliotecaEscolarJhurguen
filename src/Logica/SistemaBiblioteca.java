package Logica;

import Datos.dArchivoTexto;
import Datos.dConexion;
import Datos.dRepositorioBinario;
import Datos.daoDevolucion;
import Datos.daoLibro;
import Datos.daoMulta;
import Datos.daoPrestamo;
import Datos.daoSocio;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Fachada y coordinador central del Sistema de Gestion de Biblioteca Escolar.
 * Es el unico punto de comunicacion entre la capa Presentacion y la capa Datos (MySQL + archivos).
 */
public class SistemaBiblioteca {

    private static final DateTimeFormatter FORMATO_ISO = DateTimeFormatter.ISO_LOCAL_DATE;

    /**
     * Resumen consolidado de indicadores para el panel principal.
     */
    public static class ResumenDashboard {
        private final int totalTitulos;
        private final int totalEjemplaresDisponibles;
        private final int sociosActivos;
        private final int prestamosActivos;
        private final int prestamosVencidos;
        private final int multasPendientes;
        private final double montoMultasPendientes;

        public ResumenDashboard(int totalTitulos, int totalEjemplaresDisponibles, int sociosActivos,
                int prestamosActivos, int prestamosVencidos, int multasPendientes, double montoMultasPendientes) {
            this.totalTitulos = totalTitulos;
            this.totalEjemplaresDisponibles = totalEjemplaresDisponibles;
            this.sociosActivos = sociosActivos;
            this.prestamosActivos = prestamosActivos;
            this.prestamosVencidos = prestamosVencidos;
            this.multasPendientes = multasPendientes;
            this.montoMultasPendientes = montoMultasPendientes;
        }

        public int getTotalTitulos() {
            return totalTitulos;
        }

        public int getTotalEjemplaresDisponibles() {
            return totalEjemplaresDisponibles;
        }

        public int getSociosActivos() {
            return sociosActivos;
        }

        public int getPrestamosActivos() {
            return prestamosActivos;
        }

        public int getPrestamosVencidos() {
            return prestamosVencidos;
        }

        public int getMultasPendientes() {
            return multasPendientes;
        }

        public double getMontoMultasPendientes() {
            return montoMultasPendientes;
        }
    }

    /**
     * Resultado de simulacion de devolucion y calculo de multa previa a confirmar.
     */
    public static class VistaPreviaDevolucion {
        private final int diasRetraso;
        private final double montoCalculado;
        private final String resumenTexto;

        public VistaPreviaDevolucion(int diasRetraso, double montoCalculado, String resumenTexto) {
            this.diasRetraso = diasRetraso;
            this.montoCalculado = montoCalculado;
            this.resumenTexto = resumenTexto;
        }

        public int getDiasRetraso() {
            return diasRetraso;
        }

        public double getMontoCalculado() {
            return montoCalculado;
        }

        public String getResumenTexto() {
            return resumenTexto;
        }
    }

    // Atributos exactos del diagrama UML
    private String nombreBiblioteca;
    private List<Libro> catalogoLibros;
    private List<Socio> listaSocios;
    private List<Prestamo> historialPrestamos;

    // Colaboradores de la capa Datos (MySQL + utilidades TXT/BIN)
    private final daoLibro daoLibro;
    private final daoSocio daoSocio;
    private final daoPrestamo daoPrestamo;
    private final daoDevolucion daoDevolucion;
    private final daoMulta daoMulta;
    private final dRepositorioBinario repositorioBinario;
    private final dArchivoTexto archivoTexto;
    private String advertenciaInicio;

    public SistemaBiblioteca() {
        this("Biblioteca Escolar — Unidad Educativa");
    }

    public SistemaBiblioteca(String nombreBiblioteca) {
        setNombreBiblioteca(nombreBiblioteca);
        this.daoLibro = new daoLibro();
        this.daoSocio = new daoSocio();
        this.daoPrestamo = new daoPrestamo();
        this.daoDevolucion = new daoDevolucion();
        this.daoMulta = new daoMulta();
        this.repositorioBinario = new dRepositorioBinario();
        this.archivoTexto = new dArchivoTexto();
        this.catalogoLibros = new ArrayList<>();
        this.listaSocios = new ArrayList<>();
        this.historialPrestamos = new ArrayList<>();
        inicializarDesdeMySQL();
    }

    public String getNombreBiblioteca() {
        return nombreBiblioteca;
    }

    public final void setNombreBiblioteca(String nombreBiblioteca) {
        if (nombreBiblioteca == null || nombreBiblioteca.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la biblioteca es obligatorio.");
        }
        this.nombreBiblioteca = nombreBiblioteca.trim();
    }

    public String getAdvertenciaInicio() {
        return advertenciaInicio;
    }

    public boolean probarConexionBD() {
        return dConexion.probarConexion();
    }

    public String obtenerDetalleConexionBD() {
        return dConexion.probarConexionDetalle();
    }

    private void inicializarDesdeMySQL() {
        if (!dConexion.probarConexion()) {
            this.advertenciaInicio = "No se pudo conectar a MySQL (db_biblioteca_escolar en localhost:3306).\n"
                    + "Verifique que XAMPP/MySQL esté iniciado y que haya ejecutado sql/db_biblioteca_escolar.sql.\n"
                    + "Puede usar el botón 'Probar Conexión BD' del menú lateral cuando el servidor esté listo.";
            archivoTexto.registrarEvento("ADVERTENCIA: Inicio sin conexión a MySQL.");
            return;
        }
        try {
            sincronizarCacheDesdeBD();
            archivoTexto.registrarEvento("Conexión establecida con MySQL (db_biblioteca_escolar). Registros cargados: "
                    + catalogoLibros.size() + " libros, "
                    + listaSocios.size() + " socios, "
                    + historialPrestamos.size() + " préstamos.");
        } catch (SQLException ex) {
            this.advertenciaInicio = "Se conectó a MySQL pero ocurrió un error al cargar los datos iniciales: "
                    + ex.getMessage();
            archivoTexto.registrarEvento("ADVERTENCIA al cargar datos desde MySQL: " + ex.getMessage());
        }
    }

    private void sincronizarCacheDesdeBD() throws SQLException {
        this.catalogoLibros = new ArrayList<>(daoLibro.listarActivos());
        this.listaSocios = new ArrayList<>(daoSocio.listarTodos());
        this.historialPrestamos = new ArrayList<>(daoPrestamo.listarTodos());
    }

    // =========================================================================
    // METODOS DEL DIAGRAMA UML
    // =========================================================================

    public List<Libro> buscarPorTitulo(String titulo) {
        try {
            return Collections.unmodifiableList(daoLibro.buscarPorTitulo(titulo));
        } catch (SQLException ex) {
            throw envolverErrorBD("buscar libros por título", ex);
        }
    }

    public List<Libro> buscarPorAutor(String autor) {
        try {
            return Collections.unmodifiableList(daoLibro.buscarPorAutor(autor));
        } catch (SQLException ex) {
            throw envolverErrorBD("buscar libros por autor", ex);
        }
    }

    public List<Libro> buscarPorCategoria(String categoria) {
        try {
            return Collections.unmodifiableList(daoLibro.buscarPorCategoria(categoria));
        } catch (SQLException ex) {
            throw envolverErrorBD("buscar libros por categoría", ex);
        }
    }

    public void registrarPrestamo(Prestamo prestamo) {
        if (prestamo == null) {
            throw new IllegalArgumentException("El préstamo no puede ser nulo.");
        }
        Socio socio = prestamo.getSocio();
        if (socio == null) {
            throw new IllegalArgumentException("Debe seleccionar un socio para registrar el préstamo.");
        }
        if (prestamo.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("Debe agregar al menos un libro al préstamo.");
        }
        if (prestamo.getFechaDevolucionPrevista().isBefore(prestamo.getFechaPrestamo())) {
            throw new IllegalArgumentException(
                    "La fecha de devolución prevista no puede ser anterior a la fecha de préstamo.");
        }

        try {
            Socio socioReal = daoSocio.buscarPorId(socio.getIdSocio());
            if (socioReal == null) {
                throw new IllegalArgumentException("El socio seleccionado no existe en la base de datos.");
            }
            if (!socioReal.isEstadoActivo()) {
                throw new IllegalStateException(
                        "El socio \"" + socioReal.getNombreCompleto()
                                + "\" se encuentra INACTIVO y no puede retirar libros.");
            }
            if (daoMulta.tieneMultasPendientesSocio(socioReal.getIdSocio())) {
                throw new IllegalStateException(
                        "El socio \"" + socioReal.getNombreCompleto()
                                + "\" tiene multas pendientes de pago. Regularice la deuda antes de realizar un nuevo préstamo.");
            }
            int activosSocio = daoPrestamo.contarActivosPorSocio(socioReal.getIdSocio());
            int limite = socioReal.obtenerLimitePrestamos();
            if (activosSocio >= limite) {
                throw new IllegalStateException(
                        "El socio \"" + socioReal.getNombreCompleto() + "\" (" + socioReal.getTipoSocio()
                                + ") alcanzó su límite máximo de " + limite + " préstamo(s) simultáneo(s).");
            }

            prestamo.setSocio(socioReal);
            int nuevoId = daoPrestamo.registrarConTransaccion(prestamo);
            sincronizarCacheDesdeBD();
            archivoTexto.registrarEvento("Préstamo #" + nuevoId + " registrado en MySQL para "
                    + socioReal.getNombreCompleto() + " (" + prestamo.getTotalEjemplares() + " ejemplar/es).");
        } catch (SQLException ex) {
            throw envolverErrorBD("registrar el préstamo", ex);
        }
    }

    public ReporteLibrosSolicitados generarReporteMasSolicitados() {
        LocalDate hoy = LocalDate.now();
        LocalDate haceTreintaDias = hoy.minusDays(30);
        return generarReporteMasSolicitados(haceTreintaDias, hoy);
    }

    public ReporteLibrosSolicitados generarReporteMasSolicitados(LocalDate fechaInicio, LocalDate fechaFin) {
        try {
            this.historialPrestamos = new ArrayList<>(daoPrestamo.listarTodos());
        } catch (SQLException ex) {
            throw envolverErrorBD("consultar el historial de préstamos para el reporte", ex);
        }
        ReporteLibrosSolicitados reporte = new ReporteLibrosSolicitados(fechaInicio, fechaFin);
        reporte.procesarRanking(historialPrestamos);
        return reporte;
    }

    public ReporteLibrosSolicitados generarReporteMasSolicitados(String fechaInicioTexto, String fechaFinTexto) {
        LocalDate inicio = parsearFecha(fechaInicioTexto, "Fecha de inicio");
        LocalDate fin = parsearFecha(fechaFinTexto, "Fecha de fin");
        return generarReporteMasSolicitados(inicio, fin);
    }

    // =========================================================================
    // FACHADA PARA DASHBOARD
    // =========================================================================

    public ResumenDashboard obtenerResumenDashboard() {
        try {
            sincronizarCacheDesdeBD();
        } catch (SQLException ex) {
            throw envolverErrorBD("cargar el resumen del panel principal", ex);
        }

        int titulosActivos = catalogoLibros.size();
        int ejemplaresDisponibles = 0;
        for (Libro l : catalogoLibros) {
            ejemplaresDisponibles += l.getStockDisponible();
        }

        int sociosActivos = 0;
        for (Socio s : listaSocios) {
            if (s.isEstadoActivo()) {
                sociosActivos++;
            }
        }

        LocalDate hoy = LocalDate.now();
        int prestamosActivos = 0;
        int prestamosVencidos = 0;
        int multasPendientes = 0;
        double montoPendiente = 0.0;

        for (Prestamo p : historialPrestamos) {
            if (Prestamo.ESTADO_ACTIVO.equals(p.getEstado())) {
                prestamosActivos++;
                if (p.estaVencido(hoy)) {
                    prestamosVencidos++;
                }
            }
            if (p.getDevolucion() != null && p.getDevolucion().getMulta() != null) {
                Multa m = p.getDevolucion().getMulta();
                if (!m.isPagada()) {
                    multasPendientes++;
                    montoPendiente += m.getMontoTotal();
                }
            }
        }
        montoPendiente = Math.round(montoPendiente * 100.0) / 100.0;

        return new ResumenDashboard(
                titulosActivos,
                ejemplaresDisponibles,
                sociosActivos,
                prestamosActivos,
                prestamosVencidos,
                multasPendientes,
                montoPendiente);
    }

    public String obtenerEstadoPrestamoVisual(Prestamo prestamo) {
        if (prestamo == null) {
            return "";
        }
        if (Prestamo.ESTADO_DEVUELTO.equals(prestamo.getEstado())) {
            return "DEVUELTO";
        }
        LocalDate hoy = LocalDate.now();
        if (prestamo.estaVencido(hoy)) {
            int dias = prestamo.calcularDiasRetrasoActual(hoy);
            return "VENCIDO (" + dias + " día" + (dias == 1 ? "" : "s") + ")";
        }
        return "VIGENTE";
    }

    public String obtenerFechaHoyIso() {
        return LocalDate.now().format(FORMATO_ISO);
    }

    public String obtenerFechaEnDiasIso(int dias) {
        return LocalDate.now().plusDays(dias).format(FORMATO_ISO);
    }

    public String obtenerInicioPeriodoReporteIso() {
        return LocalDate.now().minusDays(30).format(FORMATO_ISO);
    }

    // =========================================================================
    // FACHADA CRUD DE LIBROS (MySQL)
    // =========================================================================

    public List<Libro> listarLibros() {
        try {
            this.catalogoLibros = new ArrayList<>(daoLibro.listarActivos());
            return Collections.unmodifiableList(catalogoLibros);
        } catch (SQLException ex) {
            throw envolverErrorBD("listar el catálogo de libros", ex);
        }
    }

    public List<Libro> listarLibrosDisponibles() {
        try {
            return Collections.unmodifiableList(daoLibro.listarDisponibles());
        } catch (SQLException ex) {
            throw envolverErrorBD("listar libros disponibles", ex);
        }
    }

    public List<Libro> buscarLibros(String criterio, String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return listarLibros();
        }
        String modo = criterio == null ? "Título" : criterio.trim();
        if ("Autor".equalsIgnoreCase(modo)) {
            return buscarPorAutor(texto);
        }
        if ("Categoría".equalsIgnoreCase(modo)) {
            return buscarPorCategoria(texto);
        }
        return buscarPorTitulo(texto);
    }

    public Libro buscarLibroPorId(int idLibro) {
        try {
            return daoLibro.buscarPorId(idLibro);
        } catch (SQLException ex) {
            throw envolverErrorBD("consultar el libro #" + idLibro, ex);
        }
    }

    public Libro registrarLibro(String isbn, String titulo, String autor, String categoria, String stockTexto) {
        int stock = parsearEnteroNoNegativo(stockTexto, "Stock disponible");
        Libro nuevo = new Libro(0, isbn, titulo, autor, categoria, stock);
        try {
            if (daoLibro.existeIsbn(nuevo.getIsbn(), 0)) {
                throw new IllegalArgumentException("Ya existe un libro registrado con el ISBN " + nuevo.getIsbn() + ".");
            }
            daoLibro.insertar(nuevo);
            this.catalogoLibros = new ArrayList<>(daoLibro.listarActivos());
            archivoTexto.registrarEvento("Libro registrado en MySQL: #" + nuevo.getIdLibro()
                    + " \"" + nuevo.getTitulo() + "\" (ISBN: " + nuevo.getIsbn() + ").");
            return nuevo;
        } catch (SQLException ex) {
            throw envolverErrorBD("registrar el libro", ex);
        }
    }

    public void actualizarLibro(int idLibro, String isbn, String titulo, String autor, String categoria, String stockTexto) {
        int stock = parsearEnteroNoNegativo(stockTexto, "Stock disponible");
        Libro validado = new Libro(idLibro, isbn, titulo, autor, categoria, stock);
        try {
            Libro existente = daoLibro.buscarPorId(idLibro);
            if (existente == null || !existente.isActivo()) {
                throw new IllegalArgumentException("No se encontró el libro seleccionado en la base de datos.");
            }
            if (daoLibro.existeIsbn(validado.getIsbn(), idLibro)) {
                throw new IllegalArgumentException("Ya existe otro libro registrado con el ISBN " + validado.getIsbn() + ".");
            }
            daoLibro.actualizar(validado);
            this.catalogoLibros = new ArrayList<>(daoLibro.listarActivos());
            archivoTexto.registrarEvento("Libro actualizado en MySQL: #" + idLibro + " \"" + validado.getTitulo() + "\".");
        } catch (SQLException ex) {
            throw envolverErrorBD("actualizar el libro", ex);
        }
    }

    public void eliminarLibro(int idLibro) {
        try {
            Libro existente = daoLibro.buscarPorId(idLibro);
            if (existente == null || !existente.isActivo()) {
                throw new IllegalArgumentException("No se encontró el libro seleccionado.");
            }
            if (daoLibro.estaEnPrestamoActivo(idLibro)) {
                throw new IllegalStateException(
                        "No se puede dar de baja \"" + existente.getTitulo()
                                + "\" porque tiene ejemplares en préstamos activos.");
            }
            daoLibro.darDeBajaLogica(idLibro);
            this.catalogoLibros = new ArrayList<>(daoLibro.listarActivos());
            archivoTexto.registrarEvento("Baja lógica de libro en MySQL: #" + idLibro + " \"" + existente.getTitulo() + "\".");
        } catch (SQLException ex) {
            throw envolverErrorBD("dar de baja el libro", ex);
        }
    }

    // =========================================================================
    // FACHADA CRUD DE SOCIOS (MySQL)
    // =========================================================================

    public List<Socio> listarSocios() {
        try {
            this.listaSocios = new ArrayList<>(daoSocio.listarTodos());
            return Collections.unmodifiableList(listaSocios);
        } catch (SQLException ex) {
            throw envolverErrorBD("listar los socios", ex);
        }
    }

    public List<Socio> listarSociosActivos() {
        try {
            return Collections.unmodifiableList(daoSocio.listarActivos());
        } catch (SQLException ex) {
            throw envolverErrorBD("listar los socios activos", ex);
        }
    }

    public List<Socio> buscarSocios(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return listarSocios();
        }
        try {
            return Collections.unmodifiableList(daoSocio.buscarPorTexto(texto));
        } catch (SQLException ex) {
            throw envolverErrorBD("buscar socios", ex);
        }
    }

    public Socio buscarSocioPorId(int idSocio) {
        try {
            return daoSocio.buscarPorId(idSocio);
        } catch (SQLException ex) {
            throw envolverErrorBD("consultar el socio #" + idSocio, ex);
        }
    }

    public Estudiante registrarEstudiante(String ci, String nombreCompleto, String telefono,
            String rude, String curso, String paralelo) {
        Estudiante nuevo = new Estudiante(0, ci, nombreCompleto, telefono, true, rude, curso, paralelo);
        try {
            if (daoSocio.existeCi(nuevo.getCi(), 0)) {
                throw new IllegalArgumentException("Ya existe un socio registrado con el CI " + nuevo.getCi() + ".");
            }
            if (daoSocio.existeRude(nuevo.getRude(), 0)) {
                throw new IllegalArgumentException("Ya existe un estudiante registrado con el RUDE " + nuevo.getRude() + ".");
            }
            daoSocio.insertar(nuevo);
            this.listaSocios = new ArrayList<>(daoSocio.listarTodos());
            archivoTexto.registrarEvento("Estudiante registrado en MySQL: #" + nuevo.getIdSocio()
                    + " " + nuevo.getNombreCompleto() + " (CI: " + nuevo.getCi() + ").");
            return nuevo;
        } catch (SQLException ex) {
            throw envolverErrorBD("registrar el estudiante", ex);
        }
    }

    public Docente registrarDocente(String ci, String nombreCompleto, String telefono,
            String item, String especialidad) {
        Docente nuevo = new Docente(0, ci, nombreCompleto, telefono, true, item, especialidad);
        try {
            if (daoSocio.existeCi(nuevo.getCi(), 0)) {
                throw new IllegalArgumentException("Ya existe un socio registrado con el CI " + nuevo.getCi() + ".");
            }
            if (daoSocio.existeItem(nuevo.getItem(), 0)) {
                throw new IllegalArgumentException("Ya existe un docente registrado con el ítem " + nuevo.getItem() + ".");
            }
            daoSocio.insertar(nuevo);
            this.listaSocios = new ArrayList<>(daoSocio.listarTodos());
            archivoTexto.registrarEvento("Docente registrado en MySQL: #" + nuevo.getIdSocio()
                    + " " + nuevo.getNombreCompleto() + " (CI: " + nuevo.getCi() + ").");
            return nuevo;
        } catch (SQLException ex) {
            throw envolverErrorBD("registrar el docente", ex);
        }
    }

    public void actualizarEstudiante(int idSocio, String ci, String nombreCompleto, String telefono,
            String rude, String curso, String paralelo) {
        try {
            Socio existente = daoSocio.buscarPorId(idSocio);
            if (!(existente instanceof Estudiante)) {
                throw new IllegalArgumentException("El socio seleccionado no corresponde a un estudiante registrado.");
            }
            Estudiante validado = new Estudiante(idSocio, ci, nombreCompleto, telefono, existente.isEstadoActivo(), rude, curso, paralelo);
            if (daoSocio.existeCi(validado.getCi(), idSocio)) {
                throw new IllegalArgumentException("Ya existe otro socio registrado con el CI " + validado.getCi() + ".");
            }
            if (daoSocio.existeRude(validado.getRude(), idSocio)) {
                throw new IllegalArgumentException("Ya existe otro estudiante registrado con el RUDE " + validado.getRude() + ".");
            }
            daoSocio.actualizar(validado);
            this.listaSocios = new ArrayList<>(daoSocio.listarTodos());
            archivoTexto.registrarEvento("Estudiante actualizado en MySQL: #" + idSocio + " " + validado.getNombreCompleto() + ".");
        } catch (SQLException ex) {
            throw envolverErrorBD("actualizar el estudiante", ex);
        }
    }

    public void actualizarDocente(int idSocio, String ci, String nombreCompleto, String telefono,
            String item, String especialidad) {
        try {
            Socio existente = daoSocio.buscarPorId(idSocio);
            if (!(existente instanceof Docente)) {
                throw new IllegalArgumentException("El socio seleccionado no corresponde a un docente registrado.");
            }
            Docente validado = new Docente(idSocio, ci, nombreCompleto, telefono, existente.isEstadoActivo(), item, especialidad);
            if (daoSocio.existeCi(validado.getCi(), idSocio)) {
                throw new IllegalArgumentException("Ya existe otro socio registrado con el CI " + validado.getCi() + ".");
            }
            if (daoSocio.existeItem(validado.getItem(), idSocio)) {
                throw new IllegalArgumentException("Ya existe otro docente registrado con el ítem " + validado.getItem() + ".");
            }
            daoSocio.actualizar(validado);
            this.listaSocios = new ArrayList<>(daoSocio.listarTodos());
            archivoTexto.registrarEvento("Docente actualizado en MySQL: #" + idSocio + " " + validado.getNombreCompleto() + ".");
        } catch (SQLException ex) {
            throw envolverErrorBD("actualizar el docente", ex);
        }
    }

    public void cambiarEstadoSocio(int idSocio, boolean activar) {
        try {
            Socio socio = daoSocio.buscarPorId(idSocio);
            if (socio == null) {
                throw new IllegalArgumentException("No se encontró el socio seleccionado.");
            }
            if (activar && socio.isEstadoActivo()) {
                throw new IllegalStateException("El socio \"" + socio.getNombreCompleto() + "\" ya se encuentra activo.");
            }
            if (!activar && !socio.isEstadoActivo()) {
                throw new IllegalStateException("El socio \"" + socio.getNombreCompleto() + "\" ya se encuentra inactivo.");
            }
            if (!activar && daoPrestamo.contarActivosPorSocio(idSocio) > 0) {
                throw new IllegalStateException(
                        "No se puede desactivar a \"" + socio.getNombreCompleto()
                                + "\" porque tiene préstamos activos pendientes.");
            }
            daoSocio.cambiarEstado(idSocio, activar);
            this.listaSocios = new ArrayList<>(daoSocio.listarTodos());
            archivoTexto.registrarEvento("Socio #" + idSocio + " (" + socio.getNombreCompleto()
                    + ") cambiado a " + (activar ? "ACTIVO" : "INACTIVO") + " en MySQL.");
        } catch (SQLException ex) {
            throw envolverErrorBD("cambiar el estado del socio", ex);
        }
    }

    public void eliminarSocio(int idSocio) {
        try {
            Socio socio = daoSocio.buscarPorId(idSocio);
            if (socio == null) {
                throw new IllegalArgumentException("No se encontró el socio seleccionado.");
            }
            if (daoPrestamo.contarActivosPorSocio(idSocio) > 0) {
                throw new IllegalStateException(
                        "No se puede eliminar a \"" + socio.getNombreCompleto() + "\" porque tiene préstamos activos.");
            }
            if (daoMulta.tieneMultasPendientesSocio(idSocio)) {
                throw new IllegalStateException(
                        "No se puede eliminar a \"" + socio.getNombreCompleto() + "\" porque tiene multas pendientes de pago.");
            }
            if (daoSocio.tieneHistorialPrestamos(idSocio)) {
                throw new IllegalStateException(
                        "El socio \"" + socio.getNombreCompleto()
                                + "\" posee historial de préstamos en la base de datos. Utilice la opción 'Desactivar' para conservar la trazabilidad.");
            }
            daoSocio.eliminar(idSocio);
            this.listaSocios = new ArrayList<>(daoSocio.listarTodos());
            archivoTexto.registrarEvento("Socio eliminado de MySQL: #" + idSocio + " " + socio.getNombreCompleto() + ".");
        } catch (SQLException ex) {
            throw envolverErrorBD("eliminar el socio", ex);
        }
    }

    public String obtenerFichaCompletaSocio(int idSocio) {
        try {
            Socio socio = daoSocio.buscarPorId(idSocio);
            if (socio == null) {
                throw new IllegalArgumentException("No se encontró el socio seleccionado.");
            }
            int activos = daoPrestamo.contarActivosPorSocio(idSocio);
            boolean conMultas = daoMulta.tieneMultasPendientesSocio(idSocio);
            return socio.obtenerDatosSocio()
                    + "\nPréstamos Activos : " + activos + " / " + socio.obtenerLimitePrestamos()
                    + "\nMultas Pendientes : " + (conMultas ? "SÍ" : "NO");
        } catch (SQLException ex) {
            throw envolverErrorBD("obtener la ficha del socio", ex);
        }
    }

    // =========================================================================
    // FACHADA DE PRESTAMOS (MySQL)
    // =========================================================================

    public List<Prestamo> listarPrestamos() {
        try {
            this.historialPrestamos = new ArrayList<>(daoPrestamo.listarTodos());
            return Collections.unmodifiableList(historialPrestamos);
        } catch (SQLException ex) {
            throw envolverErrorBD("listar el historial de préstamos", ex);
        }
    }

    public List<Prestamo> listarPrestamosActivos() {
        try {
            return Collections.unmodifiableList(daoPrestamo.listarActivos());
        } catch (SQLException ex) {
            throw envolverErrorBD("listar los préstamos activos", ex);
        }
    }

    public Prestamo buscarPrestamoPorId(int idPrestamo) {
        try {
            return daoPrestamo.buscarPorId(idPrestamo);
        } catch (SQLException ex) {
            throw envolverErrorBD("consultar el préstamo #" + idPrestamo, ex);
        }
    }

    public void agregarLibroACarrito(List<DetallePrestamo> carrito, Libro libroSeleccionado, String cantidadTexto) {
        if (libroSeleccionado == null) {
            throw new IllegalArgumentException("Debe seleccionar un libro del catálogo.");
        }
        int cantidad = parsearEnteroPositivo(cantidadTexto, "Cantidad");
        Libro libroReal = buscarLibroPorId(libroSeleccionado.getIdLibro());
        if (libroReal == null || !libroReal.verificarDisponibilidad()) {
            throw new IllegalStateException("El libro seleccionado no tiene ejemplares disponibles.");
        }

        for (DetallePrestamo existente : carrito) {
            if (existente.getLibro().equals(libroReal)) {
                int acumulada = existente.getCantidad() + cantidad;
                if (acumulada > libroReal.getStockDisponible()) {
                    throw new IllegalArgumentException(
                            "La cantidad acumulada (" + acumulada + ") excede el stock disponible ("
                                    + libroReal.getStockDisponible() + ") de \"" + libroReal.getTitulo() + "\".");
                }
                existente.setCantidad(acumulada);
                return;
            }
        }

        DetallePrestamo nuevo = new DetallePrestamo(0, libroReal, cantidad);
        if (!nuevo.validarCantidad()) {
            throw new IllegalArgumentException(
                    "La cantidad solicitada (" + cantidad + ") excede el stock disponible ("
                            + libroReal.getStockDisponible() + ") de \"" + libroReal.getTitulo() + "\".");
        }
        carrito.add(nuevo);
    }

    public Prestamo registrarPrestamoDesdeFormulario(Socio socioSeleccionado, String fechaPrestamoTexto,
            String fechaPrevistaTexto, List<DetallePrestamo> detallesCarrito) {
        if (socioSeleccionado == null) {
            throw new IllegalArgumentException("Debe seleccionar un socio activo.");
        }
        if (detallesCarrito == null || detallesCarrito.isEmpty()) {
            throw new IllegalArgumentException("Agregue al menos un libro a la lista del préstamo antes de confirmar.");
        }
        LocalDate fechaPrestamo = parsearFecha(fechaPrestamoTexto, "Fecha de préstamo");
        LocalDate fechaPrevista = parsearFecha(fechaPrevistaTexto, "Fecha de devolución prevista");

        Prestamo nuevo = new Prestamo(0, fechaPrestamo, fechaPrevista, socioSeleccionado);
        for (DetallePrestamo item : detallesCarrito) {
            nuevo.agregarDetalle(new DetallePrestamo(0, item.getLibro(), item.getCantidad()));
        }
        registrarPrestamo(nuevo);
        return nuevo;
    }

    public String generarComprobantePrestamoTexto(int idPrestamo) {
        Prestamo p = buscarPrestamoPorId(idPrestamo);
        if (p == null) {
            throw new IllegalArgumentException("No se encontró el préstamo #" + idPrestamo + ".");
        }
        return p.generarComprobanteTexto();
    }

    public void exportarComprobantePrestamoTxt(int idPrestamo, Path destino) {
        Prestamo p = buscarPrestamoPorId(idPrestamo);
        if (p == null) {
            throw new IllegalArgumentException("No se encontró el préstamo #" + idPrestamo + ".");
        }
        IReportable comprobante = p::generarComprobanteTexto;
        archivoTexto.exportarReportable(comprobante, destino);
        archivoTexto.registrarEvento("Comprobante de préstamo #" + idPrestamo + " exportado a TXT.");
    }

    // =========================================================================
    // FACHADA DE DEVOLUCIONES Y MULTAS (MySQL)
    // =========================================================================

    public VistaPreviaDevolucion previsualizarDevolucion(int idPrestamo, String fechaRealTexto,
            boolean exonerar, String tarifaTexto, String motivoExoneracion) {
        Prestamo prestamo = buscarPrestamoPorId(idPrestamo);
        if (prestamo == null) {
            throw new IllegalArgumentException("Debe seleccionar un préstamo activo.");
        }
        if (!Prestamo.ESTADO_ACTIVO.equals(prestamo.getEstado())) {
            throw new IllegalStateException("El préstamo seleccionado ya fue devuelto.");
        }
        LocalDate fechaReal = parsearFecha(fechaRealTexto, "Fecha de entrega real");
        if (fechaReal.isBefore(prestamo.getFechaPrestamo())) {
            throw new IllegalArgumentException(
                    "La fecha real de entrega no puede ser anterior a la fecha del préstamo ("
                            + prestamo.getFechaPrestamo() + ").");
        }

        Devolucion simulada = new Devolucion(0, fechaReal, "");
        int diasRetraso = simulada.calcularDiasRetraso(prestamo.getFechaDevolucionPrevista());
        if (diasRetraso == 0) {
            return new VistaPreviaDevolucion(0, 0.0,
                    "Entrega a tiempo (0 días de retraso). No corresponde multa.");
        }

        ICalculoMulta estrategia = construirEstrategiaMulta(exonerar, tarifaTexto, motivoExoneracion);
        double monto = estrategia.calcularMonto(diasRetraso);
        String resumen;
        if (exonerar) {
            resumen = String.format("Retraso: %d día(s) | Modalidad: EXONERADA | Monto a cobrar: Bs. 0.00", diasRetraso);
        } else {
            resumen = String.format("Retraso: %d día(s) | Modalidad: ESTÁNDAR | Monto a cobrar: Bs. %.2f", diasRetraso, monto);
        }
        return new VistaPreviaDevolucion(diasRetraso, monto, resumen);
    }

    public Devolucion procesarDevolucion(int idPrestamo, String fechaRealTexto, String observaciones,
            boolean exonerar, String tarifaTexto, String motivoExoneracion) {
        Prestamo prestamo = buscarPrestamoPorId(idPrestamo);
        if (prestamo == null) {
            throw new IllegalArgumentException("No se encontró el préstamo seleccionado.");
        }
        if (!Prestamo.ESTADO_ACTIVO.equals(prestamo.getEstado())) {
            throw new IllegalStateException("El préstamo #" + idPrestamo + " ya fue devuelto anteriormente.");
        }

        LocalDate fechaReal = parsearFecha(fechaRealTexto, "Fecha de entrega real");
        if (fechaReal.isBefore(prestamo.getFechaPrestamo())) {
            throw new IllegalArgumentException(
                    "La fecha real de entrega (" + fechaReal + ") no puede ser anterior a la fecha de préstamo ("
                            + prestamo.getFechaPrestamo() + ").");
        }

        Devolucion comprobacion = new Devolucion(0, fechaReal, observaciones);
        int diasPrevistos = comprobacion.calcularDiasRetraso(prestamo.getFechaDevolucionPrevista());
        ICalculoMulta estrategia = null;
        if (diasPrevistos > 0) {
            estrategia = construirEstrategiaMulta(exonerar, tarifaTexto, motivoExoneracion);
        }

        Devolucion devolucion = prestamo.registrarDevolucion(fechaReal);
        devolucion.setObservaciones(observaciones);

        Multa multa = null;
        if (diasPrevistos > 0 && estrategia != null) {
            multa = devolucion.generarMulta(estrategia);
            if (multa != null) {
                multa.setIdPrestamoReferencia(prestamo.getIdPrestamo());
                multa.setNombreSocioReferencia(prestamo.getSocio().getNombreCompleto());
                multa.setFechaGeneracion(fechaReal);
            }
        }

        try {
            daoDevolucion.registrarConTransaccion(prestamo, devolucion, multa);
            sincronizarCacheDesdeBD();
            archivoTexto.registrarEvento("Devolución #" + devolucion.getIdDevolucion()
                    + " registrada en MySQL para préstamo #" + idPrestamo
                    + " (retraso: " + diasPrevistos + " día/s).");
            return devolucion;
        } catch (SQLException ex) {
            throw envolverErrorBD("registrar la devolución", ex);
        }
    }

    public List<Multa> listarMultas() {
        try {
            return Collections.unmodifiableList(daoMulta.listarTodas());
        } catch (SQLException ex) {
            throw envolverErrorBD("listar las multas", ex);
        }
    }

    public Multa buscarMultaPorId(int idMulta) {
        try {
            return daoMulta.buscarPorId(idMulta);
        } catch (SQLException ex) {
            throw envolverErrorBD("consultar la multa #" + idMulta, ex);
        }
    }

    public void registrarPagoMulta(int idMulta) {
        try {
            Multa multa = daoMulta.buscarPorId(idMulta);
            if (multa == null) {
                throw new IllegalArgumentException("No se encontró la multa seleccionada.");
            }
            multa.registrarPago();
            daoMulta.registrarPago(idMulta, multa.getFechaPago());
            sincronizarCacheDesdeBD();
            archivoTexto.registrarEvento("Pago registrado en MySQL para multa #" + idMulta
                    + " (Bs. " + String.format(Locale.US, "%.2f", multa.getMontoTotal()) + ").");
        } catch (SQLException ex) {
            throw envolverErrorBD("registrar el pago de la multa", ex);
        }
    }

    public String generarComprobanteMultaTexto(int idMulta) {
        Multa multa = buscarMultaPorId(idMulta);
        if (multa == null) {
            throw new IllegalArgumentException("No se encontró la multa seleccionada.");
        }
        return multa.generarFormatoTexto();
    }

    public void exportarComprobanteMultaTxt(int idMulta, Path destino) {
        Multa multa = buscarMultaPorId(idMulta);
        if (multa == null) {
            throw new IllegalArgumentException("No se encontró la multa seleccionada.");
        }
        archivoTexto.exportarReportable(multa, destino);
        archivoTexto.registrarEvento("Comprobante de multa #" + idMulta + " exportado a TXT.");
    }

    // =========================================================================
    // REPORTES, EXPORTACION TXT, BITACORA Y RESPALDOS BINARIOS MANUALES (.dat)
    // =========================================================================

    public void exportarReporteTxt(IReportable reportable, Path destino) {
        archivoTexto.exportarReportable(reportable, destino);
        archivoTexto.registrarEvento("Reporte exportado a archivo de texto UTF-8.");
    }

    public String leerBitacora() {
        return archivoTexto.leerBitacora();
    }

    public void guardarRespaldoBinario(Path destino) {
        try {
            sincronizarCacheDesdeBD();
        } catch (SQLException ex) {
            throw envolverErrorBD("obtener los registros de MySQL para el respaldo", ex);
        }
        repositorioBinario.guardarRespaldoCompleto(destino, catalogoLibros, listaSocios, historialPrestamos);
        archivoTexto.registrarEvento("Respaldo binario (.dat) generado desde MySQL correctamente.");
    }

    public String leerResumenRespaldoBinario(Path origen) {
        dRepositorioBinario.DatosRespaldo respaldo = repositorioBinario.leerRespaldoCompleto(origen);
        String linea = "==================================================================";
        StringBuilder sb = new StringBuilder();
        sb.append(linea).append('\n');
        sb.append("            INSPECCIÓN DE RESPALDO BINARIO (.DAT)                 ").append('\n');
        sb.append(linea).append('\n');
        sb.append("Archivo           : ").append(origen.getFileName()).append('\n');
        sb.append("Fecha del respaldo: ").append(respaldo.getFechaRespaldo()).append('\n');
        sb.append("Libros guardados  : ").append(respaldo.getLibros().size()).append('\n');
        sb.append("Socios guardados  : ").append(respaldo.getSocios().size()).append('\n');
        sb.append("Préstamos         : ").append(respaldo.getPrestamos().size()).append('\n');
        sb.append(linea).append('\n');
        sb.append("Muestra de libros en el respaldo:\n");
        int limite = Math.min(8, respaldo.getLibros().size());
        for (int i = 0; i < limite; i++) {
            Libro l = respaldo.getLibros().get(i);
            sb.append(String.format("  - [%s] %s (%s) — Stock: %d%n",
                    l.getIsbn(), l.getTitulo(), l.getAutor(), l.getStockDisponible()));
        }
        sb.append(linea).append('\n');
        return sb.toString();
    }

    // =========================================================================
    // VALIDACIONES Y PARSEOS DEFENSIVOS DENTRO DE LOGICA
    // =========================================================================

    private IllegalStateException envolverErrorBD(String operacion, SQLException ex) {
        archivoTexto.registrarEvento("ERROR MySQL al " + operacion + ": " + ex.getMessage());
        return new IllegalStateException(
                "Error de base de datos MySQL al " + operacion + ".\nDetalle: " + ex.getMessage(), ex);
    }

    private ICalculoMulta construirEstrategiaMulta(boolean exonerar, String tarifaTexto, String motivoExoneracion) {
        if (exonerar) {
            return new MultaExonerada(motivoExoneracion);
        }
        double tarifa = parsearDecimalPositivo(tarifaTexto, "Tarifa por día");
        return new MultaEstandar(tarifa);
    }

    private int parsearEnteroNoNegativo(String texto, String nombreCampo) {
        if (texto == null || texto.trim().isEmpty()) {
            throw new IllegalArgumentException("El campo \"" + nombreCampo + "\" es obligatorio.");
        }
        try {
            int valor = Integer.parseInt(texto.trim());
            if (valor < 0) {
                throw new IllegalArgumentException("El campo \"" + nombreCampo + "\" no puede ser negativo.");
            }
            return valor;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "El campo \"" + nombreCampo + "\" debe ser un número entero válido (sin letras ni decimales).", ex);
        }
    }

    private int parsearEnteroPositivo(String texto, String nombreCampo) {
        int valor = parsearEnteroNoNegativo(texto, nombreCampo);
        if (valor <= 0) {
            throw new IllegalArgumentException("El campo \"" + nombreCampo + "\" debe ser mayor a cero.");
        }
        return valor;
    }

    private double parsearDecimalPositivo(String texto, String nombreCampo) {
        if (texto == null || texto.trim().isEmpty()) {
            throw new IllegalArgumentException("El campo \"" + nombreCampo + "\" es obligatorio.");
        }
        String normalizado = texto.trim().replace(',', '.');
        try {
            double valor = Double.parseDouble(normalizado);
            if (Double.isNaN(valor) || Double.isInfinite(valor) || valor <= 0.0) {
                throw new IllegalArgumentException("El campo \"" + nombreCampo + "\" debe ser un monto mayor a 0.");
            }
            return valor;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "El campo \"" + nombreCampo + "\" debe ser un valor numérico válido (ej. 2.50).", ex);
        }
    }

    private LocalDate parsearFecha(String texto, String nombreCampo) {
        if (texto == null || texto.trim().isEmpty()) {
            throw new IllegalArgumentException("El campo \"" + nombreCampo + "\" es obligatorio (formato AAAA-MM-DD).");
        }
        try {
            return LocalDate.parse(texto.trim(), FORMATO_ISO);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "El campo \"" + nombreCampo + "\" tiene un formato de fecha inválido. Use AAAA-MM-DD (ej. 2026-05-15).", ex);
        }
    }
}
