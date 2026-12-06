import es.dam.vulnfollowup.model.Proveedor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ProveedorDAO {

    public List<Proveedor> listar() throws SQLException {
        List<Proveedor> proveedores = new ArrayList<>();
        String sql = "SELECT id, nombre, servicio, criticidad FROM proveedores ORDER BY id";

        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Proveedor proveedor = new Proveedor(
                        rs.getInt("id"),
                        rs.getString("nombre"),
                        rs.getString("servicio"),
                        rs.getString("criticidad")
                );
                proveedores.add(proveedor);
            }
        }

        return proveedores;
    }

    public Proveedor buscarPorId(int id) throws SQLException {
        String sql = "SELECT id, nombre, servicio, criticidad FROM proveedores WHERE id = ?";

        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Proveedor(
                            rs.getInt("id"),
                            rs.getString("nombre"),
                            rs.getString("servicio"),
                            rs.getString("criticidad")
                    );
                }
            }
        }

        return null;
    }

    public int insertar(Proveedor proveedor) throws SQLException {
        String sql = "INSERT INTO proveedores (nombre, servicio, criticidad) VALUES (?, ?, ?)";

        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, proveedor.getNombre());
            ps.setString(2, proveedor.getServicio());
            ps.setString(3, proveedor.getCriticidad());
            return ps.executeUpdate();
        }
    }

    public int modificar(Proveedor proveedor) throws SQLException {
        String sql = "UPDATE proveedores SET nombre = ?, servicio = ?, criticidad = ? WHERE id = ?";

        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, proveedor.getNombre());
            ps.setString(2, proveedor.getServicio());
            ps.setString(3, proveedor.getCriticidad());
            ps.setInt(4, proveedor.getId());
            return ps.executeUpdate();
        }
    }

    public int eliminar(int id) throws SQLException {
        // LA BASE DE DATOS IMPIDE BORRAR UN PROVEEDOR CON ACTIVOS ASOCIADOS
        String sql = "DELETE FROM proveedores WHERE id = ?";

        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }
}
