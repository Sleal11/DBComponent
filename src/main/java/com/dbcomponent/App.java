package com.dbcomponent;

import com.dbcomponent.core.ConfiguredDataContextProvider;
import com.dbcomponent.demo.StudentMapping;
import com.dbcomponent.demo.pets.PetMapping;
import com.dbcomponent.record.EntityDescriptor;
import com.dbcomponent.ui.MainWindow;
import com.dbcomponent.ui.MainWindowController;

import javax.swing.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Punto de entrada: registra dominios y deja que la configuración decida
 * cuál se usa en cada base de datos.
 */

// Adaptar a consumir archivo .JSON en el que vendran las querys de cada BDD en especifico 
public class App {

    public static void main(String[] args) {
        // Catálogo de dominios disponibles. La librería no conoce ninguno.
        // Se admiten alias cortos y nombres fully-qualified en config.properties.
        Map<String, EntityDescriptor> descriptors = new LinkedHashMap<>();
        register(descriptors, "students", new StudentMapping());
        register(descriptors, "pets", new PetMapping());

        String activeOverride = args.length > 0 ? args[0] : null;

        ConfiguredDataContextProvider contexts;
        MainWindowController controller;
        try {
            contexts = ConfiguredDataContextProvider.load(descriptors, activeOverride);
            if (contexts.names().isEmpty()) {
                JOptionPane.showMessageDialog(null,
                    "No hay orígenes de datos configurados.\nRevisa config.properties.",
                    "Error de configuración", JOptionPane.ERROR_MESSAGE);
                return;
            }
            controller = new MainWindowController(contexts);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(null,
                "No se pudo leer la configuración.\n\n" + e.getMessage(),
                "Error de configuración", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            controller.openActive();
            System.out.println("✅ Contexto activo: " + controller.activeName()
                + " — " + controller.connectionInfo());
        } catch (RuntimeException e) {
            System.err.println("⚠️  " + e.getMessage());
            JOptionPane.showMessageDialog(null,
                "No se pudo conectar con el origen activo.\n\n" +
                "Perfil: " + controller.activeName() + "\n" +
                "Detalle: " + e.getMessage() + "\n\n" +
                "Puedes seleccionar otro origen en el combo de la ventana.",
                "Error de conexión", JOptionPane.ERROR_MESSAGE);
        }

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                System.err.println("Look & Feel no disponible, usando Metal.");
            }
            new MainWindow(controller).setVisible(true);
        });
    }

    private static void register(Map<String, EntityDescriptor> descriptors,
                                 String alias, EntityDescriptor descriptor) {
        descriptors.put(alias, descriptor);
        descriptors.put(descriptor.getClass().getName(), descriptor);
    }
}
