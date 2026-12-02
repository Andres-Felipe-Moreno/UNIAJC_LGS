package state;

import model.Pedido;

public class EnviadoState implements EstadoPedido {
    @Override
    public String getNombre() { return "Enviado"; }

    @Override
    public void entregar(Pedido pedido) {
        pedido.transicionar(new EntregadoState());
    }
    // cancelar() hereda la excepción de EstadoPedido
}