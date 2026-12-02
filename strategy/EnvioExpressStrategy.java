package strategy;

import model.CatalogoCobertura;
import model.Pedido;

public class EnvioExpressStrategy implements EstrategiaEnvio {
    private final double tarifaBase;
    private final double prioridadDespacho;

    public EnvioExpressStrategy(double tarifaBase, double prioridadDespacho) {
        this.tarifaBase = tarifaBase;
        this.prioridadDespacho = prioridadDespacho;
    }

    @Override
    public String getNombreModalidad() { return "Express"; }

    @Override
    public boolean soportaDestino(String destino) {
        return destino != null && CatalogoCobertura.esCiudadColombia(destino);
    }

    @Override
    public double calcularCosto(Pedido pedido) {
        return (tarifaBase * 1.8) + prioridadDespacho;
    }
}