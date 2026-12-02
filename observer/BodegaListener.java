package observer;

import model.Pedido;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BodegaListener implements PedidoListener {
    private int ordenesGeneradas = 0;
    private final List<String> ordenes = new ArrayList<>();

    @Override
    public void onCambioEstado(Pedido pedido, String estadoAnterior, String estadoNuevo) {
    }

    @Override
    public void onPagado(Pedido pedido) {
        ordenesGeneradas++;
        String msg = String.format("[BODEGA #%02d] Orden de alistamiento generada para %s (%d ítems - Destino: %s).",
                ordenesGeneradas, pedido.getId(), pedido.getItems().size(), pedido.getDestino());
        ordenes.add(msg);
        System.out.println(msg);
    }

    public int getOrdenesGeneradas() { return ordenesGeneradas; }

    public List<String> getOrdenes() {
        return Collections.unmodifiableList(ordenes);
    }
}