package chain;

import model.CatalogoCobertura;
import model.Pedido;
import java.util.Set;

public class ValidadorCobertura extends ValidadorPedido {
    private final Set<String> destinosCubiertos;

    public ValidadorCobertura(Set<String> destinosCubiertos) {
        this.destinosCubiertos = destinosCubiertos;
    }

    @Override
    public boolean validar(Pedido pedido) {
        String destinoNormalizado = CatalogoCobertura.normalizar(pedido.getDestino());
        if (!destinosCubiertos.contains(destinoNormalizado)) {
            pedido.rechazarValidacion("Sin cobertura logística hacia: " + pedido.getDestino());
            return false;
        }
        return validarSiguiente(pedido);
    }
}