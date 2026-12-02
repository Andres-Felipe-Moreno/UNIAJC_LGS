package strategy;

import model.Pedido;
import java.util.Map;

public class EnvioInternacionalStrategy implements EstrategiaEnvio {
    private final Map<String, Double> tarifasPorZona;
    private final double recargoArancelarioPorcentaje;

    public EnvioInternacionalStrategy(Map<String, Double> tarifasPorZona, double recargoArancelarioPorcentaje) {
        this.tarifasPorZona = tarifasPorZona;
        this.recargoArancelarioPorcentaje = recargoArancelarioPorcentaje;
    }

    @Override
    public String getNombreModalidad() { return "Internacional"; }

    @Override
    public String getEtiquetaUI() {
        int porcentaje = (int) Math.round(recargoArancelarioPorcentaje * 100);
        return getNombreModalidad() + " (Zona + " + porcentaje + "% arancel)";
    }

    @Override
    public boolean soportaDestino(String destino) {
        return destino != null && tarifasPorZona.containsKey(destino.toUpperCase());
    }

    @Override
    public double calcularCosto(Pedido pedido) {
        double tarifaZona = tarifasPorZona.getOrDefault(pedido.getDestino().toUpperCase(), 50.0);
        double arancel = pedido.calcularSubtotalProductos() * recargoArancelarioPorcentaje;
        return tarifaZona + arancel;
    }
}