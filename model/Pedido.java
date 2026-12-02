package model;

import observer.PedidoListener;
import state.EstadoPedido;
import state.PendienteState;
import strategy.EstrategiaEnvio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Pedido {
    private final String id;
    private final Cliente cliente;
    private final List<ItemPedido> items;
    private String destino;
    private double descuentoAplicado;
    private boolean validado;
    private String motivoRechazo;

    private EstadoPedido estadoActual;
    private EstrategiaEnvio estrategiaEnvio;
    private final List<PedidoListener> listeners = new ArrayList<>();

    public Pedido(String id, Cliente cliente, List<ItemPedido> items, String destino, EstrategiaEnvio estrategiaInicial) {
        if (id == null || id.isBlank()) throw new DominioLogisticaException("El identificador del pedido es obligatorio.");
        if (cliente == null) throw new DominioLogisticaException("El cliente del pedido es obligatorio.");
        if (items == null || items.isEmpty()) throw new DominioLogisticaException("El pedido debe tener al menos un producto.");
        if (destino == null || destino.isBlank()) throw new DominioLogisticaException("El destino del pedido es obligatorio.");
        if (estrategiaInicial == null) throw new DominioLogisticaException("Debe seleccionar una estrategia de envío.");
        if (!estrategiaInicial.soportaDestino(destino)) {
            throw new DominioLogisticaException(
                    "La estrategia seleccionada no admite el destino: " + destino);
        }
        this.id = id;
        this.cliente = cliente;
        this.items = new ArrayList<>(items);
        this.destino = destino;
        this.estrategiaEnvio = estrategiaInicial;
        this.estadoActual = new PendienteState();
        this.descuentoAplicado = 0.0;
        this.validado = false;
    }

    // --- Gestión de Observer ---
    public void suscribir(PedidoListener listener) {
        listeners.add(listener);
    }

    public void desuscribir(PedidoListener listener) {
        listeners.remove(listener);
    }

    private void notificarCambioEstado(String estadoAnterior, String estadoNuevo) {
        for (PedidoListener listener : listeners) {
            estadoActual.notificarCambio(this, listener, estadoAnterior, estadoNuevo);
        }
    }

    // --- Gestión de State (Delegación pura, cero if/else) ---
    public void transicionar(EstadoPedido nuevoEstado) {
        if (nuevoEstado == null) {
            throw new DominioLogisticaException("El nuevo estado no puede ser nulo.");
        }
        String anterior = this.estadoActual.getNombre();
        this.estadoActual = nuevoEstado;
        notificarCambioEstado(anterior, nuevoEstado.getNombre());
    }

    public void pagar() { estadoActual.pagar(this); }
    public void preparar() { estadoActual.preparar(this); }
    public void enviar() { estadoActual.enviar(this); }
    public void entregar() { estadoActual.entregar(this); }
    public void cancelar() { estadoActual.cancelar(this); }

    // --- Gestión de Strategy (Cálculo transparente) ---
    public void setEstrategiaEnvio(EstrategiaEnvio nuevaEstrategia) {
        estadoActual.verificarCambioEnvio();
        if (nuevaEstrategia == null) {
            throw new DominioLogisticaException("Debe seleccionar una estrategia de envío.");
        }
        if (!nuevaEstrategia.soportaDestino(destino)) {
            throw new DominioLogisticaException(
                    "La estrategia seleccionada no admite el destino: " + destino);
        }
        this.estrategiaEnvio = nuevaEstrategia;
    }

    public void aplicarDescuento(double nuevoDescuento) {
        estadoActual.verificarModificable();
        if (nuevoDescuento <= 0.0 || nuevoDescuento > calcularSubtotalProductos()) {
            throw new DominioLogisticaException(
                    "El descuento debe ser mayor a $0 y menor o igual al subtotal.");
        }
        this.descuentoAplicado = nuevoDescuento;
    }

    public void restaurarDescuento(double descuentoAnterior) {
        estadoActual.verificarModificable();
        this.descuentoAplicado = descuentoAnterior;
    }

    public void cambiarDestino(String nuevoDestino) {
        estadoActual.verificarModificable();
        if (nuevoDestino == null || nuevoDestino.isBlank()) {
            throw new DominioLogisticaException("La nueva dirección no puede estar vacía.");
        }
        String destinoNormalizado = CatalogoCobertura.normalizar(nuevoDestino);
        if (!CatalogoCobertura.obtenerTodosLosDestinosCubiertos().contains(destinoNormalizado)) {
            throw new DominioLogisticaException("Sin cobertura logística hacia: " + nuevoDestino);
        }
        if (!estrategiaEnvio.soportaDestino(nuevoDestino)) {
            throw new DominioLogisticaException(
                    "Cambie primero la modalidad de envío compatible con el nuevo destino.");
        }
        this.destino = nuevoDestino;
    }

    public void restaurarDestino(String destinoAnterior) {
        estadoActual.verificarModificable();
        this.destino = destinoAnterior;
    }

    public double calcularSubtotalProductos() {
        return items.stream().mapToDouble(ItemPedido::getSubtotal).sum();
    }

    public double calcularPesoTotal() {
        return items.stream().mapToDouble(ItemPedido::getPesoTotal).sum();
    }

    public double calcularCostoEnvio() {
        return estrategiaEnvio.calcularCosto(this);
    }

    public double calcularTotal() {
        double total = (calcularSubtotalProductos() - descuentoAplicado) + calcularCostoEnvio();
        return Math.max(0.0, total);
    }

    // --- Métodos de apoyo para Chain y Command ---
    public void marcarValidado() { this.validado = true; }
    public void rechazarValidacion(String motivo) {
        this.validado = false;
        this.motivoRechazo = motivo;
    }

    public EstadoPedido getEstadoActual() { return estadoActual; }
    public String getId() { return id; }
    public Cliente getCliente() { return cliente; }
    public List<ItemPedido> getItems() { return Collections.unmodifiableList(items); }
    public String getDestino() { return destino; }
    public double getDescuentoAplicado() { return descuentoAplicado; }
    public boolean isValidado() { return validado; }
    public String getMotivoRechazo() { return motivoRechazo; }
    public EstrategiaEnvio getEstrategiaEnvio() { return estrategiaEnvio; }
}