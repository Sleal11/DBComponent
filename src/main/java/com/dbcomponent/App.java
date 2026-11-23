package com.dbcomponent;

import com.dbcomponent.component.DBComponent;
import com.dbcomponent.ui.MainWindow;

import javax.swing.*;
import java.sql.SQLException;

/**
 * App — Punto de entrada de la aplicación.
 *
 * Responsabilidades:
 * 1. Inicializar el DBComponent.
 * 2. Intentar conectarse a la base de datos.
 * 3. Lanzar la interfaz gráfica en el Event Dispatch Thread (EDT) de Swing.
 *
 * El EDT (Event Dispatch Thread) es el hilo especial que Swing usa
 * para actualizar la interfaz. SwingUtilities.invokeLater garantiza
 * que la ventana se cree en ese hilo, como requiere Swing.
 */
public class App {

    public static void main(String[] args) {

        // 1. Inicializar el DB Component (carga config.properties)
        DBComponent dbComponent = new DBComponent();

        // 2. Intentar conectar a PostgreSQL antes de abrir la ventana
        try {
            dbComponent.connect();
            System.out.println("✅ Conexión establecida con PostgreSQL.");
            System.out.println("   URL: " + dbComponent.getConnectionInfo());

        } catch (SQLException e) {
            // Si no conecta, mostramos un aviso pero la app sigue abriendo
            // La ventana mostrará el estado "Sin conexión"
            System.err.println("⚠️  No se pudo conectar a la base de datos.");
            System.err.println("   " + e.getMessage());
            System.err.println("   Verifica config.properties y que PostgreSQL esté activo.");

            // Avisar al usuario con un diálogo antes de abrir la ventana
            JOptionPane.showMessageDialog(
                null,
                "No se pudo conectar a la base de datos.\n\n" +
                "Verifica que:\n" +
                "  • PostgreSQL esté ejecutándose.\n" +
                "  • La base de datos 'dbcomponent_db' exista.\n" +
                "  • Los datos en config.properties sean correctos.\n\n" +
                "Detalle: " + e.getMessage(),
                "Error de conexión",
                JOptionPane.ERROR_MESSAGE
            );
        }

        // 3. Lanzar la interfaz gráfica en el Event Dispatch Thread
        final DBComponent component = dbComponent;
        SwingUtilities.invokeLater(() -> {
            try {
                // Usar el Look & Feel del sistema operativo para mejor integración visual
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                // Si falla, Swing usa su Look & Feel por defecto (Metal)
                System.err.println("Look & Feel no disponible, usando Metal.");
            }

            MainWindow window = new MainWindow(component);
            window.setVisible(true);
        });
    }
}
