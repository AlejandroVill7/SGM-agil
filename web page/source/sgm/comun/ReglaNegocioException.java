package sgm.comun;

import jakarta.ejb.ApplicationException;

/**
 * Violación de una regla de negocio. El mensaje está en español y la capa web lo
 * muestra tal cual con un FacesMessage. Revierte la transacción en curso.
 */
@ApplicationException(rollback = true)
public class ReglaNegocioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
