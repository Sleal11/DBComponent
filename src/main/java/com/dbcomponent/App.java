package com.dbcomponent;

import com.dbcomponent.core.ConfiguredDataContextProvider;
import com.dbcomponent.core.DataContext;
import com.dbcomponent.demo.StudentMapping;
import com.dbcomponent.demo.pets.PetMapping;
import com.dbcomponent.record.EntityDescriptor;
import com.dbcomponent.ui.MainWindow;

import javax.swing.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Punto de entrada: registra dominios y deja que la configuración decida
 * cuál se usa en cada base de datos.
 */
public class App {

    public static void main(String[] args) {
        // Catálogo de dominios disponibles. La librería no conoce ninguno.
        // Se admiten alias cortos y nombres fully-qualified en config.properties.
        Map<String, EntityDescriptor> descriptors = new LinkedHashMap<>();
        register(descriptors, "students", new StudentMapping());
        register(descriptors, "pets", new PetMapping());

        String activeOverride = args.length > 0 ? args[0] : null;

        ConfiguredDataContextProvider contexts;
        try {
            contexts = ConfiguredDataContextProvider.load(descriptors, activeOverride);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(null,
                "No se pudo leer la configuración.\n\n" + e.getMessage(),
                "Error de configuración", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (contexts.names().isEmpty()) {
            JOptionPane.showMessageDialog(null,
                "No hay orígenes de datos configurados.\nRevisa config.properties.",
                "Error de configuración", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String active = contexts.activeName();
        try {
            DataContext context = contexts.get(active);
            context.open();
            System.out.println("✅ Contexto activo: " + active
                + " — " + context.provider().getDescription());
        } catch (RuntimeException e) {
            System.err.println("⚠️  " + e.getMessage());
            JOptionPane.showMessageDialog(null,
                "No se pudo conectar con el origen activo.\n\n" +
                "Perfil: " + active + "\n" +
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
            new MainWindow(contexts).setVisible(true);
        });
    }

    private static void register(Map<String, EntityDescriptor> descriptors,
                                 String alias, EntityDescriptor descriptor) {
        descriptors.put(alias, descriptor);
        descriptors.put(descriptor.getClass().getName(), descriptor);
    }
}
