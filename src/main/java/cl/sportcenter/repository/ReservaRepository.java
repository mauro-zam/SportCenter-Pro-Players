package cl.sportcenter.repository;

import cl.sportcenter.dao.*;
import cl.sportcenter.model.*;

import java.sql.SQLException;
import java.time.*;
import java.util.*;

/**
 * Reglas de negocio y validaciones de las operaciones de la aplicación.
 */
public class ReservaRepository {
    private final SportCenterDao dao;

    public ReservaRepository() {
        this(new MySqlSportCenterDao());
    }

    public ReservaRepository(SportCenterDao d) {
        dao = d;
    }

    public List<Cliente> clientes() throws SQLException {
        return dao.listarClientes();
    }

    public List<Cancha> canchas() throws SQLException {
        return dao.listarCanchas();
    }

    public List<String> bloqueos() throws SQLException {
        return dao.listarBloqueos();
    }

    public List<Reserva> reservas() throws SQLException {
        actualizarEstados();
        return dao.listarReservas();
    }

    public void guardarCliente(Cliente c) throws SQLException {
        validarRut(c.getRut());
        dao.guardarCliente(new Cliente(normalizarRut(c.getRut()), c.getNombre(), c.getTelefono(), c.getCorreo()));
    }

    public void eliminarCliente(String rut) throws SQLException {
        dao.eliminarCliente(normalizarRut(rut));
    }

    public void guardarNuevaReserva(Reserva r, int cantidad) throws SQLException {
        validarFechaHora(r.getFecha(), r.getHoraInicio());
        if (cantidad < 1 || cantidad > 3) throw new IllegalArgumentException("Selecciona entre uno y tres bloques.");
        if (r.getHoraInicio().getHour() + cantidad > 24)
            throw new IllegalArgumentException("Los bloques no pueden pasar de las 00:00.");
        List<Reserva> nuevas = new ArrayList<>();
        for (int i = 0; i < cantidad; i++) {
            LocalTime h = r.getHoraInicio().plusHours(i);
            validarDisponible(r.getCancha(), r.getFecha(), h, null);
            nuevas.add(r instanceof ReservaFutbol ? new ReservaFutbol("RES-A-0000", r.getFecha(), h, r.getCliente(), r.getCancha(), r.getModalidad(), r.getSuperficie(), EstadoReserva.SOLICITADA) : new ReservaTenis("RES-A-0000", r.getFecha(), h, r.getCliente(), r.getCancha(), r.getModalidad(), r.getSuperficie(), EstadoReserva.SOLICITADA));
        }
        dao.crearReservas(nuevas);
    }

    public void actualizar(Reserva r, String codigo) throws SQLException {
        validarFechaHora(r.getFecha(), r.getHoraInicio());
        if (r.getEstado() == EstadoReserva.REALIZADA || r.getEstado() == EstadoReserva.ANULADA)
            throw new IllegalArgumentException("Esta reserva ya no se puede editar.");
        validarDisponible(r.getCancha(), r.getFecha(), r.getHoraInicio(), codigo);
        dao.actualizarReserva(r);
    }

    public void eliminar(String codigo) throws SQLException {
        Reserva r = buscar(codigo);
        if (r.getEstado() == EstadoReserva.REALIZADA || r.getEstado() == EstadoReserva.ANULADA)
            throw new IllegalArgumentException("No se puede eliminar una reserva cerrada.");
        dao.eliminarReserva(codigo);
    }

    public void confirmar(String codigo) throws SQLException {
        Reserva r = buscar(codigo);
        if (!LocalDateTime.of(r.getFecha(), r.getHoraInicio()).isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("El bloque ya comenzó.");
        ((Confirmable) r).confirmarReserva();
        dao.cambiarEstado(codigo, EstadoReserva.CONFIRMADA);
    }

    public void anular(String codigo) throws SQLException {
        Reserva r = buscar(codigo);
        if (r.getEstado() == EstadoReserva.ANULADA || r.getEstado() == EstadoReserva.REALIZADA || !LocalDateTime.of(r.getFecha(), r.getHoraInicio()).isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("La reserva no se puede anular ahora.");
        dao.cambiarEstado(codigo, EstadoReserva.ANULADA);
    }

    public void bloquear(Cancha c, LocalDate f, LocalTime h, String motivo) throws SQLException {
        validarFechaHora(f, h);
        if (h.isBefore(LocalTime.of(9, 0)) || h.isAfter(LocalTime.of(23, 0)))
            throw new IllegalArgumentException("Bloqueo permitido desde las 09:00 hasta las 23:00.");
        if (motivo == null || motivo.isBlank()) throw new IllegalArgumentException("Escribe el motivo del bloqueo.");
        validarDisponible(c, f, h, null);
        dao.crearBloqueo(c.getCodigo(), f, h, motivo.trim());
    }

    public void quitarBloqueo(int id) throws SQLException {
        dao.eliminarBloqueo(id);
    }

    private void validarFechaHora(LocalDate f, LocalTime h) {
        if (f == null || h == null) throw new IllegalArgumentException("Fecha y hora son obligatorias.");
        if (f.isBefore(LocalDate.now())) throw new IllegalArgumentException("La fecha no puede ser anterior a hoy.");
        if (!LocalDateTime.of(f, h).isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("La hora de inicio ya pasó.");
    }

    private void validarDisponible(Cancha c, LocalDate f, LocalTime h, String ignora) throws SQLException {
        if (!dao.horarioDisponible(c.getCodigo(), f, h, ignora))
            throw new IllegalArgumentException(
                    "La cancha " + c.getCodigo()
                            + " ya está ocupada o bloqueada el "
                            + f.format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy"))
                            + " a las " + h
                            + ". Elige otra hora o cancha.");
    }

    private Reserva buscar(String code) throws SQLException {
        return dao.listarReservas().stream().filter(r -> r.getCodigoReserva().equals(code)).findFirst().orElseThrow(() -> new IllegalArgumentException("No se encontró la reserva."));
    }

    private void actualizarEstados() throws SQLException {
        LocalDateTime now = LocalDateTime.now();
        for (Reserva r : dao.listarReservas()) {
            LocalDateTime start = LocalDateTime.of(r.getFecha(), r.getHoraInicio());
            if (r.getEstado() == EstadoReserva.SOLICITADA && (!now.isBefore(r.getCreadaEn().plusMinutes(30)) || !now.isBefore(start)))
                dao.cambiarEstado(r.getCodigoReserva(), EstadoReserva.ANULADA);
            else if (r.getEstado() == EstadoReserva.CONFIRMADA && !now.isBefore(start.plusHours(1)))
                dao.cambiarEstado(r.getCodigoReserva(), EstadoReserva.REALIZADA);
        }
    }

    public static String normalizarRut(String r) {
        return r == null ? "" : r.replace(".", "").replace("-", "").replace(" ", "").toUpperCase(Locale.ROOT);
    }

    public static String formatearRut(String r) {
        String n = normalizarRut(r);
        return n.length() > 1 ? n.substring(0, n.length() - 1) + "-" + n.substring(n.length() - 1) : n;
    }

    public static void validarRut(String rut) {
        String n = normalizarRut(rut);
        if (!n.matches("\\d{7,8}[0-9K]")) throw new IllegalArgumentException("RUT no válido.");
        String body = n.substring(0, n.length() - 1);
        int sum = 0, m = 2;
        for (int i = body.length() - 1; i >= 0; i--) {
            sum += (body.charAt(i) - '0') * m;
            m = m == 7 ? 2 : m + 1;
        }
        int x = 11 - sum % 11;
        char dv = x == 11 ? '0' : x == 10 ? 'K' : (char) ('0' + x);
        if (n.charAt(n.length() - 1) != dv) throw new IllegalArgumentException("RUT no válido.");
    }
}
