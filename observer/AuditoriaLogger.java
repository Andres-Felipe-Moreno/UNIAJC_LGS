package observer;

import model.Pedido;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AuditoriaLogger implements PedidoListener {
    private final List<String> registros = new ArrayList<>();

    @Override
    public void onCambioEstado(Pedido pedido, String estadoAnterior, String estadoNuevo) {
        String entrada = String.format("[%s] Pedido %s: %s -> %s",
                LocalDateTime.now(), pedido.getId(), estadoAnterior, estadoNuevo);
        registros.add(entrada);
        System.out.println("[AUDITORIA] " + entrada);
    }

    public List<String> getRegistros() {
        return Collections.unmodifiableList(registros);
    }
}