package state;

public class CanceladoState implements EstadoPedido {
    @Override
    public String getNombre() { return "Cancelado"; }
    // Estado terminal: todas las operaciones heredan excepción
}