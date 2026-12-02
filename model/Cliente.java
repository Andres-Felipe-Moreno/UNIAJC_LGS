package model;

public class Cliente {
    private final String id;
    private final String nombre;
    private final String email;
    private final boolean tieneHistorialPrevio;

    public Cliente(String id, String nombre, String email, boolean tieneHistorialPrevio) {
        this.id = id;
        this.nombre = nombre;
        this.email = email;
        this.tieneHistorialPrevio = tieneHistorialPrevio;
    }

    public String getId() { return id; }
    public String getNombre() { return nombre; }
    public String getEmail() { return email; }
    public boolean tieneHistorialPrevio() { return tieneHistorialPrevio; }
}