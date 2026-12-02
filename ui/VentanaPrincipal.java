package ui;

import chain.*;
import command.*;
import model.*;
import observer.*;
import strategy.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;
import java.util.List;

public class VentanaPrincipal extends JFrame {

    private record ProductoCatalogo(String sku, String nombre, double precio, double pesoKg) {}

    // Dominio y estado global
    private final Map<String, ProductoCatalogo> catalogo = new LinkedHashMap<>();
    private final Map<String, Integer> inventario = new HashMap<>();
    private final List<Cliente> clientes = new ArrayList<>();
    private final Map<String, Pedido> pedidos = new LinkedHashMap<>();
    private final Map<String, GestorComandos> gestoresPorPedido = new HashMap<>();
    private final Map<String, Integer> carritoTemporal = new LinkedHashMap<>();

    // Lista inyectada desde el punto de arranque (Abierto/Cerrado + Inversión de Dependencias)
    private final List<EstrategiaEnvio> estrategiasEnvio;

    private ValidadorPedido cadenaValidacion;
    private MotorLogisticaCore motorLogistica;
    private AuditoriaLogger auditoriaLogger;
    private BodegaListener bodegaListener;
    private ClienteNotificador clienteNotificador;
    private int contadorPedidos = 1;

    // Sesión activa (null si es Admin)
    private Cliente clienteLogueado;
    private boolean esModoAdmin;

    // Contenedor raíz para alternar entre LOGIN y APLICACIÓN
    private final CardLayout rootLayout = new CardLayout();
    private final JPanel rootContainer = new JPanel(rootLayout);

    // Componentes Pantalla Login
    private JComboBox<String> comboClientesLogin;
    private JTextField txtNuevoNombre;
    private JTextField txtNuevoEmail;

    // Contenedor interno del Workspace
    private JPanel workspacePanel;
    private final CardLayout vistasLayout = new CardLayout();
    private final JPanel panelVistas = new JPanel(vistasLayout);
    private final List<JButton> botonesNav = new ArrayList<>();

    // Componentes Vista Cliente: Tienda
    private DefaultTableModel modeloCatalogo;
    private JTable tablaCatalogo;
    private DefaultTableModel modeloCarrito;
    private JCheckBox chkInternacional;
    private JComboBox<String> comboCiudadDestino;
    private JComboBox<String> comboEstrategia;
    private JLabel lblResumenTotalTienda;

    // Componentes Vista Cliente: Mis Pedidos
    private DefaultTableModel modeloMisPedidos;
    private JTable tablaMisPedidos;
    private JTextArea areaDetalleMiPedido;
    private JComboBox<String> comboCambiarEnvio;

    // Componentes Vista Cliente: Bandeja de Mensajes
    private JTextArea areaBandejaCliente;

    // Componentes Vista Admin: Operaciones y Logística
    private DefaultTableModel modeloOperaciones;
    private JTable tablaOperaciones;
    private JTextArea areaDetalleOperaciones;

    // Componentes Vista Admin: Auditoría y Observers
    private JTextArea areaAuditoriaAdmin;
    private JTextArea areaBodegaAdmin;
    private JTextArea areaNotificacionesAdmin;

    public VentanaPrincipal(List<EstrategiaEnvio> estrategiasEnvio) {
        if (estrategiasEnvio == null || estrategiasEnvio.isEmpty()) {
            throw new IllegalArgumentException("Debe configurar al menos una estrategia de envío.");
        }
        this.estrategiasEnvio = List.copyOf(estrategiasEnvio);

        inicializarDatos();
        configurarVentana();
        rootContainer.add(crearPantallaLogin(), "LOGIN");
        add(rootContainer);
        mostrarPantallaLogin();
    }

    private void inicializarDatos() {
        agregarProducto("LAP-01", "Laptop Pro 16\"", 1500.0, 2.5, 5);
        agregarProducto("MON-02", "Monitor UltraWide 29\"", 450.0, 4.2, 4);
        agregarProducto("TEC-03", "Teclado Mecánico RGB", 120.0, 0.9, 10);
        agregarProducto("MOU-04", "Mouse Ergonómico", 60.0, 0.2, 15);
        agregarProducto("AUR-05", "Audífonos Cancelación Ruido", 220.0, 0.4, 2);

        clientes.add(new Cliente("CLI-01", "Andrés Moreno", "andres@uniajc.edu.co", true));
        clientes.add(new Cliente("CLI-02", "Laura Gómez (Nueva)", "laura@correo.com", false));

        cadenaValidacion = new ValidadorStock(inventario);
        cadenaValidacion
                .enlazarCon(new ValidadorFraude(2500.0))
                .enlazarCon(new ValidadorCobertura(CatalogoCobertura.obtenerTodosLosDestinosCubiertos()));

        auditoriaLogger = new AuditoriaLogger();
        bodegaListener = new BodegaListener();
        clienteNotificador = new ClienteNotificador();
        clienteNotificador.setListenerVisual(this::mostrarNotificacionPush);
        motorLogistica = new MotorLogisticaCore(
                cadenaValidacion,
                clienteNotificador,
                bodegaListener,
                auditoriaLogger
        );
    }

    private void agregarProducto(String sku, String nombre, double precio, double peso, int stock) {
        catalogo.put(sku, new ProductoCatalogo(sku, nombre, precio, peso));
        inventario.put(sku, stock);
    }

    private void configurarVentana() {
        setTitle("UNIAJC Logistics Core - Sistema de Gestión de Pedidos");
        setSize(1220, 760);
        setMinimumSize(new Dimension(1080, 680));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
    }

    // =========================================================================
    // PANTALLA 0: ACCESO (CLIENTE EXISTENTE, CREAR CLIENTE O ADMIN)
    // =========================================================================
    private JPanel crearPantallaLogin() {
        JPanel fondo = new JPanel(new GridBagLayout());
        fondo.setBackground(TemaUI.SIDEBAR_BG);

        JPanel contenedorCentral = new JPanel(new BorderLayout(0, 24));
        contenedorCentral.setOpaque(false);
        contenedorCentral.setPreferredSize(new Dimension(920, 520));

        JPanel header = new JPanel(new GridLayout(2, 1, 0, 6));
        header.setOpaque(false);
        JLabel lblTitulo = new JLabel("UNIAJC LOGISTICS CORE", SwingConstants.CENTER);
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 30));
        lblTitulo.setForeground(Color.WHITE);
        JLabel lblSub = new JLabel("Seleccione un perfil para ingresar a la plataforma", SwingConstants.CENTER);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        lblSub.setForeground(new Color(148, 163, 184));
        header.add(lblTitulo);
        header.add(lblSub);

        JPanel tarjetas = new JPanel(new GridLayout(1, 3, 20, 0));
        tarjetas.setOpaque(false);

        // Tarjeta 1: Cliente Existente
        JPanel cardExistente = TemaUI.crearTarjeta("Cliente Existente");
        JPanel cuerpoExistente = new JPanel(new BorderLayout(0, 14));
        cuerpoExistente.setOpaque(false);

        JLabel desc1 = new JLabel("<html>Ingresa con una cuenta registrada para realizar compras, revisar tus pedidos y ver tu bandeja de mensajes.</html>");
        desc1.setFont(TemaUI.FONT_BODY);
        desc1.setForeground(TemaUI.TEXT_MUTED);

        comboClientesLogin = new JComboBox<>();
        comboClientesLogin.setFont(TemaUI.FONT_BODY);
        comboClientesLogin.setPreferredSize(new Dimension(0, 36));

        JPanel centro1 = new JPanel(new GridLayout(3, 1, 0, 8));
        centro1.setOpaque(false);
        centro1.add(desc1);
        centro1.add(new JLabel("Seleccione su perfil:"));
        centro1.add(comboClientesLogin);

        JButton btnEntrarCliente = TemaUI.crearBoton("Ingresar como Cliente", TemaUI.PRIMARY);
        btnEntrarCliente.addActionListener(e -> {
            int idx = comboClientesLogin.getSelectedIndex();
            if (idx >= 0) {
                iniciarSesionCliente(clientes.get(idx));
            }
        });

        cuerpoExistente.add(centro1, BorderLayout.CENTER);
        cuerpoExistente.add(btnEntrarCliente, BorderLayout.SOUTH);
        cardExistente.add(cuerpoExistente, BorderLayout.CENTER);

        // Tarjeta 2: Crear Nuevo Cliente
        JPanel cardNuevo = TemaUI.crearTarjeta("Crear Cuenta Cliente");
        JPanel cuerpoNuevo = new JPanel(new BorderLayout(0, 14));
        cuerpoNuevo.setOpaque(false);

        JPanel formNuevo = new JPanel(new GridLayout(4, 1, 0, 6));
        formNuevo.setOpaque(false);
        txtNuevoNombre = new JTextField();
        txtNuevoNombre.setFont(TemaUI.FONT_BODY);
        txtNuevoEmail = new JTextField();
        txtNuevoEmail.setFont(TemaUI.FONT_BODY);

        formNuevo.add(new JLabel("Nombre completo:"));
        formNuevo.add(txtNuevoNombre);
        formNuevo.add(new JLabel("Correo electrónico:"));
        formNuevo.add(txtNuevoEmail);

        JButton btnCrearYEntrar = TemaUI.crearBoton("Registrarme e Ingresar", TemaUI.SUCCESS);
        btnCrearYEntrar.addActionListener(e -> registrarYEntrarCliente());

        cuerpoNuevo.add(formNuevo, BorderLayout.CENTER);
        cuerpoNuevo.add(btnCrearYEntrar, BorderLayout.SOUTH);
        cardNuevo.add(cuerpoNuevo, BorderLayout.CENTER);

        // Tarjeta 3: Administrador / Logística
        JPanel cardAdmin = TemaUI.crearTarjeta("Administrador / Logística");
        JPanel cuerpoAdmin = new JPanel(new BorderLayout(0, 14));
        cuerpoAdmin.setOpaque(false);

        JLabel descAdmin = new JLabel("<html>Acceso operativo global:<br><br>" +
                "- Gestión de estados de todos los pedidos<br>" +
                "- Aplicación de descuentos y cambios de ruta<br>" +
                "- Historial de auditoría y eventos Observer<br>" +
                "<i>(No realiza compras de cliente)</i></html>");
        descAdmin.setFont(TemaUI.FONT_BODY);
        descAdmin.setForeground(TemaUI.TEXT_MUTED);

        JButton btnEntrarAdmin = TemaUI.crearBoton("Ingresar como Admin", TemaUI.SIDEBAR_HOVER);
        btnEntrarAdmin.addActionListener(e -> iniciarSesionAdmin());

        cuerpoAdmin.add(descAdmin, BorderLayout.CENTER);
        cuerpoAdmin.add(btnEntrarAdmin, BorderLayout.SOUTH);
        cardAdmin.add(cuerpoAdmin, BorderLayout.CENTER);

        tarjetas.add(cardExistente);
        tarjetas.add(cardNuevo);
        tarjetas.add(cardAdmin);

        contenedorCentral.add(header, BorderLayout.NORTH);
        contenedorCentral.add(tarjetas, BorderLayout.CENTER);
        fondo.add(contenedorCentral);
        return fondo;
    }

    private void mostrarPantallaLogin() {
        comboClientesLogin.removeAllItems();
        for (Cliente c : clientes) {
            comboClientesLogin.addItem(c.getNombre() + " (" + c.getEmail() + ")");
        }
        txtNuevoNombre.setText("");
        txtNuevoEmail.setText("");
        rootLayout.show(rootContainer, "LOGIN");
    }

    private void registrarYEntrarCliente() {
        String nombre = txtNuevoNombre.getText().trim();
        String email = txtNuevoEmail.getText().trim();

        if (nombre.isEmpty() || !nombre.matches("[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]+")) {
            mostrarError("Ingrese un nombre válido (solo letras y espacios).");
            return;
        }
        if (!email.matches("^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$")) {
            mostrarError("Ingrese un correo electrónico válido (ej. usuario@dominio.com).");
            return;
        }
        boolean existeEmail = clientes.stream().anyMatch(c -> c.getEmail().equalsIgnoreCase(email));
        if (existeEmail) {
            mostrarError("Ya existe un cliente registrado con ese correo electrónico.");
            return;
        }

        Cliente nuevo = new Cliente("CLI-" + (clientes.size() + 1), nombre, email, false);
        clientes.add(nuevo);
        iniciarSesionCliente(nuevo);
    }

    private void iniciarSesionCliente(Cliente cliente) {
        this.clienteLogueado = cliente;
        this.esModoAdmin = false;
        this.carritoTemporal.clear();
        construirWorkspacePorRol();
        rootLayout.show(rootContainer, "WORKSPACE");
    }

    private void iniciarSesionAdmin() {
        this.clienteLogueado = null;
        this.esModoAdmin = true;
        construirWorkspacePorRol();
        rootLayout.show(rootContainer, "WORKSPACE");
    }

    // =========================================================================
    // WORKSPACE DINÁMICO SEGÚN ROL (CLIENTE VS ADMIN)
    // =========================================================================
    private void construirWorkspacePorRol() {
        if (workspacePanel != null) {
            rootContainer.remove(workspacePanel);
        }

        workspacePanel = new JPanel(new BorderLayout());
        botonesNav.clear();
        panelVistas.removeAll();
        panelVistas.setBackground(TemaUI.CONTENT_BG);
        panelVistas.setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(TemaUI.SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(260, 0));
        sidebar.setBorder(new EmptyBorder(24, 16, 24, 16));

        JPanel brandPanel = new JPanel(new GridLayout(3, 1, 0, 4));
        brandPanel.setOpaque(false);
        JLabel lblLogo = new JLabel("UNIAJC LOGISTICS");
        lblLogo.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblLogo.setForeground(Color.WHITE);

        JLabel lblRol = new JLabel(esModoAdmin ? "ROL: ADMINISTRADOR" : "CLIENTE: " + clienteLogueado.getNombre());
        lblRol.setFont(TemaUI.FONT_BOLD);
        lblRol.setForeground(esModoAdmin ? new Color(251, 191, 36) : new Color(96, 165, 250));

        JLabel lblSub = new JLabel(esModoAdmin ? "Operaciones y Soporte" : clienteLogueado.getEmail());
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(new Color(148, 163, 184));

        brandPanel.add(lblLogo);
        brandPanel.add(lblRol);
        brandPanel.add(lblSub);
        brandPanel.setBorder(new EmptyBorder(0, 8, 24, 8));

        JPanel menuPanel = new JPanel(new GridLayout(6, 1, 0, 8));
        menuPanel.setOpaque(false);

        if (esModoAdmin) {
            menuPanel.add(crearBotonNav("Gestión de Pedidos", 0, "ADMIN_OPS"));
            menuPanel.add(crearBotonNav("Auditoría y Observers", 1, "ADMIN_AUD"));

            panelVistas.add(crearVistaOperaciones(), "ADMIN_OPS");
            panelVistas.add(crearVistaAuditoriaAdmin(), "ADMIN_AUD");
            seleccionarPestana(0, "ADMIN_OPS");
        } else {
            menuPanel.add(crearBotonNav("Hacer un Pedido", 0, "CLI_TIENDA"));
            menuPanel.add(crearBotonNav("Mis Pedidos", 1, "CLI_PEDIDOS"));
            menuPanel.add(crearBotonNav("Bandeja de Mensajes", 2, "CLI_MENSAJES"));

            panelVistas.add(crearVistaTiendaCliente(), "CLI_TIENDA");
            panelVistas.add(crearVistaMisPedidosCliente(), "CLI_PEDIDOS");
            panelVistas.add(crearVistaBandejaCliente(), "CLI_MENSAJES");
            seleccionarPestana(0, "CLI_TIENDA");
        }

        JButton btnCerrarSesion = TemaUI.crearBoton("Cerrar Sesión", TemaUI.DANGER);
        btnCerrarSesion.addActionListener(e -> mostrarPantallaLogin());

        sidebar.add(brandPanel, BorderLayout.NORTH);
        sidebar.add(menuPanel, BorderLayout.CENTER);
        sidebar.add(btnCerrarSesion, BorderLayout.SOUTH);

        workspacePanel.add(sidebar, BorderLayout.WEST);
        workspacePanel.add(panelVistas, BorderLayout.CENTER);

        rootContainer.add(workspacePanel, "WORKSPACE");
        refrescarVistasActivas();
        revalidate();
        repaint();
    }

    private JButton crearBotonNav(String texto, int index, String vista) {
        JButton btn = new JButton(texto);
        btn.setFont(TemaUI.FONT_BOLD);
        btn.setForeground(Color.WHITE);
        btn.setBackground(TemaUI.SIDEBAR_BG);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(12, 14, 12, 14));
        btn.addActionListener(e -> {
            seleccionarPestana(index, vista);
            refrescarVistasActivas();
        });
        botonesNav.add(btn);
        return btn;
    }

    private void seleccionarPestana(int index, String vista) {
        for (int i = 0; i < botonesNav.size(); i++) {
            botonesNav.get(i).setBackground(i == index ? TemaUI.SIDEBAR_ACTIVE : TemaUI.SIDEBAR_BG);
        }
        vistasLayout.show(panelVistas, vista);
    }

    // =========================================================================
    // VISTAS MODO CLIENTE
    // =========================================================================
    private JPanel crearVistaTiendaCliente() {
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setOpaque(false);

        JLabel header = new JLabel("Tienda UNIAJC - Nuevo Pedido para " + clienteLogueado.getNombre());
        header.setFont(TemaUI.FONT_TITLE);
        header.setForeground(TemaUI.TEXT_DARK);
        root.add(header, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(1, 2, 18, 0));
        grid.setOpaque(false);

        // Catálogo
        JPanel cardCatalogo = TemaUI.crearTarjeta("1. Catálogo de Productos Disponibles");
        modeloCatalogo = new DefaultTableModel(new String[]{"SKU", "Producto", "Precio", "Peso", "Stock"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaCatalogo = new JTable(modeloCatalogo);
        estilizarTabla(tablaCatalogo);

        JPanel barraAgregar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        barraAgregar.setOpaque(false);
        JSpinner spCantidad = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        spCantidad.setPreferredSize(new Dimension(65, 32));
        JButton btnAgregar = TemaUI.crearBoton("+ Agregar al Carrito", TemaUI.PRIMARY);

        btnAgregar.addActionListener(e -> {
            int fila = tablaCatalogo.getSelectedRow();
            if (fila < 0) {
                mostrarError("Seleccione un producto de la tabla primero.");
                return;
            }
            String sku = (String) modeloCatalogo.getValueAt(fila, 0);
            int cantidad = (Integer) spCantidad.getValue();
            int stockReal = inventario.getOrDefault(sku, 0);
            int yaEnCarrito = carritoTemporal.getOrDefault(sku, 0);

            if (cantidad > (stockReal - yaEnCarrito)) {
                mostrarError("No hay suficiente stock disponible (Disponible: " + (stockReal - yaEnCarrito) + " uds).");
                return;
            }
            carritoTemporal.put(sku, yaEnCarrito + cantidad);
            refrescarTablaCatalogoYCarrito();
        });

        barraAgregar.add(new JLabel("Cantidad:"));
        barraAgregar.add(spCantidad);
        barraAgregar.add(btnAgregar);

        cardCatalogo.add(new JScrollPane(tablaCatalogo), BorderLayout.CENTER);
        cardCatalogo.add(barraAgregar, BorderLayout.SOUTH);

        // Checkout
        JPanel cardCheckout = TemaUI.crearTarjeta("2. Destino, Envío y Carrito");
        JPanel formSuperior = new JPanel(new GridBagLayout());
        formSuperior.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        chkInternacional = new JCheckBox("Internacional");
        chkInternacional.setFont(TemaUI.FONT_BOLD);
        chkInternacional.setForeground(TemaUI.PRIMARY);
        chkInternacional.setOpaque(false);

        comboCiudadDestino = new JComboBox<>();
        comboCiudadDestino.setFont(TemaUI.FONT_BODY);

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formSuperior.add(new JLabel("Ciudad Destino:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        formSuperior.add(comboCiudadDestino, gbc);
        gbc.gridx = 2; gbc.weightx = 0;
        formSuperior.add(chkInternacional, gbc);

        comboEstrategia = new JComboBox<>();
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formSuperior.add(new JLabel("Modalidad Envío:"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.weightx = 1;
        formSuperior.add(comboEstrategia, gbc);

        chkInternacional.addActionListener(e -> {
            actualizarListaCiudadesPorCheck();
            actualizarTotalEstimadoTienda();
        });
        comboCiudadDestino.addActionListener(e -> actualizarTotalEstimadoTienda());
        comboEstrategia.addActionListener(e -> actualizarTotalEstimadoTienda());

        modeloCarrito = new DefaultTableModel(new String[]{"SKU", "Producto", "Cant.", "Subtotal"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tablaCarrito = new JTable(modeloCarrito);
        estilizarTabla(tablaCarrito);

        JPanel centroCheckout = new JPanel(new BorderLayout(0, 8));
        centroCheckout.setOpaque(false);
        centroCheckout.add(formSuperior, BorderLayout.NORTH);
        centroCheckout.add(new JScrollPane(tablaCarrito), BorderLayout.CENTER);

        JPanel footerCheckout = new JPanel(new BorderLayout(8, 8));
        footerCheckout.setOpaque(false);
        lblResumenTotalTienda = new JLabel("Total Estimado: $0.00");
        lblResumenTotalTienda.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblResumenTotalTienda.setForeground(TemaUI.PRIMARY);

        JPanel botonesCheckout = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botonesCheckout.setOpaque(false);
        JButton btnVaciar = TemaUI.crearBoton("Vaciar Carrito", TemaUI.DANGER);
        JButton btnConfirmar = TemaUI.crearBoton("Confirmar Pedido", TemaUI.SUCCESS);

        btnVaciar.addActionListener(e -> {
            carritoTemporal.clear();
            refrescarTablaCatalogoYCarrito();
        });
        btnConfirmar.addActionListener(e -> procesarCreacionPedidoCliente());

        botonesCheckout.add(btnVaciar);
        botonesCheckout.add(btnConfirmar);

        footerCheckout.add(lblResumenTotalTienda, BorderLayout.WEST);
        footerCheckout.add(botonesCheckout, BorderLayout.EAST);

        cardCheckout.add(centroCheckout, BorderLayout.CENTER);
        cardCheckout.add(footerCheckout, BorderLayout.SOUTH);

        grid.add(cardCatalogo);
        grid.add(cardCheckout);
        root.add(grid, BorderLayout.CENTER);

        actualizarListaCiudadesPorCheck();
        return root;
    }

    private void procesarCreacionPedidoCliente() {
        if (carritoTemporal.isEmpty()) {
            mostrarError("El carrito está vacío. Agregue al menos un producto.");
            return;
        }
        String destinoSeleccionado = (String) comboCiudadDestino.getSelectedItem();
        EstrategiaEnvio estrategia = construirEstrategiaSeleccionada(destinoSeleccionado, comboEstrategia);

        List<ItemPedido> items = new ArrayList<>();
        carritoTemporal.forEach((sku, cant) -> {
            ProductoCatalogo p = catalogo.get(sku);
            items.add(new ItemPedido(p.sku(), p.nombre(), cant, p.precio(), p.pesoKg()));
        });

        String idPedido = String.format("PED-%03d", contadorPedidos++);
        Pedido pedido = new Pedido(idPedido, clienteLogueado, items, destinoSeleccionado, estrategia);

        if (!motorLogistica.procesarPedido(pedido)) {
            JOptionPane.showMessageDialog(this,
                    "El pipeline de validación rechazó el pedido:\n\n" + pedido.getMotivoRechazo(),
                    "Pedido Rechazado (Chain of Responsibility)",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        pedidos.put(idPedido, pedido);
        gestoresPorPedido.put(idPedido, new GestorComandos());
        carritoTemporal.clear();
        refrescarVistasActivas();

        mostrarInfo("Pedido " + idPedido + " registrado con éxito.\nPuedes pagarlo desde la pestaña 'Mis Pedidos'.");
    }

    private JPanel crearVistaMisPedidosCliente() {
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setOpaque(false);

        JLabel header = new JLabel("Mis Pedidos - " + clienteLogueado.getNombre());
        header.setFont(TemaUI.FONT_TITLE);
        root.add(header, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(1, 2, 18, 0));
        grid.setOpaque(false);

        JPanel cardLista = TemaUI.crearTarjeta("Historial de Pedidos de tu Cuenta");
        modeloMisPedidos = new DefaultTableModel(new String[]{"ID Pedido", "Destino", "Estado", "Envío", "Total"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaMisPedidos = new JTable(modeloMisPedidos);
        estilizarTabla(tablaMisPedidos);
        tablaMisPedidos.getSelectionModel().addListSelectionListener(e ->
                mostrarDetalleSeleccionado(tablaMisPedidos, areaDetalleMiPedido, comboCambiarEnvio));
        cardLista.add(new JScrollPane(tablaMisPedidos), BorderLayout.CENTER);

        JPanel cardAcciones = TemaUI.crearTarjeta("Detalle y Gestión de tu Pedido");
        areaDetalleMiPedido = crearAreaDetalle();

        JPanel panelBotones = new JPanel(new GridLayout(3, 1, 8, 8));
        panelBotones.setOpaque(false);

        JPanel filaEnvio = new JPanel(new BorderLayout(8, 0));
        filaEnvio.setOpaque(false);
        comboCambiarEnvio = new JComboBox<>();
        JButton btnCambiarEnvio = TemaUI.crearBoton("Actualizar Envío", TemaUI.PRIMARY);
        filaEnvio.add(comboCambiarEnvio, BorderLayout.CENTER);
        filaEnvio.add(btnCambiarEnvio, BorderLayout.EAST);

        JButton btnPagar = TemaUI.crearBoton("Pagar Pedido Ahora", TemaUI.SUCCESS);
        JButton btnCancelar = TemaUI.crearBoton("Cancelar Pedido", TemaUI.DANGER);

        btnCambiarEnvio.addActionListener(e -> ejecutarAccionSobrePedido(tablaMisPedidos, p -> {
            EstrategiaEnvio nueva = construirEstrategiaSeleccionada(p.getDestino(), comboCambiarEnvio);
            p.setEstrategiaEnvio(nueva);
            mostrarInfo("Modalidad de envío actualizada a " + nueva.getNombreModalidad());
        }));

        btnPagar.addActionListener(e -> ejecutarAccionSobrePedido(tablaMisPedidos, p -> {
            p.pagar();
            mostrarInfo("Pago confirmado. Se ha enviado una notificación a tu bandeja de mensajes.");
        }));

        btnCancelar.addActionListener(e -> ejecutarAccionSobrePedido(tablaMisPedidos, p -> {
            p.cancelar();
            mostrarInfo("El pedido ha sido cancelado.");
        }));

        panelBotones.add(filaEnvio);
        panelBotones.add(btnPagar);
        panelBotones.add(btnCancelar);

        cardAcciones.add(new JScrollPane(areaDetalleMiPedido), BorderLayout.CENTER);
        cardAcciones.add(panelBotones, BorderLayout.SOUTH);

        grid.add(cardLista);
        grid.add(cardAcciones);
        root.add(grid, BorderLayout.CENTER);
        return root;
    }

    private JPanel crearVistaBandejaCliente() {
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setOpaque(false);

        JLabel header = new JLabel("Bandeja de Mensajes y Notificaciones Push - " + clienteLogueado.getEmail());
        header.setFont(TemaUI.FONT_TITLE);
        root.add(header, BorderLayout.NORTH);

        JPanel cardBandeja = TemaUI.crearTarjeta("Mensajes Recibidos (ClienteNotificador)");
        areaBandejaCliente = crearAreaDetalle();
        cardBandeja.add(new JScrollPane(areaBandejaCliente), BorderLayout.CENTER);

        root.add(cardBandeja, BorderLayout.CENTER);
        return root;
    }

    // =========================================================================
    // VISTAS MODO ADMINISTRADOR (SIN COMPRA)
    // =========================================================================
    private JPanel crearVistaOperaciones() {
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setOpaque(false);

        JLabel header = new JLabel("Panel Administrativo - Gestión de Pedidos y Soporte");
        header.setFont(TemaUI.FONT_TITLE);
        root.add(header, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(1, 2, 18, 0));
        grid.setOpaque(false);

        JPanel cardLista = TemaUI.crearTarjeta("Todos los Pedidos del Sistema");
        modeloOperaciones = new DefaultTableModel(new String[]{"ID", "Cliente", "Destino", "Estado", "Total"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaOperaciones = new JTable(modeloOperaciones);
        estilizarTabla(tablaOperaciones);
        tablaOperaciones.getSelectionModel().addListSelectionListener(e ->
                mostrarDetalleSeleccionado(tablaOperaciones, areaDetalleOperaciones, null));
        cardLista.add(new JScrollPane(tablaOperaciones), BorderLayout.CENTER);

        JPanel cardControl = TemaUI.crearTarjeta("Transiciones (State) y Operaciones Reversibles (Command)");
        areaDetalleOperaciones = crearAreaDetalle();

        JPanel controles = new JPanel(new GridLayout(2, 1, 8, 10));
        controles.setOpaque(false);

        JPanel panelState = new JPanel(new GridLayout(1, 4, 6, 0));
        panelState.setOpaque(false);
        JButton btnPreparar = TemaUI.crearBoton("1. Preparar", new Color(124, 58, 237));
        JButton btnEnviar = TemaUI.crearBoton("2. Enviar", new Color(8, 145, 178));
        JButton btnEntregar = TemaUI.crearBoton("3. Entregar", TemaUI.SUCCESS);
        JButton btnCancelarOp = TemaUI.crearBoton("Cancelar", TemaUI.DANGER);

        btnPreparar.addActionListener(e -> ejecutarAccionSobrePedido(tablaOperaciones, Pedido::preparar));
        btnEnviar.addActionListener(e -> ejecutarAccionSobrePedido(tablaOperaciones, Pedido::enviar));
        btnEntregar.addActionListener(e -> ejecutarAccionSobrePedido(tablaOperaciones, Pedido::entregar));
        btnCancelarOp.addActionListener(e -> ejecutarAccionSobrePedido(tablaOperaciones, Pedido::cancelar));

        panelState.add(btnPreparar);
        panelState.add(btnEnviar);
        panelState.add(btnEntregar);
        panelState.add(btnCancelarOp);

        JPanel panelCommand = new JPanel(new GridLayout(1, 3, 6, 0));
        panelCommand.setOpaque(false);
        JButton btnDescuento = TemaUI.crearBoton("Aplicar Descuento", TemaUI.PRIMARY);
        JButton btnDireccion = TemaUI.crearBoton("Cambiar Destino", TemaUI.PRIMARY);
        JButton btnUndo = TemaUI.crearBoton("Deshacer (Undo)", TemaUI.WARNING);

        btnDescuento.addActionListener(e -> ejecutarAccionSobrePedido(tablaOperaciones, p -> {
            String val = JOptionPane.showInputDialog(this, "Monto de descuento ($):");
            if (val == null) return;
            double monto = Double.parseDouble(val.trim().replace(",", "."));
            if (monto <= 0 || monto > p.calcularSubtotalProductos()) {
                throw new DominioLogisticaException("El descuento debe ser mayor a $0 y menor o igual al subtotal.");
            }
            gestoresPorPedido.get(p.getId()).ejecutar(new AplicarDescuentoCommand(p, monto));
        }));

        btnDireccion.addActionListener(e -> ejecutarAccionSobrePedido(tablaOperaciones, p -> {
            JCheckBox chkIntDialog = new JCheckBox("Destino Internacional");
            JComboBox<String> comboDirDialog = new JComboBox<>(
                    CatalogoCobertura.obtenerCiudadesColombiaOrdenadas().toArray(new String[0])
            );
            chkIntDialog.addActionListener(ev -> {
                comboDirDialog.removeAllItems();
                List<String> lista = chkIntDialog.isSelected()
                        ? CatalogoCobertura.obtenerDestinosInternacionalesOrdenados()
                        : CatalogoCobertura.obtenerCiudadesColombiaOrdenadas();
                lista.forEach(comboDirDialog::addItem);
            });

            Object[] msg = {chkIntDialog, "Seleccione nueva ciudad:", comboDirDialog};
            int ok = JOptionPane.showConfirmDialog(this, msg, "Cambiar Destino", JOptionPane.OK_CANCEL_OPTION);
            if (ok == JOptionPane.OK_OPTION && comboDirDialog.getSelectedItem() != null) {
                gestoresPorPedido.get(p.getId()).ejecutar(
                        new CambiarDireccionCommand(p, (String) comboDirDialog.getSelectedItem())
                );
            }
        }));

        btnUndo.addActionListener(e -> ejecutarAccionSobrePedido(tablaOperaciones, p -> {
            gestoresPorPedido.get(p.getId()).deshacerUltimo();
        }));

        panelCommand.add(btnDescuento);
        panelCommand.add(btnDireccion);
        panelCommand.add(btnUndo);

        controles.add(panelState);
        controles.add(panelCommand);

        cardControl.add(new JScrollPane(areaDetalleOperaciones), BorderLayout.CENTER);
        cardControl.add(controles, BorderLayout.SOUTH);

        grid.add(cardLista);
        grid.add(cardControl);
        root.add(grid, BorderLayout.CENTER);
        return root;
    }

    private JPanel crearVistaAuditoriaAdmin() {
        JPanel root = new JPanel(new BorderLayout(16, 16));
        root.setOpaque(false);

        JLabel header = new JLabel("Auditoría Global y Observadores del Sistema");
        header.setFont(TemaUI.FONT_TITLE);
        root.add(header, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(1, 3, 14, 0));
        grid.setOpaque(false);

        JPanel c1 = TemaUI.crearTarjeta("AuditoriaLogger (Transiciones)");
        areaAuditoriaAdmin = crearAreaDetalle();
        c1.add(new JScrollPane(areaAuditoriaAdmin), BorderLayout.CENTER);

        JPanel c2 = TemaUI.crearTarjeta("BodegaListener (Órdenes Pagadas)");
        areaBodegaAdmin = crearAreaDetalle();
        c2.add(new JScrollPane(areaBodegaAdmin), BorderLayout.CENTER);

        JPanel c3 = TemaUI.crearTarjeta("ClienteNotificador (Log Global)");
        areaNotificacionesAdmin = crearAreaDetalle();
        c3.add(new JScrollPane(areaNotificacionesAdmin), BorderLayout.CENTER);

        grid.add(c1);
        grid.add(c2);
        grid.add(c3);
        root.add(grid, BorderLayout.CENTER);
        return root;
    }

    // =========================================================================
    // SINCRONIZACIÓN Y UTILIDADES
    // =========================================================================
    private void refrescarVistasActivas() {
        if (esModoAdmin) {
            modeloOperaciones.setRowCount(0);
            for (Pedido p : pedidos.values()) {
                modeloOperaciones.addRow(new Object[]{
                        p.getId(), p.getCliente().getNombre(), p.getDestino(),
                        p.getEstadoActual().getNombre(), String.format("$%.2f", p.calcularTotal())
                });
            }
            areaAuditoriaAdmin.setText(String.join("\n\n", auditoriaLogger.getRegistros()));
            areaBodegaAdmin.setText(String.join("\n\n", bodegaListener.getOrdenes()));
            areaNotificacionesAdmin.setText(String.join("\n\n", clienteNotificador.getNotificaciones()));
        } else {
            refrescarTablaCatalogoYCarrito();
            modeloMisPedidos.setRowCount(0);
            for (Pedido p : pedidos.values()) {
                if (p.getCliente().getId().equals(clienteLogueado.getId())) {
                    modeloMisPedidos.addRow(new Object[]{
                            p.getId(), p.getDestino(), p.getEstadoActual().getNombre(),
                            p.getEstrategiaEnvio().getNombreModalidad(), String.format("$%.2f", p.calcularTotal())
                    });
                }
            }
            List<String> mensajes = clienteNotificador.getNotificacionesPorCliente(clienteLogueado.getId());
            areaBandejaCliente.setText(mensajes.isEmpty()
                    ? "No tienes notificaciones en tu bandeja todavía."
                    : String.join("\n\n----------------------------------------\n\n", mensajes));
        }
    }

    private void actualizarListaCiudadesPorCheck() {
        boolean esInternacional = chkInternacional.isSelected();
        comboCiudadDestino.removeAllItems();
        List<String> ciudades = esInternacional
                ? CatalogoCobertura.obtenerDestinosInternacionalesOrdenados()
                : CatalogoCobertura.obtenerCiudadesColombiaOrdenadas();
        ciudades.forEach(comboCiudadDestino::addItem);
        if (!esInternacional && ciudades.contains("CALI")) {
            comboCiudadDestino.setSelectedItem("CALI");
        }
        String ciudadActual = (String) comboCiudadDestino.getSelectedItem();
        if (ciudadActual != null) {
            actualizarOpcionesEnvioPorCiudad(ciudadActual, comboEstrategia);
        }
    }

    private void refrescarTablaCatalogoYCarrito() {
        modeloCatalogo.setRowCount(0);
        catalogo.forEach((sku, prod) -> {
            int disp = inventario.get(sku) - carritoTemporal.getOrDefault(sku, 0);
            modeloCatalogo.addRow(new Object[]{sku, prod.nombre(), String.format("$%.2f", prod.precio()), prod.pesoKg() + " kg", disp + " uds"});
        });

        modeloCarrito.setRowCount(0);
        carritoTemporal.forEach((sku, cant) -> {
            ProductoCatalogo prod = catalogo.get(sku);
            modeloCarrito.addRow(new Object[]{sku, prod.nombre(), cant, String.format("$%.2f", prod.precio() * cant)});
        });
        actualizarTotalEstimadoTienda();
    }

    private void actualizarTotalEstimadoTienda() {
        double subtotal = 0;
        double pesoTotal = 0;
        for (Map.Entry<String, Integer> entry : carritoTemporal.entrySet()) {
            ProductoCatalogo p = catalogo.get(entry.getKey());
            subtotal += p.precio() * entry.getValue();
            pesoTotal += p.pesoKg() * entry.getValue();
        }
        String destino = (String) comboCiudadDestino.getSelectedItem();
        if (destino == null) destino = "CALI";

        EstrategiaEnvio est = construirEstrategiaSeleccionada(destino, comboEstrategia);
        Pedido dummy = new Pedido("TEMP", clienteLogueado,
                List.of(new ItemPedido("TMP", "Tmp", 1, subtotal, pesoTotal)), destino, est);
        double envio = carritoTemporal.isEmpty() ? 0 : est.calcularCosto(dummy);
        lblResumenTotalTienda.setText(String.format("Total Estimado: $%.2f", subtotal + envio));
    }

    private List<EstrategiaEnvio> obtenerEstrategiasPara(String ciudad) {
        return estrategiasEnvio.stream()
                .filter(est -> est.soportaDestino(ciudad))
                .toList();
    }

    private void actualizarOpcionesEnvioPorCiudad(String ciudad, JComboBox<String> combo) {
        combo.removeAllItems();
        obtenerEstrategiasPara(ciudad)
                .forEach(est -> combo.addItem(est.getEtiquetaUI()));
    }

    private EstrategiaEnvio construirEstrategiaSeleccionada(String destino, JComboBox<String> combo) {
        List<EstrategiaEnvio> aplicables = obtenerEstrategiasPara(destino);
        int idx = Math.max(0, Math.min(combo.getSelectedIndex(), aplicables.size() - 1));
        return aplicables.get(idx);
    }

    private void mostrarDetalleSeleccionado(JTable tabla, JTextArea area, JComboBox<String> comboEnvio) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            area.setText("Seleccione un pedido de la tabla para ver su detalle.");
            return;
        }
        String id = (String) tabla.getValueAt(fila, 0);
        Pedido p = pedidos.get(id);
        if (p == null) return;

        if (comboEnvio != null) {
            actualizarOpcionesEnvioPorCiudad(p.getDestino(), comboEnvio);
            comboEnvio.setSelectedItem(p.getEstrategiaEnvio().getEtiquetaUI());
        }

        StringBuilder sb = new StringBuilder();
        sb.append("PEDIDO: ").append(p.getId()).append("\n");
        sb.append("ESTADO ACTUAL: ").append(p.getEstadoActual().getNombre().toUpperCase()).append("\n");
        sb.append("Cliente: ").append(p.getCliente().getNombre()).append("\n");
        sb.append("Destino: ").append(p.getDestino()).append("\n");
        sb.append("Modalidad Envío: ").append(p.getEstrategiaEnvio().getNombreModalidad()).append("\n");
        sb.append("----------------------------------------\n");
        p.getItems().forEach(i -> sb.append(String.format(" - %dx %s ($%.2f)\n", i.getCantidad(), i.getNombre(), i.getSubtotal())));
        sb.append("----------------------------------------\n");
        sb.append(String.format("Subtotal:   $%.2f\n", p.calcularSubtotalProductos()));
        sb.append(String.format("Descuento: -$%.2f\n", p.getDescuentoAplicado()));
        sb.append(String.format("Envío:     +$%.2f\n", p.calcularCostoEnvio()));
        sb.append(String.format("TOTAL:      $%.2f", p.calcularTotal()));
        area.setText(sb.toString());
    }

    @FunctionalInterface
    private interface AccionPedido {
        void ejecutar(Pedido p);
    }

    private void ejecutarAccionSobrePedido(JTable tabla, AccionPedido accion) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            mostrarError("Seleccione primero un pedido de la lista.");
            return;
        }
        String id = (String) tabla.getValueAt(fila, 0);
        Pedido p = pedidos.get(id);
        try {
            accion.ejecutar(p);
            refrescarVistasActivas();
            for (int i = 0; i < tabla.getRowCount(); i++) {
                if (id.equals(tabla.getValueAt(i, 0))) {
                    tabla.setRowSelectionInterval(i, i);
                    break;
                }
            }
        } catch (DominioLogisticaException ex) {
            mostrarError(ex.getMessage());
        } catch (NumberFormatException ex) {
            mostrarError("Ingrese un valor numérico válido.");
        }
    }

    private void mostrarNotificacionPush(String contenido) {
        if (!isShowing()) return;
        JWindow toast = new JWindow(this);
        toast.setAlwaysOnTop(true);

        JPanel panel = new JPanel(new BorderLayout(10, 4));
        panel.setBackground(new Color(15, 23, 42));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaUI.PRIMARY, 2),
                new EmptyBorder(12, 16, 12, 16)
        ));

        JLabel lblTitulo = new JLabel("NOTIFICACIÓN PUSH / CORREO ENVIADO");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTitulo.setForeground(new Color(96, 165, 250));

        JTextArea txtMensaje = new JTextArea(contenido);
        txtMensaje.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtMensaje.setForeground(Color.WHITE);
        txtMensaje.setBackground(new Color(15, 23, 42));
        txtMensaje.setEditable(false);
        txtMensaje.setOpaque(false);

        panel.add(lblTitulo, BorderLayout.NORTH);
        panel.add(txtMensaje, BorderLayout.CENTER);
        toast.add(panel);
        toast.pack();

        Point loc = getLocationOnScreen();
        int x = loc.x + getWidth() - toast.getWidth() - 28;
        int y = loc.y + getHeight() - toast.getHeight() - 28;
        toast.setLocation(x, y);
        toast.setVisible(true);

        javax.swing.Timer timer = new javax.swing.Timer(4000, e -> toast.dispose());
        timer.setRepeats(false);
        timer.start();
    }

    private void estilizarTabla(JTable tabla) {
        tabla.setRowHeight(30);
        tabla.setFont(TemaUI.FONT_BODY);
        tabla.getTableHeader().setFont(TemaUI.FONT_BOLD);
        tabla.getTableHeader().setBackground(new Color(248, 250, 252));
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setShowVerticalLines(false);
        tabla.setGridColor(TemaUI.BORDER_COLOR);
    }

    private JTextArea crearAreaDetalle() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFont(TemaUI.FONT_MONO);
        area.setBackground(new Color(248, 250, 252));
        area.setBorder(new EmptyBorder(12, 12, 12, 12));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Validación de Sistema", JOptionPane.ERROR_MESSAGE);
    }

    private void mostrarInfo(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "UNIAJC Logistics", JOptionPane.INFORMATION_MESSAGE);
    }
}
