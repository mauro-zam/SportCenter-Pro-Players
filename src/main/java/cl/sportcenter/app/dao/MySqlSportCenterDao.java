package cl.sportcenter.dao;

import cl.sportcenter.model.*;

import java.sql.*;
import java.time.*;
import java.util.*;

public class MySqlSportCenterDao implements SportCenterDao {
    public List<Cliente> listarClientes() throws SQLException {
        List<Cliente> l = new ArrayList<>();
        try (Connection c = DbConnection.abrir(); PreparedStatement p = c.prepareStatement("SELECT * FROM cliente ORDER BY nombre"); ResultSet r = p.executeQuery()) {
            while (r.next()) l.add(cliente(r));
        }
        return l;
    }

    private Cliente cliente(ResultSet r) throws SQLException {
        return new Cliente(r.getString("rut"), r.getString("nombre"), r.getString("telefono"), r.getString("correo"));
    }

    public Cliente buscarCliente(String rut) throws SQLException {
        try (Connection c = DbConnection.abrir(); PreparedStatement p = c.prepareStatement("SELECT * FROM cliente WHERE rut=?")) {
            p.setString(1, rut);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? cliente(r) : null;
            }
        }
    }

    public void guardarCliente(Cliente x) throws SQLException {
        String q = "INSERT INTO cliente(rut,nombre,telefono,correo) VALUES(?,?,?,?) ON DUPLICATE KEY UPDATE nombre=VALUES(nombre),telefono=VALUES(telefono),correo=VALUES(correo)";
        try (Connection c = DbConnection.abrir(); PreparedStatement p = c.prepareStatement(q)) {
            p.setString(1, x.getRut());
            p.setString(2, x.getNombre());
            p.setString(3, x.getTelefono());
            p.setString(4, x.getCorreo());
            p.executeUpdate();
        }
    }

    public void eliminarCliente(String rut) throws SQLException {
        try (Connection c = DbConnection.abrir(); PreparedStatement p = c.prepareStatement("DELETE FROM cliente WHERE rut=?")) {
            p.setString(1, rut);
            p.executeUpdate();
        }
    }

    public List<Cancha> listarCanchas() throws SQLException {
        List<Cancha> l = new ArrayList<>();
        try (Connection c = DbConnection.abrir(); PreparedStatement p = c.prepareStatement("SELECT * FROM cancha ORDER BY codigo"); ResultSet r = p.executeQuery()) {
            while (r.next())
                l.add(new Cancha(r.getString("codigo"), r.getString("tipo"), r.getString("modalidad"), r.getString("superficie")));
        }
        return l;
    }

    private String selectReservas() {
        return "SELECT r.*,c.nombre,c.telefono,c.correo,k.tipo,k.modalidad km,k.superficie ks FROM reserva r JOIN cliente c ON c.rut=r.rut_cliente JOIN cancha k ON k.codigo=r.codigo_cancha";
    }

    public List<Reserva> listarReservas() throws SQLException {
        List<Reserva> l = new ArrayList<>();
        try (Connection c = DbConnection.abrir(); PreparedStatement p = c.prepareStatement(selectReservas() + " ORDER BY fecha,hora_inicio"); ResultSet r = p.executeQuery()) {
            while (r.next()) {
                Cliente cl = new Cliente(r.getString("rut_cliente"), r.getString("nombre"), r.getString("telefono"), r.getString("correo"));
                Cancha ca = new Cancha(r.getString("codigo_cancha"), r.getString("tipo"), r.getString("km"), r.getString("ks"));
                LocalDate f = r.getDate("fecha").toLocalDate();
                LocalTime h = r.getTime("hora_inicio").toLocalTime();
                EstadoReserva e = EstadoReserva.valueOf(r.getString("estado"));
                String m = r.getString("modalidad"), s = r.getString("superficie");
                Reserva x = r.getString("tipo").equals("Fútbol") ? new ReservaFutbol(r.getString("codigo"), f, h, cl, ca, m, s, e) : new ReservaTenis(r.getString("codigo"), f, h, cl, ca, m, s, e);
                x.setCreadaEn(r.getTimestamp("creada_en").toLocalDateTime());
                l.add(x);
            }
        }
        return l;
    }

    public void crearReservas(List<Reserva> list) throws SQLException {
        String q = "INSERT INTO reserva(fecha,hora_inicio,estado,modalidad,superficie,rut_cliente,codigo_cancha) VALUES(?,?,?,?,?,?,?)";
        try (Connection c = DbConnection.abrir()) {
            c.setAutoCommit(false);
            try (PreparedStatement p = c.prepareStatement(q, Statement.RETURN_GENERATED_KEYS); PreparedStatement u = c.prepareStatement("UPDATE reserva SET codigo=? WHERE id=?")) {
                for (Reserva r : list) {
                    p.setDate(1, java.sql.Date.valueOf(r.getFecha()));
                    p.setTime(2, Time.valueOf(r.getHoraInicio()));
                    p.setString(3, r.getEstado().name());
                    p.setString(4, r.getModalidad());
                    p.setString(5, r.getSuperficie());
                    p.setString(6, r.getCliente().getRut());
                    p.setString(7, r.getCancha().getCodigo());
                    p.executeUpdate();
                    try (ResultSet k = p.getGeneratedKeys()) {
                        if (!k.next()) throw new SQLException("No se generó el código de reserva.");
                        long id = k.getLong(1);
                        if (id > 9999) throw new SQLException("Máximo de códigos de reserva alcanzado.");
                        u.setString(1, String.format(Locale.ROOT, "RES-A-%04d", id));
                        u.setLong(2, id);
                        u.executeUpdate();
                    }
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void actualizarReserva(Reserva r) throws SQLException {
        try (Connection c = DbConnection.abrir(); PreparedStatement p = c.prepareStatement("UPDATE reserva SET fecha=?,hora_inicio=?,modalidad=?,superficie=?,codigo_cancha=? WHERE codigo=?")) {
            p.setDate(1, java.sql.Date.valueOf(r.getFecha()));
            p.setTime(2, Time.valueOf(r.getHoraInicio()));
            p.setString(3, r.getModalidad());
            p.setString(4, r.getSuperficie());
            p.setString(5, r.getCancha().getCodigo());
            p.setString(6, r.getCodigoReserva());
            p.executeUpdate();
        }
    }

    public void eliminarReserva(String code) throws SQLException {
        update("DELETE FROM reserva WHERE codigo=?", code, null);
    }

    public void cambiarEstado(String code, EstadoReserva e) throws SQLException {
        update("UPDATE reserva SET estado=? WHERE codigo=?", code, e);
    }

    private void update(String q, String code, EstadoReserva e) throws SQLException {
        try (Connection c = DbConnection.abrir(); PreparedStatement p = c.prepareStatement(q)) {
            if (e == null) p.setString(1, code);
            else {
                p.setString(1, e.name());
                p.setString(2, code);
            }
            p.executeUpdate();
        }
    }

    public boolean horarioDisponible(String cancha, LocalDate f, LocalTime h, String ignorar) throws SQLException {
        String ex = ignorar == null ? "" : " AND codigo<>?";
        String q = "SELECT (SELECT COUNT(*) FROM reserva WHERE codigo_cancha=? AND fecha=? AND hora_inicio=? AND estado IN ('SOLICITADA','CONFIRMADA')" + ex + ")+(SELECT COUNT(*) FROM bloqueo WHERE codigo_cancha=? AND fecha=? AND hora_inicio=?)";
        try (Connection c = DbConnection.abrir(); PreparedStatement p = c.prepareStatement(q)) {
            int i = 1;
            p.setString(i++, cancha);
            p.setDate(i++, java.sql.Date.valueOf(f));
            p.setTime(i++, Time.valueOf(h));
            if (ignorar != null) p.setString(i++, ignorar);
            p.setString(i++, cancha);
            p.setDate(i++, java.sql.Date.valueOf(f));
            p.setTime(i, Time.valueOf(h));
            try (ResultSet r = p.executeQuery()) {
                r.next();
                return r.getInt(1) == 0;
            }
        }
    }

    public void crearBloqueo(String ca, LocalDate f, LocalTime h, String m) throws SQLException {
        try (Connection c = DbConnection.abrir(); PreparedStatement p = c.prepareStatement("INSERT INTO bloqueo(codigo_cancha,fecha,hora_inicio,motivo) VALUES(?,?,?,?)")) {
            p.setString(1, ca);
            p.setDate(2, java.sql.Date.valueOf(f));
            p.setTime(3, Time.valueOf(h));
            p.setString(4, m);
            p.executeUpdate();
        }
    }

    public List<String> listarBloqueos() throws SQLException {
        List<String> l = new ArrayList<>();
        String q = "SELECT b.id,CONCAT(k.codigo,' · ',DATE_FORMAT(b.fecha,'%d-%m-%Y'),' · ',TIME_FORMAT(b.hora_inicio,'%H:%i'),' · ',b.motivo) detalle FROM bloqueo b JOIN cancha k ON k.codigo=b.codigo_cancha ORDER BY b.fecha,b.hora_inicio";
        try (Connection c = DbConnection.abrir(); PreparedStatement p = c.prepareStatement(q); ResultSet r = p.executeQuery()) {
            while (r.next()) l.add(r.getInt(1) + "|" + r.getString(2));
        }
        return l;
    }

    public void eliminarBloqueo(int id) throws SQLException {
        try (Connection c = DbConnection.abrir(); PreparedStatement p = c.prepareStatement("DELETE FROM bloqueo WHERE id=?")) {
            p.setInt(1, id);
            p.executeUpdate();
        }
    }
}

