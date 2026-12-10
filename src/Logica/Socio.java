package Logica;

import java.io.Serializable;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Clase base abstracta para todos los socios lectores de la biblioteca escolar.
 */
public abstract class Socio implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final Pattern PATRON_NOMBRE = Pattern.compile("^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+([\\s.'\\-]+[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+)*\\.?$");
    private static final Pattern PATRON_CI = Pattern.compile("^[A-Za-z0-9\\s-]{4,20}$");
    private static final Pattern PATRON_TELEFONO = Pattern.compile("^[+]?[0-9\\s()-]{7,20}$");

    protected int idSocio;
    protected String ci;
    protected String nombreCompleto;
    protected String telefono;
    protected boolean estadoActivo;

    protected Socio(int idSocio, String ci, String nombreCompleto, String telefono, boolean estadoActivo) {
        setIdSocio(idSocio);
        setCi(ci);
        setNombreCompleto(nombreCompleto);
        setTelefono(telefono);
        this.estadoActivo = estadoActivo;
    }

    public int getIdSocio() {
        return idSocio;
    }

    public final void setIdSocio(int idSocio) {
        if (idSocio < 0) {
            throw new IllegalArgumentException("El identificador del socio no puede ser negativo.");
        }
        this.idSocio = idSocio;
    }

    public String getCi() {
        return ci;
    }

    public final void setCi(String ci) {
        if (ci == null || ci.trim().isEmpty()) {
            throw new IllegalArgumentException("El número de CI es obligatorio.");
        }
        String limpio = ci.trim().replaceAll("\\s+", " ").toUpperCase();
        String soloDigitos = limpio.replaceAll("[^0-9]", "");
        if (!PATRON_CI.matcher(limpio).matches() || soloDigitos.length() < 4) {
            throw new IllegalArgumentException(
                    "El CI ingresado no es válido. Use al menos 4 dígitos (ej. 8451234, 8451234-1A o 8451234 LP).");
        }
        this.ci = limpio;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public final void setNombreCompleto(String nombreCompleto) {
        if (nombreCompleto == null || nombreCompleto.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre completo es obligatorio.");
        }
        String limpio = nombreCompleto.trim().replaceAll("\\s+", " ");
        if (limpio.length() < 3 || limpio.length() > 100) {
            throw new IllegalArgumentException("El nombre completo debe tener entre 3 y 100 caracteres.");
        }
        if (!PATRON_NOMBRE.matcher(limpio).matches()) {
            throw new IllegalArgumentException(
                    "El nombre completo solo puede contener letras, acentos, ñ, espacios, puntos o guiones (sin números).");
        }
        this.nombreCompleto = limpio;
    }

    public String getTelefono() {
        return telefono;
    }

    public final void setTelefono(String telefono) {
        if (telefono == null || telefono.trim().isEmpty()) {
            throw new IllegalArgumentException("El teléfono es obligatorio.");
        }
        String limpio = telefono.trim().replaceAll("\\s+", " ");
        String soloDigitos = limpio.replaceAll("[^0-9]", "");
        if (!PATRON_TELEFONO.matcher(limpio).matches() || soloDigitos.length() < 7 || soloDigitos.length() > 15) {
            throw new IllegalArgumentException(
                    "El teléfono debe contener entre 7 y 15 dígitos (solo números, espacios, paréntesis, guiones o prefijo +).");
        }
        this.telefono = limpio;
    }

    public boolean isEstadoActivo() {
        return estadoActivo;
    }

    public void setEstadoActivo(boolean estadoActivo) {
        this.estadoActivo = estadoActivo;
    }

    public String obtenerDatosSocio() {
        StringBuilder sb = new StringBuilder();
        sb.append("ID Socio          : ").append(idSocio).append('\n');
        sb.append("Tipo              : ").append(getTipoSocio()).append('\n');
        sb.append("CI                : ").append(ci).append('\n');
        sb.append("Nombre Completo   : ").append(nombreCompleto).append('\n');
        sb.append("Teléfono          : ").append(telefono).append('\n');
        sb.append("Estado            : ").append(estadoActivo ? "ACTIVO" : "INACTIVO").append('\n');
        sb.append("Límite Préstamos  : ").append(obtenerLimitePrestamos()).append(" préstamo(s) simultáneo(s)");
        return sb.toString();
    }

    public abstract int obtenerLimitePrestamos();

    public abstract String getTipoSocio();

    public abstract String getDetalleEspecifico();

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Socio otro)) {
            return false;
        }
        if (this.idSocio > 0 && otro.idSocio > 0) {
            return this.idSocio == otro.idSocio;
        }
        return Objects.equals(this.ci, otro.ci);
    }

    @Override
    public int hashCode() {
        return idSocio > 0 ? Integer.hashCode(idSocio) : Objects.hash(ci);
    }

    @Override
    public String toString() {
        return nombreCompleto + " (" + getTipoSocio() + " - CI: " + ci + ")";
    }
}
