package command;

import model.Pedido;

public class AplicarDescuentoCommand implements ComandoPedido {
    private final Pedido pedido;
    private final double nuevoDescuento;
    private double descuentoAnterior;

    public AplicarDescuentoCommand(Pedido pedido, double nuevoDescuento) {
        this.pedido = pedido;
        this.nuevoDescuento = nuevoDescuento;
    }

    @Override
    public void execute() {
        this.descuentoAnterior = pedido.getDescuentoAplicado();
        pedido.aplicarDescuento(nuevoDescuento);
    }

    @Override
    public void undo() {
        pedido.restaurarDescuento(descuentoAnterior);
    }
}