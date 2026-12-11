package es.dam.vulnfollowup;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class InformeCsv {

    static final String ARGUMENTO_CSV = "--informe-csv";

    public static String generar(long pendientes, long criticasPendientes)
            throws InterruptedException, IOException {
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        if (!Files.isRegularFile(java)) {
            java = java.resolveSibling("java.exe");
        }

        String classpath = System.getProperty("java.class.path");
        List<String> comando = new ArrayList<>();
        comando.add(java.toString());
        if (classpath.endsWith(".jar") && !classpath.contains(System.getProperty("path.separator"))) {
            comando.addAll(List.of("-jar", classpath));
        } else {
            comando.addAll(List.of("-cp", classpath, VulnFollowUpApplication.class.getName()));
        }
        comando.addAll(List.of(ARGUMENTO_CSV, Long.toString(pendientes), Long.toString(criticasPendientes)));

        Process proceso = new ProcessBuilder(comando)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
        try {
            // El hijo solo escribe tres líneas de tamaño fijo en la salida estándar.
            if (!proceso.waitFor(10, TimeUnit.SECONDS)) {
                throw new IOException("El proceso CSV supero el tiempo de espera");
            }
            int codigo = proceso.exitValue();
            if (codigo != 0) {
                throw new IOException("El proceso CSV termino con codigo " + codigo);
            }
            return new String(proceso.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } finally {
            if (proceso.isAlive()) {
                proceso.destroyForcibly();
            }
        }
    }

    static void escribir(String[] args) {
        if (args.length != 3) {
            System.exit(2);
        }
        try {
            long pendientes = Long.parseLong(args[1]);
            long criticasPendientes = Long.parseLong(args[2]);
            if (pendientes < 0 || criticasPendientes < 0 || criticasPendientes > pendientes) {
                System.exit(2);
            }
            System.out.print("indicador,total\npendientes," + pendientes
                    + "\ncriticas_pendientes," + criticasPendientes + "\n");
        } catch (NumberFormatException e) {
            System.exit(2);
        }
    }
}
