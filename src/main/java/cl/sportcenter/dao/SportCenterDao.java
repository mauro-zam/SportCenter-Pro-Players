package cl.sportcenter.dao;

import cl.sportcenter.model.Cancha;
import cl.sportcenter.model.Cliente;
import cl.sportcenter.model.EstadoReserva;
import cl.sportcenter.model.Reserva;

import java.sql.SQLException;
import java.time.*;
import java.util.*;

public interface SportCenterDao {
    List<Cliente> listarClientes() throws SQLException;

    Cliente buscarCliente(String rut) throws SQLException;

    void guardarCliente(Cliente c) throws SQLException;

    void eliminarCliente(String rut) throws SQLException;

    List<Cancha> listarCanchas() throws SQLException;

    List<Reserva> listarReservas() throws SQLException;

    void crearReservas(List<Reserva> r) throws SQLException;

    void actualizarReserva(Reserva r) throws SQLException;

    void eliminarReserva(String codigo) throws SQLException;

    void cambiarEstado(String codigo, EstadoReserva estado) throws SQLException;

    boolean horarioDisponible(
            String cancha, LocalDate fecha, LocalTime hora, String ignorar)
            throws SQLException;

    void crearBloqueo(
            String cancha, LocalDate fecha, LocalTime hora, String motivo)
            throws SQLException;
    List<String> listarBloqueos() throws SQLException;

    void eliminarBloqueo(int id) throws SQLException;
}
