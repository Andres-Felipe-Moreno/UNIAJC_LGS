package state;

import model.DominioLogisticaException;
import model.Pedido;

public class PendienteState implements EstadoPedido {
    @Override
    public String getNombre() { return "Pendiente"; }

    @Override
    public void pagar(Pedido pedido) {
        if (!pedido.isValidado()) {
            throw new DominioLogisticaException("El pedido debe superar la validación antes de ser pagado.");
        }
        pedido.transicionar(new PagadoState());
    }

    @Override
    public void cancelar(Pedido pedido) {
        pedido.transicionar(new CanceladoState());
    }

    @Override
    public void verificarCambioEnvio() { /* Permitido solo antes de pagar */ }

    @Override
    public void verificarModificable() { /* Permitido antes de pagar y enviar */ }
}