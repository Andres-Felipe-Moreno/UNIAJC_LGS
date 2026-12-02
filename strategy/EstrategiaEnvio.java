package strategy;

import model.Pedido;

public interface EstrategiaEnvio {
    String getNombreModalidad();
    default String getEtiquetaUI() { return getNombreModalidad(); }
    boolean soportaDestino(String destino);
    double calcularCosto(Pedido pedido);
}