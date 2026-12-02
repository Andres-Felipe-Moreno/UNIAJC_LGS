package model;

import chain.ValidadorPedido;
import observer.PedidoListener;

import java.util.ArrayList;
import java.util.List;

public class MotorLogisticaCore {
    private final ValidadorPedido cadenaValidacion;
    private final List<PedidoListener> listeners;

    public MotorLogisticaCore(ValidadorPedido cadenaValidacion, PedidoListener... listeners) {
        if (cadenaValidacion == null) {
            throw new DominioLogisticaException("Debe configurar la cadena de validación.");
        }
        this.cadenaValidacion = cadenaValidacion;
        this.listeners = new ArrayList<>(List.of(listeners));
    }

    public boolean procesarPedido(Pedido pedido) {
        if (pedido == null) {
            throw new DominioLogisticaException("El pedido no puede ser nulo.");
        }
        listeners.forEach(pedido::suscribir);
        return cadenaValidacion.validar(pedido);
    }

    public void suscribir(PedidoListener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public void desuscribir(PedidoListener listener) {
        listeners.remove(listener);
    }
}
