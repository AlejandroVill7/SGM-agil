package sgm.solicitudes.negocio;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

/**
 * Carpeta del servidor donde se guardan los archivos de evidencia.
 * <p>
 * Por defecto {@code ~/.sigma-sgm/evidencias} (el home del usuario que corre Payara). Se puede cambiar con la
 * propiedad del sistema {@code sgm.evidencias.dir} o la variable de entorno {@code SGM_EVIDENCIAS_DIR}.
 * En la base de datos solo se guarda la ruta relativa a esta carpeta (p. ej. {@code 2026/3F2A9C1E/foto.jpg}).
 */
public final class AlmacenEvidencias {

    private AlmacenEvidencias() {
    }

    public static Path carpeta() {
        String dir = System.getProperty("sgm.evidencias.dir");
        if (dir == null || dir.isBlank()) {
            dir = System.getenv("SGM_EVIDENCIAS_DIR");
        }
        if (dir == null || dir.isBlank()) {
            return Paths.get(System.getProperty("user.home"), ".sigma-sgm", "evidencias");
        }
        return Paths.get(dir);
    }

    /** Ruta absoluta de un archivo; rechaza rutas que intenten salir de la carpeta (p. ej. "../"). */
    public static Path resolver(String rutaRelativa) {
        Path base = carpeta().toAbsolutePath().normalize();
        Path archivo = base.resolve(rutaRelativa).normalize();
        if (!archivo.startsWith(base)) {
            throw new IllegalArgumentException("Ruta de evidencia inválida: " + rutaRelativa);
        }
        return archivo;
    }

    public static void guardar(String rutaRelativa, byte[] datos) {
        try {
            Path archivo = resolver(rutaRelativa);
            Files.createDirectories(archivo.getParent());
            Files.write(archivo, datos, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la evidencia en " + carpeta(), e);
        }
    }

    public static boolean existe(String rutaRelativa) {
        try {
            return Files.isRegularFile(resolver(rutaRelativa));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Borra el archivo si existe; no falla si ya no estaba. */
    public static void borrar(String rutaRelativa) {
        try {
            Files.deleteIfExists(resolver(rutaRelativa));
        } catch (IOException | IllegalArgumentException e) {
            // Si no se puede borrar, queda huérfano en disco; el registro ya no existe.
        }
    }
}
