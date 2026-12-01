package sgm.comun.util;

/** Utilidades de texto compartidas por las reglas. */
public final class Texto {

    private Texto() {
    }

    public static boolean vacio(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** Recorta y convierte la cadena vacía en null. */
    public static String limpio(String s) {
        return vacio(s) ? null : s.trim();
    }
}
