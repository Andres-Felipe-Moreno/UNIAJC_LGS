package state;

import model.DominioLogisticaException;
import model.Pedido;
import observer.PedidoListener;

public interface EstadoPedido {
    String getNombre();

    default void pagar(Pedido pedido) {
        throw new DominioLogisticaException("No se puede pagar un pedido en estado: " + getNombre());
    }

    default void preparar(Pedido pedido) {
        throw new DominioLogisticaException("No se puede preparar un pedido en estado: " + getNombre());
    }

    default void enviar(Pedido pedido) {
        throw new DominioLogisticaException("No se puede enviar un pedido en estado: " + getNombre());
    }

    default void entregar(Pedido pedido) {
        throw new DominioLogisticaException("No se puede entregar un pedido en estado: " + getNombre());
    }

    default void cancelar(Pedido pedido) {
        throw new DominioLogisticaException("No se puede cancelar un pedido en estado: " + getNombre());
    }

    // Controla si se permiten cambios administrativos (Strategy / Command)
    default void verificarModificable() {
        throw new DominioLogisticaException("El pedido no admite modificaciones en estado: " + getNombre());
    }

    default void verificarCambioEnvio() {
        throw new DominioLogisticaException("No se puede cambiar la estrategia de envío en estado: " + getNombre());
    }

    default void notificarCambio(Pedido pedido, PedidoListener listener,
                                String estadoAnterior, String estadoNuevo) {
        listener.onCambioEstado(pedido, estadoAnterior, estadoNuevo);
    }
}