package chain;

import model.Pedido;

public abstract class ValidadorPedido {
    protected ValidadorPedido siguiente;

    public ValidadorPedido enlazarCon(ValidadorPedido siguiente) {
        this.siguiente = siguiente;
        return siguiente;
    }

    public abstract boolean validar(Pedido pedido);

    protected boolean validarSiguiente(Pedido pedido) {
        if (siguiente == null) {
            pedido.marcarValidado();
            return true;
        }
        return siguiente.validar(pedido);
    }
}