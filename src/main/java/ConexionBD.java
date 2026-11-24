import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexionBD {

    // DATOS DE LA BASE DE DATOS LOCAL DE XAMPP
    private static final String url = "jdbc:mysql://localhost:3306/vulnfollowup";
    private static final String usuario = "root";

    public static Connection conectar() throws SQLException {
        // LA CONTRASEÑA SE CONFIGURA FUERA DEL REPOSITORIO
        String password = System.getenv("VULNFOLLOWUP_DB_PASSWORD");
        if (password == null) {
            password = "";
        }

        Connection cn = DriverManager.getConnection(url, usuario, password);
        return cn;
    }
}
