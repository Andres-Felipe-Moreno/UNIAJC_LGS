package state;

import model.Pedido;
import observer.PedidoListener;

public class PagadoState implements EstadoPedido {
    @Override
    public String getNombre() { return "Pagado"; }

    @Override
    public void preparar(Pedido pedido) {
        pedido.transicionar(new EnPreparacionState());
    }

    @Override
    public void cancelar(Pedido pedido) {
        pedido.transicionar(new CanceladoState());
    }

    @Override
    public void verificarModificable() { /* Permitido antes de enviar (para Commands) */ }

    @Override
    public void notificarCambio(Pedido pedido, PedidoListener listener,
                                String estadoAnterior, String estadoNuevo) {
        listener.onCambioEstado(pedido, estadoAnterior, estadoNuevo);
        listener.onPagado(pedido);
    }
}