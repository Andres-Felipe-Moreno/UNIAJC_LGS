package observer;

import model.Pedido;

public interface PedidoListener {
    void onCambioEstado(Pedido pedido, String estadoAnterior, String estadoNuevo);

    default void onPagado(Pedido pedido) {}
}

