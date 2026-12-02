package strategy;

import model.CatalogoCobertura;
import model.Pedido;

public class EnvioEstandarStrategy implements EstrategiaEnvio {
    private final double tarifaBase;
    private final double costoPorKg;

    public EnvioEstandarStrategy(double tarifaBase, double costoPorKg) {
        this.tarifaBase = tarifaBase;
        this.costoPorKg = costoPorKg;
    }

    @Override
    public String getNombreModalidad() { return "Estándar"; }

    @Override
    public boolean soportaDestino(String destino) {
        return destino != null && CatalogoCobertura.esCiudadColombia(destino);
    }

    @Override
    public double calcularCosto(Pedido pedido) {
        return tarifaBase + (pedido.calcularPesoTotal() * costoPorKg);
    }
}