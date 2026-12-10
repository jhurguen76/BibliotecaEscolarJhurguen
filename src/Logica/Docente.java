package Logica;

import java.util.regex.Pattern;

/**
 * Socio de tipo Docente con limite de 5 prestamos simultaneos.
 */
public class Docente extends Socio {

    private static final long serialVersionUID = 1L;

    private static final Pattern PATRON_ITEM = Pattern.compile("^[A-Za-z0-9-]{3,25}$");
    private static final Pattern PATRON_ESPECIALIDAD = Pattern.compile("^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+([\\s,./&()\\-]+[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+)*\\.?$");

    private String item;
    private String especialidad;

    public Docente(int idSocio, String ci, String nombreCompleto, String telefono,
            boolean estadoActivo, String item, String especialidad) {
        super(idSocio, ci, nombreCompleto, telefono, estadoActivo);
        setItem(item);
        setEspecialidad(especialidad);
    }

    public String getItem() {
        return item;
    }

    public final void setItem(String item) {
        if (item == null || item.trim().isEmpty()) {
            throw new IllegalArgumentException("El código de ítem es obligatorio para un docente.");
        }
        String limpio = item.trim().toUpperCase();
        if (!PATRON_ITEM.matcher(limpio).matches()) {
            throw new IllegalArgumentException(
                    "El código de ítem debe tener entre 3 y 25 caracteres alfanuméricos o guiones.");
        }
        this.item = limpio;
    }

    public String getEspecialidad() {
        return especialidad;
    }

    public final void setEspecialidad(String especialidad) {
        if (especialidad == null || especialidad.trim().isEmpty()) {
            throw new IllegalArgumentException("La especialidad es obligatoria para un docente.");
        }
        String limpio = especialidad.trim().replaceAll("\\s+", " ");
        if (limpio.length() < 3 || limpio.length() > 60) {
            throw new IllegalArgumentException("La especialidad debe tener entre 3 y 60 caracteres.");
        }
        if (!PATRON_ESPECIALIDAD.matcher(limpio).matches()) {
            throw new IllegalArgumentException(
                    "La especialidad solo debe contener letras, acentos y separadores válidos (sin números).");
        }
        this.especialidad = limpio;
    }

    @Override
    public int obtenerLimitePrestamos() {
        return 5;
    }

    @Override
    public String getTipoSocio() {
        return "DOCENTE";
    }

    @Override
    public String getDetalleEspecifico() {
        return "Ítem: " + item + " | " + especialidad;
    }

    @Override
    public String obtenerDatosSocio() {
        return super.obtenerDatosSocio()
                + "\nÍtem Docente      : " + item
                + "\nEspecialidad      : " + especialidad;
    }
}
