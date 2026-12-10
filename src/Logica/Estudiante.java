package Logica;

import java.util.regex.Pattern;

/**
 * Socio de tipo Estudiante con limite de 3 prestamos simultaneos.
 */
public class Estudiante extends Socio {

    private static final long serialVersionUID = 1L;

    private static final Pattern PATRON_RUDE = Pattern.compile("^[A-Za-z0-9-]{4,25}$");
    private static final Pattern PATRON_PARALELO = Pattern.compile("^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ0-9\\s-]{1,10}$");

    private String rude;
    private String curso;
    private String paralelo;

    public Estudiante(int idSocio, String ci, String nombreCompleto, String telefono,
            boolean estadoActivo, String rude, String curso, String paralelo) {
        super(idSocio, ci, nombreCompleto, telefono, estadoActivo);
        setRude(rude);
        setCurso(curso);
        setParalelo(paralelo);
    }

    public String getRude() {
        return rude;
    }

    public final void setRude(String rude) {
        if (rude == null || rude.trim().isEmpty()) {
            throw new IllegalArgumentException("El código RUDE es obligatorio para un estudiante.");
        }
        String limpio = rude.trim().toUpperCase();
        if (!PATRON_RUDE.matcher(limpio).matches()) {
            throw new IllegalArgumentException(
                    "El código RUDE debe tener entre 4 y 25 caracteres alfanuméricos o guiones.");
        }
        this.rude = limpio;
    }

    public String getCurso() {
        return curso;
    }

    public final void setCurso(String curso) {
        if (curso == null || curso.trim().isEmpty()) {
            throw new IllegalArgumentException("El curso es obligatorio para un estudiante.");
        }
        String limpio = curso.trim().replaceAll("\\s+", " ");
        if (limpio.length() < 2 || limpio.length() > 40) {
            throw new IllegalArgumentException("El curso debe tener entre 2 y 40 caracteres.");
        }
        this.curso = limpio;
    }

    public String getParalelo() {
        return paralelo;
    }

    public final void setParalelo(String paralelo) {
        if (paralelo == null || paralelo.trim().isEmpty()) {
            throw new IllegalArgumentException("El paralelo es obligatorio para un estudiante.");
        }
        String limpio = paralelo.trim().toUpperCase();
        if (!PATRON_PARALELO.matcher(limpio).matches()) {
            throw new IllegalArgumentException("El paralelo debe tener entre 1 y 10 caracteres alfanuméricos (ej. A, B).");
        }
        this.paralelo = limpio;
    }

    @Override
    public int obtenerLimitePrestamos() {
        return 3;
    }

    @Override
    public String getTipoSocio() {
        return "ESTUDIANTE";
    }

    @Override
    public String getDetalleEspecifico() {
        return "RUDE: " + rude + " | " + curso + " \"" + paralelo + "\"";
    }

    @Override
    public String obtenerDatosSocio() {
        return super.obtenerDatosSocio()
                + "\nRUDE              : " + rude
                + "\nCurso             : " + curso
                + "\nParalelo          : " + paralelo;
    }
}
