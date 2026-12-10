package Logica;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reporte analitico de libros mas solicitados en un rango de fechas.
 */
public class ReporteLibrosSolicitados implements IReportable, Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Fila individual del ranking procesado para consumo de la interfaz grafica.
     */
    public static class ItemRanking implements Serializable {
        private static final long serialVersionUID = 1L;

        private final Libro libro;
        private int totalEjemplares;
        private int totalPrestamos;

        public ItemRanking(Libro libro) {
            this.libro = libro;
        }

        public Libro getLibro() {
            return libro;
        }

        public int getTotalEjemplares() {
            return totalEjemplares;
        }

        public int getTotalPrestamos() {
            return totalPrestamos;
        }

        private void acumular(int cantidad) {
            this.totalEjemplares += cantidad;
            this.totalPrestamos++;
        }
    }

    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private int totalPrestamosPeriodo;
    private List<ItemRanking> ranking;

    public ReporteLibrosSolicitados(LocalDate fechaInicio, LocalDate fechaFin) {
        setFechaInicio(fechaInicio);
        setFechaFin(fechaFin);
        this.ranking = new ArrayList<>();
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public final void setFechaInicio(LocalDate fechaInicio) {
        if (fechaInicio == null) {
            throw new IllegalArgumentException("La fecha de inicio del reporte es obligatoria.");
        }
        this.fechaInicio = fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public final void setFechaFin(LocalDate fechaFin) {
        if (fechaFin == null) {
            throw new IllegalArgumentException("La fecha de fin del reporte es obligatoria.");
        }
        if (this.fechaInicio != null && fechaFin.isBefore(this.fechaInicio)) {
            throw new IllegalArgumentException(
                    "La fecha de fin no puede ser anterior a la fecha de inicio.");
        }
        this.fechaFin = fechaFin;
    }

    public int getTotalPrestamosPeriodo() {
        return totalPrestamosPeriodo;
    }

    public List<ItemRanking> getRanking() {
        return Collections.unmodifiableList(ranking);
    }

    public void procesarRanking(List<Prestamo> prestamos) {
        this.ranking = new ArrayList<>();
        this.totalPrestamosPeriodo = 0;

        if (prestamos == null || prestamos.isEmpty()) {
            return;
        }

        Map<Integer, ItemRanking> acumulado = new LinkedHashMap<>();

        for (Prestamo prestamo : prestamos) {
            if (prestamo == null || prestamo.getFechaPrestamo() == null) {
                continue;
            }
            LocalDate fecha = prestamo.getFechaPrestamo();
            if (!fecha.isBefore(fechaInicio) && !fecha.isAfter(fechaFin)) {
                this.totalPrestamosPeriodo++;
                for (DetallePrestamo detalle : prestamo.getDetalles()) {
                    if (detalle.getLibro() == null) {
                        continue;
                    }
                    Libro libro = detalle.getLibro();
                    ItemRanking item = acumulado.computeIfAbsent(libro.getIdLibro(), k -> new ItemRanking(libro));
                    item.acumular(detalle.getCantidad());
                }
            }
        }

        List<ItemRanking> ordenado = new ArrayList<>(acumulado.values());
        ordenado.sort(Comparator.comparingInt(ItemRanking::getTotalEjemplares).reversed()
                .thenComparing(Comparator.comparingInt(ItemRanking::getTotalPrestamos).reversed())
                .thenComparing(item -> item.getLibro().getTitulo(), String.CASE_INSENSITIVE_ORDER));
        this.ranking = ordenado;
    }

    @Override
    public String generarFormatoTexto() {
        String linea = "==============================================================================================";
        String subLinea = "----------------------------------------------------------------------------------------------";
        StringBuilder sb = new StringBuilder();
        sb.append(linea).append('\n');
        sb.append("                   BIBLIOTECA ESCOLAR — REPORTE DE LIBROS MÁS SOLICITADOS                     ").append('\n');
        sb.append(linea).append('\n');
        sb.append(String.format("Período analizado       : %s al %s%n", fechaInicio, fechaFin));
        sb.append(String.format("Préstamos en el período : %d%n", totalPrestamosPeriodo));
        sb.append(String.format("Títulos solicitados     : %d%n", ranking.size()));
        sb.append(subLinea).append('\n');
        sb.append(String.format("%-4s %-18s %-30s %-20s %10s %10s%n",
                "POS", "ISBN", "TÍTULO", "CATEGORÍA", "EJEMPLARES", "PRÉSTAMOS"));
        sb.append(subLinea).append('\n');

        if (ranking.isEmpty()) {
            sb.append("No se registraron préstamos en el período seleccionado.\n");
        } else {
            int pos = 1;
            int totalEjemplares = 0;
            for (ItemRanking item : ranking) {
                Libro l = item.getLibro();
                sb.append(String.format("%-4d %-18s %-30s %-20s %10d %10d%n",
                        pos++,
                        recortar(l.getIsbn(), 18),
                        recortar(l.getTitulo(), 30),
                        recortar(l.getCategoria(), 20),
                        item.getTotalEjemplares(),
                        item.getTotalPrestamos()));
                totalEjemplares += item.getTotalEjemplares();
            }
            sb.append(subLinea).append('\n');
            sb.append(String.format("Total de ejemplares prestados en el período: %d%n", totalEjemplares));
        }
        sb.append(linea).append('\n');
        return sb.toString();
    }

    private static String recortar(String texto, int max) {
        if (texto == null) {
            return "";
        }
        if (texto.length() <= max) {
            return texto;
        }
        return texto.substring(0, max - 3) + "...";
    }
}
