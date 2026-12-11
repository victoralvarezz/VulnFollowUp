package es.dam.vulnfollowup.config;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.util.Scanner;

public class GenerarUsuariosPrueba {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        generarUsuario("admin", "ADMIN", scanner);
        generarUsuario("analyst", "ANALYST", scanner);
        generarUsuario("viewer", "VIEWER", scanner);

        scanner.close();
    }

    private static void generarUsuario(String username,
                                       String rol,
                                       Scanner scanner) {

        System.out.println("Contraseña para " + username + ":");
        String password = scanner.nextLine();

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode(password);

        System.out.println(
                "INSERT INTO usuarios (username, password_hash, rol) VALUES ('"
                        + username + "', '" + hash + "', '" + rol + "') "
                        + "ON DUPLICATE KEY UPDATE password_hash = VALUES(password_hash);"
        );
    }
}