import java.sql.Connection;
import java.sql.SQLException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

public class PruebaConexion {

    public static void main(String[] args) {

        try (Connection cn = ConexionBD.conectar()) {

            System.out.println("Conexion correcta a VulnFollowUp");

            String sql = "SELECT id, nombre, servicio, criticidad FROM proveedores";

            try (PreparedStatement ps = cn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    System.out.println(
                            rs.getInt("id") + " - " +
                                    rs.getString("nombre") + " - " +
                                    rs.getString("servicio") + " - " +
                                    rs.getString("criticidad")
                    );
                }
            }

            // PROBAMOS SOLO CONSULTAS DE LECTURA DE LOS DAO
            ProveedorDAO proveedorDAO = new ProveedorDAO();
            List<Proveedor> proveedores = proveedorDAO.listar();
            System.out.println("Proveedores encontrados con DAO: " + proveedores.size());
            if (!proveedores.isEmpty()) {
                Proveedor proveedor = proveedorDAO.buscarPorId(proveedores.get(0).getId());
                System.out.println("Proveedor buscado: " + proveedor.getNombre());
            }

            VulnerabilidadDAO vulnerabilidadDAO = new VulnerabilidadDAO();
            List<Vulnerabilidad> vulnerabilidades = vulnerabilidadDAO.listar();
            System.out.println("Vulnerabilidades encontradas con DAO: " + vulnerabilidades.size());
            if (!vulnerabilidades.isEmpty()) {
                Vulnerabilidad vulnerabilidad = vulnerabilidadDAO.buscarPorId(vulnerabilidades.get(0).getId());
                System.out.println("Vulnerabilidad buscada: " + vulnerabilidad.getCodigo());
            }

        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
