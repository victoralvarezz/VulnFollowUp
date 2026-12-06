import es.dam.vulnfollowup.model.Proveedor;
import es.dam.vulnfollowup.model.Vulnerabilidad;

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

            // Probamos las consultas de lectura de los DAO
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

            // Probamos insertar, modificar y eliminar un proveedor
            Proveedor prueba = new Proveedor(0, "Proveedor prueba JDBC",
                    "Servicio de prueba", "BAJA");

            System.out.println("Insertados: " + proveedorDAO.insertar(prueba));

            for (Proveedor p : proveedorDAO.listar()) {
                if (p.getNombre().equals("Proveedor prueba JDBC")) {

                    int id = p.getId();

                    Proveedor modificado = new Proveedor(id,
                            "Proveedor prueba JDBC", "Servicio de prueba", "ALTA");

                    System.out.println("Modificados: " + proveedorDAO.modificar(modificado));

                    System.out.println("Nueva criticidad: " +
                            proveedorDAO.buscarPorId(id).getCriticidad());

                    System.out.println("Eliminados: " + proveedorDAO.eliminar(id));

                    System.out.println("Proveedor eliminado: " +
                            (proveedorDAO.buscarPorId(id) == null));

                    break;
                }
            }

            // Probamos el CRUD de vulnerabilidades
            Vulnerabilidad pruebaVul = new Vulnerabilidad(
                    0, "VUL-PRUEBA", "Vulnerabilidad de prueba",
                    "Prueba de JDBC", java.sql.Date.valueOf("2026-12-05"),
                    "ABIERTA", "Equipo de sistemas");

            System.out.println("Vulnerabilidades insertadas: " +
                    vulnerabilidadDAO.insertar(pruebaVul));

            for (Vulnerabilidad v : vulnerabilidadDAO.listar()) {
                if (v.getCodigo().equals("VUL-PRUEBA")) {

                    int id = v.getId();

                    Vulnerabilidad modificada = new Vulnerabilidad(
                            id, "VUL-PRUEBA", "Vulnerabilidad de prueba",
                            "Prueba de JDBC", java.sql.Date.valueOf("2026-12-05"),
                            "CERRADA", "Equipo de sistemas");

                    System.out.println("Vulnerabilidades modificadas: " +
                            vulnerabilidadDAO.modificar(modificada));

                    System.out.println("Nuevo estado: " +
                            vulnerabilidadDAO.buscarPorId(id).getEstado());

                    System.out.println("Vulnerabilidades eliminadas: " +
                            vulnerabilidadDAO.eliminar(id));

                    System.out.println("Vulnerabilidad eliminada: " +
                            (vulnerabilidadDAO.buscarPorId(id) == null));

                    break;
                }
            }

        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}