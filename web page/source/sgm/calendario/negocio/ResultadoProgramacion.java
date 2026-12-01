package sgm.calendario.negocio;

import java.io.Serializable;
import sgm.calendario.modelo.ProgramaAnual;

/** Resultado de programar/mover: el registro guardado y una advertencia opcional de saturación. */
public class ResultadoProgramacion implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ProgramaAnual programa;
    private final String advertencia;
    private final boolean movido;

    public ResultadoProgramacion(ProgramaAnual programa, String advertencia, boolean movido) {
        this.programa = programa;
        this.advertencia = advertencia;
        this.movido = movido;
    }

    public ProgramaAnual getPrograma() { return programa; }
    public String getAdvertencia() { return advertencia; }
    public boolean isMovido() { return movido; }
    public boolean isConAdvertencia() { return advertencia != null; }
}
