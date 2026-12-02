package command;

import model.Pedido;

public class CambiarDireccionCommand implements ComandoPedido {
    private final Pedido pedido;
    private final String nuevaDireccion;
    private String direccionAnterior;

    public CambiarDireccionCommand(Pedido pedido, String nuevaDireccion) {
        this.pedido = pedido;
        this.nuevaDireccion = nuevaDireccion;
    }

    @Override
    public void execute() {
        this.direccionAnterior = pedido.getDestino();
        pedido.cambiarDestino(nuevaDireccion);
    }

    @Override
    public void undo() {
        pedido.restaurarDestino(direccionAnterior);
    }
}