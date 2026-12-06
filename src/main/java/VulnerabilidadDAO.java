import es.dam.vulnfollowup.model.Vulnerabilidad;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class VulnerabilidadDAO {

    public List<Vulnerabilidad> listar() throws SQLException {
        List<Vulnerabilidad> vulnerabilidades = new ArrayList<>();
        String sql = "SELECT id, codigo, titulo, descripcion, fecha_deteccion, estado, responsable "
                + "FROM vulnerabilidades ORDER BY id";

        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Vulnerabilidad vulnerabilidad = new Vulnerabilidad(
                        rs.getInt("id"),
                        rs.getString("codigo"),
                        rs.getString("titulo"),
                        rs.getString("descripcion"),
                        rs.getDate("fecha_deteccion"),
                        rs.getString("estado"),
                        rs.getString("responsable")
                );
                vulnerabilidades.add(vulnerabilidad);
            }
        }

        return vulnerabilidades;
    }

    public Vulnerabilidad buscarPorId(int id) throws SQLException {
        String sql = "SELECT id, codigo, titulo, descripcion, fecha_deteccion, estado, responsable "
                + "FROM vulnerabilidades WHERE id = ?";

        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Vulnerabilidad(
                            rs.getInt("id"),
                            rs.getString("codigo"),
                            rs.getString("titulo"),
                            rs.getString("descripcion"),
                            rs.getDate("fecha_deteccion"),
                            rs.getString("estado"),
                            rs.getString("responsable")
                    );
                }
            }
        }

        return null;
    }

    public int insertar(Vulnerabilidad vulnerabilidad) throws SQLException {
        String sql = "INSERT INTO vulnerabilidades (codigo, titulo, descripcion, fecha_deteccion, "
                + "estado, responsable) VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, vulnerabilidad.getCodigo());
            ps.setString(2, vulnerabilidad.getTitulo());
            ps.setString(3, vulnerabilidad.getDescripcion());
            ps.setDate(4, vulnerabilidad.getFechaDeteccion());
            ps.setString(5, vulnerabilidad.getEstado());
            ps.setString(6, vulnerabilidad.getResponsable());
            return ps.executeUpdate();
        }
    }

    public int modificar(Vulnerabilidad vulnerabilidad) throws SQLException {
        String sql = "UPDATE vulnerabilidades SET codigo = ?, titulo = ?, descripcion = ?, "
                + "fecha_deteccion = ?, estado = ?, responsable = ? WHERE id = ?";

        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, vulnerabilidad.getCodigo());
            ps.setString(2, vulnerabilidad.getTitulo());
            ps.setString(3, vulnerabilidad.getDescripcion());
            ps.setDate(4, vulnerabilidad.getFechaDeteccion());
            ps.setString(5, vulnerabilidad.getEstado());
            ps.setString(6, vulnerabilidad.getResponsable());
            ps.setInt(7, vulnerabilidad.getId());
            return ps.executeUpdate();
        }
    }

    public int eliminar(int id) throws SQLException {
        // LA RELACION CON ACTIVOS PUEDE IMPEDIR EL BORRADO
        String sql = "DELETE FROM vulnerabilidades WHERE id = ?";

        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }
}
