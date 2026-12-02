package model;

public class ItemPedido {
    private final String sku;
    private final String nombre;
    private final int cantidad;
    private final double precioUnitario;
    private final double pesoKg;

    public ItemPedido(String sku, String nombre, int cantidad, double precioUnitario, double pesoKg) {
        this.sku = sku;
        this.nombre = nombre;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.pesoKg = pesoKg;
    }

    public String getSku() { return sku; }
    public String getNombre() { return nombre; }
    public int getCantidad() { return cantidad; }
    public double getSubtotal() { return cantidad * precioUnitario; }
    public double getPesoTotal() { return cantidad * pesoKg; }
}
