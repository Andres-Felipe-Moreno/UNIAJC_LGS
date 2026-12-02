package test;

import chain.ValidadorCobertura;
import chain.ValidadorFraude;
import chain.ValidadorPedido;
import chain.ValidadorStock;
import command.AplicarDescuentoCommand;
import command.CambiarDireccionCommand;
import model.Cliente;
import model.DominioLogisticaException;
import model.ItemPedido;
import model.MotorLogisticaCore;
import model.Pedido;
import observer.AuditoriaLogger;
import observer.BodegaListener;
import observer.ClienteNotificador;
import strategy.EnvioEstandarStrategy;
import strategy.EnvioExpressStrategy;
import strategy.EstrategiaEnvio;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogisticaCoreTest {
    private static final String SKU = "SKU-01";
    private static final int CANTIDAD = 2;
    private static final double SUBTOTAL = 200.0;

    @Test
    void rechazaPedidoPorStockInsuficienteSinDescontarlo() {
        Map<String, Integer> inventario = new HashMap<>(Map.of(SKU, 1));
        Pedido pedido = nuevoPedido("PED-STOCK", clienteConHistorial(), estrategiaEstandar());

        boolean aprobado = motor(inventario, 1_000.0, Set.of("CALI")).procesarPedido(pedido);

        assertFalse(aprobado);
        assertFalse(pedido.isValidado());
        assertTrue(pedido.getMotivoRechazo().contains("Stock insuficiente"));
        assertEquals(1, inventario.get(SKU));
    }

    @Test
    void rechazaPedidoSospechosoSinDescontarStock() {
        Map<String, Integer> inventario = inventarioDisponible(5);
        Pedido pedido = nuevoPedido("PED-FRAUDE", clienteSinHistorial(), estrategiaEstandar());

        boolean aprobado = motor(inventario, SUBTOTAL - 1.0, Set.of("CALI")).procesarPedido(pedido);

        assertFalse(aprobado);
        assertTrue(pedido.getMotivoRechazo().contains("Posible fraude"));
        assertEquals(5, inventario.get(SKU));
    }

    @Test
    void rechazaDestinoSinCoberturaSinDescontarStock() {
        Map<String, Integer> inventario = inventarioDisponible(5);
        Pedido pedido = nuevoPedido("PED-COBERTURA", clienteConHistorial(), estrategiaEstandar());

        boolean aprobado = motor(inventario, 1_000.0, Set.of("BOGOTA")).procesarPedido(pedido);

        assertFalse(aprobado);
        assertTrue(pedido.getMotivoRechazo().contains("Sin cobertura"));
        assertEquals(5, inventario.get(SKU));
    }

    @Test
    void apruebaCadenaCompletaYDescuentaInventario() {
        Map<String, Integer> inventario = inventarioDisponible(5);
        Pedido pedido = nuevoPedido("PED-OK", clienteConHistorial(), estrategiaEstandar());

        boolean aprobado = motor(inventario, 1_000.0, Set.of("CALI")).procesarPedido(pedido);

        assertTrue(aprobado);
        assertTrue(pedido.isValidado());
        assertEquals(5 - CANTIDAD, inventario.get(SKU));
    }

    @Test
    void rechazaTransicionesInvalidasAlPrepararYCancelarPedidosEnviadosOEntregados() {
        Pedido pedido = nuevoPedido("PED-STATE", clienteConHistorial(), estrategiaEstandar());

        assertThrows(DominioLogisticaException.class, pedido::preparar);

        assertTrue(motor(inventarioDisponible(5), 1_000.0, Set.of("CALI"))
                .procesarPedido(pedido));
        pedido.pagar();
        pedido.preparar();
        pedido.enviar();
        assertThrows(DominioLogisticaException.class, pedido::cancelar);

        pedido.entregar();
        assertThrows(DominioLogisticaException.class, pedido::cancelar);
    }

    @Test
    void activaBodegaSoloAlPagarYRegistraAuditoriaYNotificacionAlCliente() {
        Pedido pedido = nuevoPedido("PED-OBS", clienteConHistorial(), estrategiaEstandar());
        BodegaListener bodega = new BodegaListener();
        AuditoriaLogger auditoria = new AuditoriaLogger();
        ClienteNotificador notificador = new ClienteNotificador();
        MotorLogisticaCore motor = motor(inventarioDisponible(5), 1_000.0, Set.of("CALI"),
                bodega, auditoria, notificador);

        assertTrue(motor.procesarPedido(pedido));
        assertEquals(0, bodega.getOrdenesGeneradas());
        assertTrue(auditoria.getRegistros().isEmpty());
        assertTrue(notificador.getNotificaciones().isEmpty());

        pedido.pagar();
        assertEquals(1, bodega.getOrdenesGeneradas());
        assertEquals(1, auditoria.getRegistros().size());
        assertTrue(auditoria.getRegistros().get(0).contains("Pendiente -> Pagado"));
        assertEquals(1, notificador.getNotificaciones().size());

        pedido.preparar();
        pedido.enviar();
        pedido.entregar();
        assertEquals(1, bodega.getOrdenesGeneradas());
        assertEquals(4, auditoria.getRegistros().size());
        assertEquals(4, notificador.getNotificaciones().size());
    }

    @Test
    void permiteCambiarStrategyAntesDePagarYBloqueaElCambioDespues() {
        Pedido pedido = nuevoPedido("PED-STRATEGY", clienteConHistorial(), estrategiaEstandar());
        double totalEstandar = pedido.calcularTotal();
        EstrategiaEnvio express = new EnvioExpressStrategy(10.0, 5.0);

        assertEquals(SUBTOTAL + 14.0, totalEstandar, 0.0001);
        pedido.setEstrategiaEnvio(express);

        assertEquals(express, pedido.getEstrategiaEnvio());
        assertEquals(SUBTOTAL + 23.0, pedido.calcularTotal(), 0.0001);

        assertTrue(motor(inventarioDisponible(5), 1_000.0, Set.of("CALI"))
                .procesarPedido(pedido));
        pedido.pagar();
        assertThrows(DominioLogisticaException.class,
                () -> pedido.setEstrategiaEnvio(estrategiaEstandar()));
    }

    @Test
    void ejecutaYDeshaceComandosDeDescuentoYDireccionAntesDelEnvio() {
        Pedido pedido = nuevoPedido("PED-COMMAND", clienteConHistorial(), estrategiaEstandar());
        double totalInicial = pedido.calcularTotal();

        AplicarDescuentoCommand descuento = new AplicarDescuentoCommand(pedido, 25.0);
        descuento.execute();
        assertEquals(25.0, pedido.getDescuentoAplicado());
        assertEquals(totalInicial - 25.0, pedido.calcularTotal(), 0.0001);
        descuento.undo();
        assertEquals(0.0, pedido.getDescuentoAplicado());

        CambiarDireccionCommand direccion = new CambiarDireccionCommand(pedido, "Palmira");
        direccion.execute();
        assertEquals("Palmira", pedido.getDestino());
        direccion.undo();
        assertEquals("Cali", pedido.getDestino());
    }

    @Test
    void undoDeAmbosComandosFallaDespuesDeEnviar() {
        Pedido pedido = nuevoPedido("PED-UNDO", clienteConHistorial(), estrategiaEstandar());
        AplicarDescuentoCommand descuento = new AplicarDescuentoCommand(pedido, 25.0);
        CambiarDireccionCommand direccion = new CambiarDireccionCommand(pedido, "Palmira");
        descuento.execute();
        direccion.execute();

        assertTrue(motor(inventarioDisponible(5), 1_000.0,
                Set.of("CALI", "PALMIRA")).procesarPedido(pedido));
        pedido.pagar();
        pedido.preparar();
        pedido.enviar();

        assertThrows(DominioLogisticaException.class, descuento::undo);
        assertThrows(DominioLogisticaException.class, direccion::undo);
    }

    @Test
    void aceptaNuevaEstrategiaDeEnvioSinModificarClasesExistentes() {
        EstrategiaEnvio retiroEnPunto = new EstrategiaEnvio() {
            @Override
            public String getNombreModalidad() {
                return "Retiro en punto";
            }

            @Override
            public boolean soportaDestino(String destino) {
                return "Cali".equalsIgnoreCase(destino);
            }

            @Override
            public double calcularCosto(Pedido pedido) {
                return 7.5;
            }
        };
        Pedido pedido = nuevoPedido("PED-OCP", clienteConHistorial(), retiroEnPunto);

        assertTrue(motor(inventarioDisponible(5), 1_000.0, Set.of("CALI"))
                .procesarPedido(pedido));
        assertEquals(7.5, pedido.calcularCostoEnvio(), 0.0001);
        assertEquals(SUBTOTAL + 7.5, pedido.calcularTotal(), 0.0001);
    }

    private static MotorLogisticaCore motor(Map<String, Integer> inventario,
                                            double umbralFraude,
                                            Set<String> destinosCubiertos,
                                            observer.PedidoListener... listeners) {
        ValidadorPedido cadena = new ValidadorStock(inventario);
        cadena.enlazarCon(new ValidadorFraude(umbralFraude))
                .enlazarCon(new ValidadorCobertura(destinosCubiertos));
        return new MotorLogisticaCore(cadena, listeners);
    }

    private static Pedido nuevoPedido(String id, Cliente cliente, EstrategiaEnvio estrategia) {
        return new Pedido(id, cliente,
                List.of(new ItemPedido(SKU, "Teclado", CANTIDAD, 100.0, 1.0)),
                "Cali", estrategia);
    }

    private static Cliente clienteConHistorial() {
        return new Cliente("CLI-01", "Ana", "ana@example.com", true);
    }

    private static Cliente clienteSinHistorial() {
        return new Cliente("CLI-02", "Luis", "luis@example.com", false);
    }

    private static Map<String, Integer> inventarioDisponible(int cantidad) {
        return new HashMap<>(Map.of(SKU, cantidad));
    }

    private static EnvioEstandarStrategy estrategiaEstandar() {
        return new EnvioEstandarStrategy(10.0, 2.0);
    }
}
