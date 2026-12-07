package cl.duoc.pataverde.dao;

import cl.duoc.pataverde.conexion.ConexionBD;
import cl.duoc.pataverde.model.Gato;
import cl.duoc.pataverde.model.Mascota;
import cl.duoc.pataverde.model.Perro;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class MascotaDaoImpl implements MascotaDAO {
    @Override
    public List<Mascota> obtenerTodos() throws PersistenciaException {
        String sql = "SELECT id, nombre, edad, peso, id_tipo, raza, vacunado, "
                + "disponible_adopcion, vive_exterior FROM mascota ORDER BY id";
        List<Mascota> lista = new ArrayList<>();
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {
            while (resultado.next()) {
                String nombre = resultado.getString("nombre");
                int edad = resultado.getInt("edad");
                double peso = resultado.getDouble("peso");
                Mascota mascota = switch (resultado.getInt("id_tipo")) {
                    case 1 -> new Perro(nombre, edad, peso, resultado.getString("raza"),
                            resultado.getInt("vacunado") == 1, resultado.getInt("disponible_adopcion") == 1);
                    case 2 -> new Gato(nombre, edad, peso, resultado.getInt("vive_exterior") == 1);
                    default -> throw new PersistenciaException("No se pudieron cargar las mascotas. Hay un tipo desconocido.");
                };
                mascota.setId(resultado.getInt("id"));
                lista.add(mascota);
            }
            return lista;
        } catch (SQLException | IllegalArgumentException e) {
            throw new PersistenciaException("No se pudieron cargar las mascotas. Revisa la conexión y los datos.", e);
        }
    }

    @Override
    public void insertar(Mascota mascota) throws PersistenciaException {
        String sql = "INSERT INTO mascota (nombre, edad, peso, id_tipo, raza, vacunado, "
                + "disponible_adopcion, vive_exterior) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            asignarDatos(consulta, mascota);
            consulta.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo registrar la mascota. Revisa la conexión y los datos.", e);
        }
    }

    @Override
    public void actualizar(Mascota mascota) throws PersistenciaException {
        String sql = "UPDATE mascota SET nombre = ?, edad = ?, peso = ?, id_tipo = ?, raza = ?, "
                + "vacunado = ?, disponible_adopcion = ?, vive_exterior = ? WHERE id = ?";
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            asignarDatos(consulta, mascota);
            consulta.setInt(9, mascota.getId());
            if (consulta.executeUpdate() == 0) {
                throw new PersistenciaException("No se pudo actualizar. La mascota ya no existe.");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo actualizar la mascota. Revisa la conexión y los datos.", e);
        }
    }

    private void asignarDatos(PreparedStatement consulta, Mascota mascota) throws SQLException {
        consulta.setString(1, mascota.getNombre());
        consulta.setInt(2, mascota.getEdad());
        consulta.setDouble(3, mascota.getPeso());
        if (mascota instanceof Perro perro) {
            consulta.setInt(4, 1);
            consulta.setString(5, perro.getRaza());
            consulta.setInt(6, perro.isVacunado() ? 1 : 0);
            consulta.setInt(7, perro.isDisponibleAdopcion() ? 1 : 0);
            consulta.setNull(8, Types.NUMERIC);
        } else if (mascota instanceof Gato gato) {
            consulta.setInt(4, 2);
            consulta.setNull(5, Types.VARCHAR);
            consulta.setNull(6, Types.NUMERIC);
            consulta.setNull(7, Types.NUMERIC);
            consulta.setInt(8, gato.isViveExterior() ? 1 : 0);
        } else {
            throw new SQLException("Tipo de mascota desconocido.");
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        String sql = "DELETE FROM mascota WHERE id = ?";
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new PersistenciaException("No se pudo eliminar. La mascota ya no existe.");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo eliminar la mascota. Revisa la conexión.", e);
        }
    }
}
