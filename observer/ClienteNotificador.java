package observer;

import model.Pedido;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class ClienteNotificador implements PedidoListener {

    public record MensajeCliente(String clienteId, String texto) {}

    private final List<MensajeCliente> historialMensajes = new ArrayList<>();
    private Consumer<String> listenerVisual;

    public void setListenerVisual(Consumer<String> listenerVisual) {
        this.listenerVisual = listenerVisual;
    }

    @Override
    public void onCambioEstado(Pedido pedido, String estadoAnterior, String estadoNuevo) {
        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        String msg = String.format("[%s] PUSH / EMAIL -> %s (%s)\nPedido %s: %s -> %s",
                hora,
                pedido.getCliente().getNombre(),
                pedido.getCliente().getEmail(),
                pedido.getId(),
                estadoAnterior,
                estadoNuevo.toUpperCase());

        historialMensajes.add(new MensajeCliente(pedido.getCliente().getId(), msg));
        System.out.println(msg);

        if (listenerVisual != null) {
            listenerVisual.accept(msg);
        }
    }

    public List<String> getNotificaciones() {
        return historialMensajes.stream().map(MensajeCliente::texto).toList();
    }

    public List<String> getNotificacionesPorCliente(String clienteId) {
        return historialMensajes.stream()
                .filter(m -> m.clienteId().equals(clienteId))
                .map(MensajeCliente::texto)
                .toList();
    }
}