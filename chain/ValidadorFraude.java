package chain;

import model.Pedido;

public class ValidadorFraude extends ValidadorPedido {
    private final double umbralSospechoso;

    public ValidadorFraude(double umbralSospechoso) {
        this.umbralSospechoso = umbralSospechoso;
    }

    @Override
    public boolean validar(Pedido pedido) {
        if (pedido.calcularSubtotalProductos() > umbralSospechoso && !pedido.getCliente().tieneHistorialPrevio()) {
            pedido.rechazarValidacion("Posible fraude: monto supera $" + umbralSospechoso + " sin historial previo.");
            return false;
        }
        return validarSiguiente(pedido);
    }
}