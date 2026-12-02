package chain;

import model.ItemPedido;
import model.Pedido;
import java.util.Map;

public class ValidadorStock extends ValidadorPedido {
    private final Map<String, Integer> inventarioActual;

    public ValidadorStock(Map<String, Integer> inventarioActual) {
        this.inventarioActual = inventarioActual;
    }

    @Override
    public boolean validar(Pedido pedido) {
        // Primero verificamos que haya stock suficiente para todos los ítems
        for (ItemPedido item : pedido.getItems()) {
            int disponible = inventarioActual.getOrDefault(item.getSku(), 0);
            if (disponible < item.getCantidad()) {
                pedido.rechazarValidacion("Stock insuficiente para '" + item.getNombre() +
                        "' (Solicitado: " + item.getCantidad() + ", Disponible: " + disponible + ")");
                return false;
            }
        }

        // Si pasa este eslabón y el resto de la cadena aprueba, descontamos el inventario
        if (validarSiguiente(pedido)) {
            for (ItemPedido item : pedido.getItems()) {
                inventarioActual.computeIfPresent(item.getSku(), (sku, actual) -> actual - item.getCantidad());
            }
            return true;
        }
        return false;
    }
}