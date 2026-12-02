package state;

import model.Pedido;

public class EnPreparacionState implements EstadoPedido {
    @Override
    public String getNombre() { return "EnPreparacion"; }

    @Override
    public void enviar(Pedido pedido) {
        pedido.transicionar(new EnviadoState());
    }

    @Override
    public void cancelar(Pedido pedido) {
        pedido.transicionar(new CanceladoState());
    }

    @Override
    public void verificarModificable() { /* Permitido antes de enviar (para Commands) */ }
}
