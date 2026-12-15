package cl.sportcenter.controller;

import cl.sportcenter.model.*;
import cl.sportcenter.repository.ReservaRepository;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.util.Duration;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class MainController {
    @FXML
    private Label connectionLabel;

    @FXML
    private TableView<Reserva> reservasTable;

    @FXML
    private TableColumn<Reserva, String> codigoCol, tipoCol, clienteCol, canchaCol,
            fechaCol, horaCol, precioCol, estadoCol;

    @FXML
    private TableView<Cliente> clientesTable;

    @FXML
    private TableColumn<Cliente, String> rutCol, nombreCol, telefonoCol, correoCol;

    @FXML
    private TableColumn<Cliente, Number> vigentesCol;

    @FXML
    private TableView<Cancha> canchasTable;

    @FXML
    private TableColumn<Cancha, String> canchaCodigoCol, canchaTipoCol,
            modalidadCol, superficieCol;

    @FXML
    private ListView<String> bloqueosList;

    private final ReservaRepository repo = new ReservaRepository();
    private List<Reserva> reservasCache = List.of();
    private Timeline refreshTimer;

    @FXML
    private void initialize() {
        codigoCol.setCellValueFactory(x ->
                str(x.getValue().getCodigoReserva()));
        tipoCol.setCellValueFactory(x ->
                str(x.getValue().getModalidad()));
        clienteCol.setCellValueFactory(x ->
                str(x.getValue().getCliente().getNombre()));
        canchaCol.setCellValueFactory(x ->
                str(x.getValue().getCancha().getCodigo()));
        fechaCol.setCellValueFactory(x ->
                str(x.getValue().getFecha().toString()));
        horaCol.setCellValueFactory(x ->
                str(x.getValue().getHoraInicio().toString()));
        precioCol.setCellValueFactory(x ->
                str(String.format("$%,d", x.getValue().calcularPrecio())
                        .replace(',', '.')));
        estadoCol.setCellValueFactory(x ->
                str(x.getValue().getEstado().getEtiqueta()));

        rutCol.setCellValueFactory(x ->
                str(ReservaRepository.formatearRut(x.getValue().getRut())));
        nombreCol.setCellValueFactory(x ->
                str(x.getValue().getNombre()));
        telefonoCol.setCellValueFactory(x ->
                str(x.getValue().getTelefono()));
        correoCol.setCellValueFactory(x ->
                str(x.getValue().getCorreo()));
        vigentesCol.setCellValueFactory(x ->
                new javafx.beans.property.SimpleIntegerProperty(
                        (int) reservasActivas(x.getValue().getRut())));

        canchaCodigoCol.setCellValueFactory(x ->
                str(x.getValue().getCodigo()));
        canchaTipoCol.setCellValueFactory(x ->
                str(x.getValue().getTipo()));
        modalidadCol.setCellValueFactory(x ->
                str(x.getValue().getModalidad()));
        superficieCol.setCellValueFactory(x ->
                str(x.getValue().getSuperficie()));

        actualizar();

        refreshTimer = new Timeline(
                new KeyFrame(Duration.seconds(30), e -> actualizar()));
        refreshTimer.setCycleCount(Animation.INDEFINITE);
        refreshTimer.play();
    }

    private javafx.beans.property.SimpleStringProperty str(String v) {
        return new javafx.beans.property.SimpleStringProperty(v);
    }

    private long reservasActivas(String rut) {
        return reservasCache.stream()
                .filter(r -> r.getCliente().getRut().equals(rut)
                        && (r.getEstado() == EstadoReserva.SOLICITADA
                        || r.getEstado() == EstadoReserva.CONFIRMADA))
                .count();
    }

    @FXML
    private void actualizar() {
        try {
            reservasCache = repo.reservas();
            reservasTable.setItems(
                    FXCollections.observableArrayList(reservasCache));

            List<Cliente> cs = repo.clientes();
            clientesTable.setItems(FXCollections.observableArrayList(cs));

            canchasTable.setItems(
                    FXCollections.observableArrayList(repo.canchas()));

            bloqueosList.setItems(FXCollections.observableArrayList(
                    repo.bloqueos().stream()
                            .map(s -> s.substring(s.indexOf('|') + 1))
                            .toList()));

            connectionLabel.setText("MySQL conectado");
            connectionLabel.getStyleClass().setAll("status-ok");
        } catch (SQLException e) {
            connectionLabel.setText("MySQL sin conexión");
            connectionLabel.getStyleClass().setAll("status-error");
        }
    }

    @FXML
    private void agregarCliente() {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Agregar cliente");
        d.getDialogPane().getButtonTypes()
                .addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField rut = new TextField();
        TextField nombre = new TextField();
        TextField tel = new TextField();
        TextField mail = new TextField();

        rut.setPromptText("12345678-5");
        nombre.setPromptText("Nombre completo");
        tel.setPromptText("9 dígitos, sin espacios");
        mail.setPromptText("correo@ejemplo.cl");

        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(9);
        g.setPadding(new Insets(14));
        g.addRow(0, new Label("RUT (sin puntos, con guion)"), rut);
        g.addRow(1, new Label("Nombre"), nombre);
        g.addRow(2, new Label("Teléfono"), tel);
        g.addRow(3, new Label("Correo"), mail);

        d.getDialogPane().setContent(g);

        Button ok = (Button) d.getDialogPane()
                .lookupButton(ButtonType.OK);

        ok.addEventFilter(ActionEvent.ACTION, e -> {
            try {
                ReservaRepository.validarRut(rut.getText());
                repo.guardarCliente(new Cliente(
                        ReservaRepository.normalizarRut(rut.getText()),
                        nombre.getText(),
                        tel.getText(),
                        mail.getText()));
                actualizar();
            } catch (Exception ex) {
                e.consume();
                error(ex.getMessage());
            }
        });

        d.showAndWait();
    }

    @FXML
    private void editarCliente() {
        Cliente c = clientesTable.getSelectionModel().getSelectedItem();

        if (c == null) {
            info("Selecciona un cliente.");
            return;
        }

        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Editar cliente");
        d.getDialogPane().getButtonTypes()
                .addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField nombre = new TextField(c.getNombre());
        TextField tel = new TextField(c.getTelefono());
        TextField mail = new TextField(c.getCorreo());

        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(9);
        g.setPadding(new Insets(12));
        g.addRow(0, new Label("RUT"),
                new Label(ReservaRepository.formatearRut(c.getRut())));
        g.addRow(1, new Label("Nombre"), nombre);
        g.addRow(2, new Label("Teléfono"), tel);
        g.addRow(3, new Label("Correo"), mail);

        d.getDialogPane().setContent(g);

        Button ok = (Button) d.getDialogPane()
                .lookupButton(ButtonType.OK);

        ok.addEventFilter(ActionEvent.ACTION, e -> {
            try {
                repo.guardarCliente(new Cliente(
                        c.getRut(),
                        nombre.getText(),
                        tel.getText(),
                        mail.getText()));
                actualizar();
            } catch (Exception ex) {
                e.consume();
                error(ex.getMessage());
            }
        });

        d.showAndWait();
    }

    @FXML
    private void eliminarCliente() {
        Cliente c = clientesTable.getSelectionModel().getSelectedItem();

        if (c == null) {
            info("Selecciona un cliente.");
            return;
        }

        if (confirmar("¿Eliminar al cliente seleccionado?")) {
            try {
                repo.eliminarCliente(c.getRut());
                actualizar();
            } catch (Exception e) {
                error(e.getMessage());
            }
        }
    }

    @FXML
    private void nuevaReserva() {
        try {
            List<Cliente> clients = repo.clientes();
            List<Cancha> courts = repo.canchas();

            if (clients.isEmpty()) {
                info("Primero agrega un cliente.");
                return;
            }

            Dialog<ButtonType> d = new Dialog<>();
            d.setTitle("Nueva reserva");
            d.getDialogPane().getButtonTypes()
                    .addAll(ButtonType.OK, ButtonType.CANCEL);
            d.getDialogPane().setPrefSize(520, 360);
            d.setResizable(true);

            ComboBox<Cliente> cl =
                    new ComboBox<>(FXCollections.observableArrayList(clients));
            cl.setPromptText("Cliente");

            ComboBox<Cancha> ca =
                    new ComboBox<>(FXCollections.observableArrayList(courts));
            ca.getSelectionModel().selectFirst();

            Label modalidadLabel = new Label("Modalidad");
            ComboBox<String> modalidadTenis =
                    new ComboBox<>(FXCollections.observableArrayList(
                            "Single", "Dobles"));
            modalidadTenis.getSelectionModel().selectFirst();

            boolean esTenisInicial = ca.getValue() != null
                    && ca.getValue().getTipo().equals("Tenis");

            modalidadLabel.setVisible(esTenisInicial);
            modalidadLabel.setManaged(esTenisInicial);
            modalidadTenis.setVisible(esTenisInicial);
            modalidadTenis.setManaged(esTenisInicial);

            ca.valueProperty().addListener((obs, anterior, seleccionada) -> {
                boolean esTenis = seleccionada != null
                        && seleccionada.getTipo().equals("Tenis");

                modalidadLabel.setVisible(esTenis);
                modalidadLabel.setManaged(esTenis);
                modalidadTenis.setVisible(esTenis);
                modalidadTenis.setManaged(esTenis);
            });

            DatePicker date = new DatePicker(LocalDate.now());

            ComboBox<String> hour =
                    new ComboBox<>(FXCollections.observableArrayList(hours()));
            hour.getSelectionModel().selectFirst();

            ComboBox<Integer> count =
                    new ComboBox<>(FXCollections.observableArrayList(1, 2, 3));
            count.getSelectionModel().selectFirst();

            GridPane g = new GridPane();
            g.setHgap(10);
            g.setVgap(9);
            g.setPadding(new Insets(12));
            g.addRow(0, new Label("Cliente"), cl);
            g.addRow(1, new Label("Cancha"), ca);
            g.addRow(2, modalidadLabel, modalidadTenis);
            g.addRow(3, new Label("Fecha"), date);
            g.addRow(4, new Label("Hora de inicio"), hour);
            g.addRow(5, new Label("Bloques consecutivos"), count);

            d.getDialogPane().setContent(g);

            Button ok = (Button) d.getDialogPane()
                    .lookupButton(ButtonType.OK);

            ok.addEventFilter(ActionEvent.ACTION, e -> {
                try {
                    if (cl.getValue() == null)
                        throw new IllegalArgumentException("Selecciona un cliente.");
                    if (ca.getValue() == null)
                        throw new IllegalArgumentException("Selecciona una cancha.");
                    if (date.getValue() == null)
                        throw new IllegalArgumentException("Selecciona una fecha.");
                    if (hour.getValue() == null)
                        throw new IllegalArgumentException("Selecciona una hora disponible.");
                    if (count.getValue() == null)
                        throw new IllegalArgumentException("Selecciona la cantidad de bloques.");

                    Cancha court = ca.getValue();

                    String mode = court.getTipo().equals("Fútbol")
                            ? court.getModalidad()
                            : modalidadTenis.getValue();

                    Reserva r = court.getTipo().equals("Fútbol")
                            ? new ReservaFutbol(
                            "RES-A-0000",
                            date.getValue(),
                            LocalTime.parse(hour.getValue()),
                            cl.getValue(),
                            court,
                            mode,
                            court.getSuperficie(),
                            EstadoReserva.SOLICITADA)
                            : new ReservaTenis(
                            "RES-A-0000",
                            date.getValue(),
                            LocalTime.parse(hour.getValue()),
                            cl.getValue(),
                            court,
                            mode,
                            court.getSuperficie(),
                            EstadoReserva.SOLICITADA);

                    Alert a = new Alert(
                            Alert.AlertType.CONFIRMATION,
                            "Si el pago no se registra dentro de 30 minutos, "
                                    + "la reserva quedará anulada automáticamente. "
                                    + "¿Deseas continuar?",
                            ButtonType.OK,
                            ButtonType.CANCEL);
                    a.setHeaderText("Aviso de pago");

                    if (a.showAndWait().orElse(ButtonType.CANCEL)
                            != ButtonType.OK) {
                        e.consume();
                        return;
                    }

                    repo.guardarNuevaReserva(r, count.getValue());
                    actualizar();
                } catch (Exception ex) {
                    e.consume();
                    error(ex.getMessage());
                }
            });

            d.showAndWait();
        } catch (Exception e) {
            error(e.getMessage());
        }
    }

    @FXML
    private void editarReserva() {
        Reserva r = seleccion();
        if (r == null) {
            return;
        }

        try {
            List<Cancha> cs = repo.canchas().stream()
                    .filter(c -> c.getTipo().equals(r.getCancha().getTipo()))
                    .toList();

            ComboBox<Cancha> ca =
                    new ComboBox<>(FXCollections.observableArrayList(cs));

            cs.stream()
                    .filter(c -> c.getCodigo().equals(r.getCancha().getCodigo()))
                    .findFirst()
                    .ifPresent(ca.getSelectionModel()::select);

            DatePicker date = new DatePicker(r.getFecha());

            ComboBox<String> hour =
                    new ComboBox<>(FXCollections.observableArrayList(hours()));
            hour.setValue(r.getHoraInicio().toString());

            GridPane g = new GridPane();
            g.setHgap(10);
            g.setVgap(9);
            g.addRow(0, new Label("Cancha"), ca);
            g.addRow(1, new Label("Fecha"), date);
            g.addRow(2, new Label("Hora"), hour);

            Dialog<ButtonType> d = new Dialog<>();
            d.setTitle("Editar reserva");
            d.getDialogPane().getButtonTypes()
                    .addAll(ButtonType.OK, ButtonType.CANCEL);
            d.getDialogPane().setContent(g);

            Button ok = (Button) d.getDialogPane()
                    .lookupButton(ButtonType.OK);

            ok.addEventFilter(ActionEvent.ACTION, e -> {
                try {
                    Cancha court = ca.getValue();

                    Reserva edit = court.getTipo().equals("Fútbol")
                            ? new ReservaFutbol(
                            r.getCodigoReserva(),
                            date.getValue(),
                            LocalTime.parse(hour.getValue()),
                            r.getCliente(),
                            court,
                            court.getModalidad(),
                            court.getSuperficie(),
                            r.getEstado())
                            : new ReservaTenis(
                            r.getCodigoReserva(),
                            date.getValue(),
                            LocalTime.parse(hour.getValue()),
                            r.getCliente(),
                            court,
                            r.getModalidad(),
                            court.getSuperficie(),
                            r.getEstado());

                    edit.setCreadaEn(r.getCreadaEn());
                    repo.actualizar(edit, r.getCodigoReserva());
                    actualizar();
                } catch (Exception ex) {
                    e.consume();
                    error(ex.getMessage());
                }
            });

            d.showAndWait();
        } catch (Exception e) {
            error(e.getMessage());
        }
    }

    @FXML
    private void confirmarPago() {
        Reserva r = seleccion();

        if (r != null) {
            try {
                repo.confirmar(r.getCodigoReserva());
                actualizar();
            } catch (Exception e) {
                error(e.getMessage());
            }
        }
    }

    @FXML
    private void anularReserva() {
        Reserva r = seleccion();

        if (r != null) {
            try {
                repo.anular(r.getCodigoReserva());
                actualizar();
            } catch (Exception e) {
                error(e.getMessage());
            }
        }
    }

    @FXML
    private void eliminarReserva() {
        Reserva r = seleccion();

        if (r != null && confirmar("¿Eliminar esta reserva?")) {
            try {
                repo.eliminar(r.getCodigoReserva());
                actualizar();
            } catch (Exception e) {
                error(e.getMessage());
            }
        }
    }

    @FXML
    private void bloquear() {
        try {
            List<Cancha> cs = repo.canchas();

            ComboBox<Cancha> ca =
                    new ComboBox<>(FXCollections.observableArrayList(cs));
            ca.getSelectionModel().selectFirst();

            DatePicker date = new DatePicker(LocalDate.now());

            ComboBox<String> hour =
                    new ComboBox<>(FXCollections.observableArrayList(hours()));
            hour.getSelectionModel().selectFirst();

            TextField reason = new TextField();

            GridPane g = new GridPane();
            g.setHgap(8);
            g.setVgap(8);
            g.addRow(0, new Label("Cancha"), ca);
            g.addRow(1, new Label("Fecha"), date);
            g.addRow(2, new Label("Hora"), hour);
            g.addRow(3, new Label("Motivo"), reason);

            Dialog<ButtonType> d = new Dialog<>();
            d.setTitle("Bloquear bloque horario");
            d.getDialogPane().getButtonTypes()
                    .addAll(ButtonType.OK, ButtonType.CANCEL);
            d.getDialogPane().setContent(g);

            d.showAndWait().ifPresent(b -> {
                if (b == ButtonType.OK) {
                    try {
                        repo.bloquear(
                                ca.getValue(),
                                date.getValue(),
                                LocalTime.parse(hour.getValue()),
                                reason.getText());
                        actualizar();
                    } catch (Exception e) {
                        error(e.getMessage());
                    }
                }
            });
        } catch (Exception e) {
            error(e.getMessage());
        }
    }

    @FXML
    private void quitarBloqueo() {
        int ix = bloqueosList.getSelectionModel().getSelectedIndex();

        if (ix < 0) {
            info("Selecciona un bloqueo.");
            return;
        }

        try {
            List<String> list = repo.bloqueos();
            repo.quitarBloqueo(Integer.parseInt(list.get(ix).split("\\|")[0]));
            actualizar();
        } catch (Exception e) {
            error(e.getMessage());
        }
    }

    private List<String> hours() {
        return java.util.stream.IntStream.rangeClosed(9, 23)
                .mapToObj(i -> String.format("%02d:00", i))
                .toList();
    }

    private Reserva seleccion() {
        Reserva r = reservasTable.getSelectionModel().getSelectedItem();

        if (r == null) {
            info("Selecciona una reserva.");
        }

        return r;
    }

    private boolean confirmar(String m) {
        return new Alert(
                Alert.AlertType.CONFIRMATION,
                m,
                ButtonType.YES,
                ButtonType.NO)
                .showAndWait()
                .orElse(ButtonType.NO) == ButtonType.YES;
    }

    private void info(String m) {
        new Alert(Alert.AlertType.INFORMATION, m, ButtonType.OK)
                .showAndWait();
    }

    private void error(String m) {
        new Alert(
                Alert.AlertType.ERROR,
                m == null ? "Ocurrió un error." : m,
                ButtonType.OK)
                .showAndWait();
    }
}