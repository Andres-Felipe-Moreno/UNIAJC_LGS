import strategy.*;
import ui.VentanaPrincipal;

import javax.swing.SwingUtilities;
import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        // 1. Configuras las estrategias disponibles en un solo lugar
        List<EstrategiaEnvio> estrategiasConfiguradas = List.of(
                new EnvioEstandarStrategy(10.0, 2.0),
                new EnvioExpressStrategy(10.0, 15.0),
                new EnvioInternacionalStrategy(
                        Map.of(
                                "MIAMI", 45.0,
                                "ESPANA", 70.0,
                                "NEW YORK", 50.0,
                                "PANAMA", 35.0,
                                "QUITO", 30.0,
                                "LIMA", 35.0,
                                "CIUDAD DE MEXICO", 40.0
                        ),
                        0.15
                )
        );

        // 2. Inyectas las dependencias en la UI
        SwingUtilities.invokeLater(() -> {
            VentanaPrincipal ventana = new VentanaPrincipal(estrategiasConfiguradas);
            ventana.setVisible(true);
        });
    }
}