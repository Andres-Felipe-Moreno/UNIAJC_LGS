package command;

import java.util.ArrayDeque;
import java.util.Deque;
import model.DominioLogisticaException;

public class GestorComandos {
    private final Deque<ComandoPedido> historial = new ArrayDeque<>();

    public void ejecutar(ComandoPedido comando) {
        comando.execute();
        historial.push(comando);
    }

    public void deshacerUltimo() {
        if (!historial.isEmpty()) {
            ComandoPedido ultimo = historial.pop();
            ultimo.undo();
            return;
        }
        throw new DominioLogisticaException("No hay operaciones reversibles para deshacer.");
    }
}
