package es.dam.vulnfollowup.config;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.UUID;

public class GenerarUsuariosPrueba {

    public static void main(String[] args) {

        generarUsuario("admin", "ADMIN");
        generarUsuario("analyst", "ANALYST");
        generarUsuario("viewer", "VIEWER");
    }

    private static void generarUsuario(String username, String rol) {

        String password = UUID.randomUUID().toString();

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        String hash = encoder.encode(password);

        System.out.println("Usuario: " + username);
        System.out.println("Password: " + password);

        System.out.println(
                "UPDATE usuarios SET password_hash = '" + hash
                        + "' WHERE username = '" + username + "';"
        );
    }
}