package state;

public class EntregadoState implements EstadoPedido {
    @Override
    public String getNombre() { return "Entregado"; }
    // Estado terminal: todas las operaciones heredan excepción
}