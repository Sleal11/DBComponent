package com.dbcomponent.ui;

import com.dbcomponent.component.DBComponent;
import com.dbcomponent.model.Student;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

/**
 * MainWindow — Ventana principal de la aplicación de demostración.
 *
 * Implementa la interfaz gráfica con Java Swing para gestionar estudiantes.
 * Su única responsabilidad es presentar datos al usuario y capturar acciones.
 *
 * REGLA FUNDAMENTAL:
 * Esta clase NUNCA escribe SQL. Toda operación de base de datos
 * se delega al DBComponent a través de sus métodos públicos.
 *
 * ESTRUCTURA DE LA VENTANA:
 * ┌──────────────────────────────────────────────┐
 * │  Header: título + estado de conexión         │
 * ├────────────────────┬─────────────────────────┤
 * │  Panel formulario  │  Panel tabla            │
 * │  (campos + botones)│  (JTable de estudiantes)│
 * └────────────────────┴─────────────────────────┘
 */
public class MainWindow extends JFrame {

    // =========================================================================
    //  PALETA DE COLORES — Cambiar aquí para actualizar el tema completo
    // =========================================================================
    private static final Color COLOR_BG        = new Color(245, 247, 250);
    private static final Color COLOR_HEADER_BG = new Color(37, 99, 235);   // Azul
    private static final Color COLOR_HEADER_FG = Color.WHITE;
    private static final Color COLOR_CARD_BG   = Color.WHITE;
    private static final Color COLOR_BORDER    = new Color(220, 226, 235);

    private static final Color BTN_INSERT  = new Color(37, 99, 235);   // Azul
    private static final Color BTN_UPDATE  = new Color(16, 185, 129);  // Verde
    private static final Color BTN_DELETE  = new Color(239, 68, 68);   // Rojo
    private static final Color BTN_CLEAR   = new Color(107, 114, 128); // Gris
    private static final Color BTN_REFRESH = new Color(245, 158, 11);  // Ámbar

    private static final Color STATUS_OK   = new Color(16, 185, 129);
    private static final Color STATUS_ERR  = new Color(239, 68, 68);

    private static final Font FONT_TITLE  = new Font("Segoe UI", Font.BOLD, 20);
    private static final Font FONT_LABEL  = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_INPUT  = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BTN    = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font FONT_STATUS = new Font("Segoe UI", Font.BOLD, 12);

    // =========================================================================
    //  COMPONENTES VISUALES
    // =========================================================================
    // Formulario
    private JTextField fieldFirstName;
    private JTextField fieldLastName;
    private JTextField fieldIdCard;
    private JTextField fieldEmail;
    private JTextField fieldCareer;

    // ID del estudiante seleccionado en la tabla (para update/delete)
    private int selectedStudentId = -1;

    // Tabla
    private JTable           table;
    private DefaultTableModel tableModel;

    // Indicador de estado de conexión
    private JLabel labelConnectionStatus;

    // Botones
    private JButton btnInsert;
    private JButton btnUpdate;
    private JButton btnDelete;
    private JButton btnClear;
    private JButton btnRefresh;

    // =========================================================================
    //  EL COMPONENTE — única referencia a la capa de datos
    // =========================================================================
    private final DBComponent dbComponent;

    // =========================================================================
    //  CONSTRUCTOR
    // =========================================================================

    /**
     * Constructor: recibe el DBComponent ya conectado.
     * Construye la interfaz y carga los estudiantes.
     *
     * @param dbComponent Componente de base de datos inicializado
     */
    public MainWindow(DBComponent dbComponent) {
        this.dbComponent = dbComponent;
        buildUI();
        updateConnectionStatus();
        loadStudents();
    }

    // =========================================================================
    //  CONSTRUCCIÓN DE LA INTERFAZ
    // =========================================================================

    private void buildUI() {
        // Configuración de la ventana principal
        setTitle("DB Component — Gestión de Estudiantes");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1050, 650);
        setMinimumSize(new Dimension(900, 550));
        setLocationRelativeTo(null); // Centrar en pantalla
        getContentPane().setBackground(COLOR_BG);
        setLayout(new BorderLayout(0, 0));

        // Cerrar conexión al cerrar la ventana
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                disconnectSafely();
            }
        });

        add(buildHeader(),    BorderLayout.NORTH);
        add(buildCenter(),    BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    // ── Header ────────────────────────────────────────────────────────────────

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(COLOR_HEADER_BG);
        header.setBorder(new EmptyBorder(16, 24, 16, 24));

        JLabel title = new JLabel("🎓  Gestión de Estudiantes");
        title.setFont(FONT_TITLE);
        title.setForeground(COLOR_HEADER_FG);

        labelConnectionStatus = new JLabel();
        labelConnectionStatus.setFont(FONT_STATUS);
        labelConnectionStatus.setForeground(COLOR_HEADER_FG);

        header.add(title,                  BorderLayout.WEST);
        header.add(labelConnectionStatus,  BorderLayout.EAST);

        return header;
    }

    // ── Área central (formulario + tabla) ─────────────────────────────────────

    private JSplitPane buildCenter() {
        JSplitPane splitPane = new JSplitPane(
            JSplitPane.HORIZONTAL_SPLIT,
            buildFormPanel(),
            buildTablePanel()
        );
        splitPane.setDividerLocation(340);
        splitPane.setDividerSize(6);
        splitPane.setBorder(new EmptyBorder(12, 12, 4, 12));
        splitPane.setBackground(COLOR_BG);
        return splitPane;
    }

    // ── Panel del formulario ──────────────────────────────────────────────────

    private JPanel buildFormPanel() {
        JPanel card = new JPanel(new BorderLayout(0, 16));
        card.setBackground(COLOR_CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
            new EmptyBorder(20, 20, 20, 20)
        ));

        // Título del panel
        JLabel formTitle = new JLabel("Datos del Estudiante");
        formTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        formTitle.setForeground(new Color(30, 41, 59));
        formTitle.setBorder(new EmptyBorder(0, 0, 8, 0));

        // Campos del formulario
        JPanel fields = new JPanel(new GridBagLayout());
        fields.setBackground(COLOR_CARD_BG);

        fieldFirstName = createTextField();
        fieldLastName  = createTextField();
        fieldIdCard    = createTextField();
        fieldEmail     = createTextField();
        fieldCareer    = createTextField();

        addFormRow(fields, "Nombre *",    fieldFirstName, 0);
        addFormRow(fields, "Apellido *",  fieldLastName,  1);
        addFormRow(fields, "Cédula *",    fieldIdCard,    2);
        addFormRow(fields, "Correo *",    fieldEmail,     3);
        addFormRow(fields, "Carrera *",   fieldCareer,    4);

        // Panel de botones
        JPanel buttons = buildButtonPanel();

        card.add(formTitle, BorderLayout.NORTH);
        card.add(fields,    BorderLayout.CENTER);
        card.add(buttons,   BorderLayout.SOUTH);

        return card;
    }

    private JPanel buildButtonPanel() {
        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 8));
        panel.setBackground(COLOR_CARD_BG);
        panel.setBorder(new EmptyBorder(16, 0, 0, 0));

        btnInsert  = createButton("➕ Registrar",   BTN_INSERT);
        btnUpdate  = createButton("✏️ Actualizar",  BTN_UPDATE);
        btnDelete  = createButton("🗑️ Eliminar",   BTN_DELETE);
        btnClear   = createButton("🧹 Limpiar",     BTN_CLEAR);
        btnRefresh = createButton("🔄 Recargar",    BTN_REFRESH);

        // Deshabilitar hasta que haya un estudiante seleccionado
        btnUpdate.setEnabled(false);
        btnDelete.setEnabled(false);

        // Listeners
        btnInsert .addActionListener(e -> insertStudent());
        btnUpdate .addActionListener(e -> updateStudent());
        btnDelete .addActionListener(e -> deleteStudent());
        btnClear  .addActionListener(e -> clearForm());
        btnRefresh.addActionListener(e -> loadStudents());

        panel.add(btnInsert);
        panel.add(btnClear);
        panel.add(btnUpdate);
        panel.add(btnRefresh);
        panel.add(btnDelete);
        panel.add(new JLabel()); // celda vacía

        return panel;
    }

    // ── Panel de la tabla ─────────────────────────────────────────────────────

    private JPanel buildTablePanel() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(COLOR_CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
            new EmptyBorder(20, 20, 20, 20)
        ));

        JLabel tableTitle = new JLabel("Estudiantes Registrados");
        tableTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        tableTitle.setForeground(new Color(30, 41, 59));
        tableTitle.setBorder(new EmptyBorder(0, 0, 8, 0));

        // Modelo de tabla con columnas no editables directamente
        tableModel = new DefaultTableModel(
            new String[]{"ID", "Nombre", "Apellido", "Cédula", "Correo", "Carrera"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // La tabla es de solo lectura
            }
        };

        table = new JTable(tableModel);
        table.setFont(FONT_INPUT);
        table.setRowHeight(28);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(248, 250, 252));
        table.getTableHeader().setForeground(new Color(71, 85, 105));
        table.setSelectionBackground(new Color(219, 234, 254));
        table.setSelectionForeground(new Color(30, 41, 59));

        // Ajustar ancho de columna ID
        table.getColumnModel().getColumn(0).setMaxWidth(55);
        table.getColumnModel().getColumn(0).setPreferredWidth(45);

        // Cargar formulario al seleccionar una fila
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onTableRowSelected();
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));
        scrollPane.getViewport().setBackground(Color.WHITE);

        card.add(tableTitle, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);

        return card;
    }

    // ── Barra de estado inferior ───────────────────────────────────────────────

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 6));
        bar.setBackground(new Color(248, 250, 252));
        bar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, COLOR_BORDER));

        JLabel hint = new JLabel("Selecciona un estudiante en la tabla para editar o eliminar.");
        hint.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        hint.setForeground(new Color(100, 116, 139));
        bar.add(hint);

        return bar;
    }

    // =========================================================================
    //  HELPERS DE CONSTRUCCIÓN DE COMPONENTES
    // =========================================================================

    private JTextField createTextField() {
        JTextField field = new JTextField();
        field.setFont(FONT_INPUT);
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
            new EmptyBorder(5, 10, 5, 10)
        ));
        return field;
    }

    private void addFormRow(JPanel panel, String labelText, JComponent field, int row) {
        GridBagConstraints lblc = new GridBagConstraints();
        lblc.gridx = 0; lblc.gridy = row;
        lblc.anchor = GridBagConstraints.WEST;
        lblc.insets = new Insets(5, 0, 2, 12);

        GridBagConstraints fdc = new GridBagConstraints();
        fdc.gridx = 0; fdc.gridy = row * 2 + 1;
        fdc.gridwidth = 2;
        fdc.fill = GridBagConstraints.HORIZONTAL;
        fdc.weightx = 1.0;
        fdc.insets = new Insets(0, 0, 10, 0);

        // Etiqueta encima del campo
        GridBagConstraints lc = new GridBagConstraints();
        lc.gridx = 0; lc.gridy = row * 2;
        lc.gridwidth = 2;
        lc.anchor = GridBagConstraints.WEST;
        lc.insets = new Insets(6, 0, 2, 0);

        JLabel label = new JLabel(labelText);
        label.setFont(FONT_LABEL);
        label.setForeground(new Color(51, 65, 85));

        panel.add(label, lc);
        panel.add(field, fdc);
    }

    private JButton createButton(String text, Color bgColor) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BTN);
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setBorder(new EmptyBorder(8, 12, 8, 12));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        return btn;
    }

    // =========================================================================
    //  LÓGICA DE EVENTOS (Acciones del usuario)
    // =========================================================================

    /**
     * Carga todos los estudiantes desde la BD y los muestra en la tabla.
     */
    private void loadStudents() {
        try {
            List<Student> students = dbComponent.findAll();
            tableModel.setRowCount(0); // Limpiar tabla

            for (Student s : students) {
                tableModel.addRow(new Object[]{
                    s.getId(),
                    s.getFirstName(),
                    s.getLastName(),
                    s.getIdCard(),
                    s.getEmail(),
                    s.getCareer()
                });
            }

        } catch (SQLException e) {
            showError("Error al cargar estudiantes", e.getMessage());
        }
    }

    /**
     * Inserta un nuevo estudiante usando los datos del formulario.
     */
    private void insertStudent() {
        if (!validateForm()) return;

        try {
            Student student = buildStudentFromForm();
            dbComponent.insert(student);
            showSuccess("Estudiante registrado correctamente con ID: " + student.getId());
            clearForm();
            loadStudents();

        } catch (SQLException e) {
            if (e.getMessage().contains("unique") || e.getMessage().contains("duplicate")) {
                showError("Datos duplicados",
                    "La cédula o el correo ingresado ya existe en la base de datos.");
            } else {
                showError("Error al registrar", e.getMessage());
            }
        }
    }

    /**
     * Actualiza el estudiante seleccionado con los datos del formulario.
     */
    private void updateStudent() {
        if (selectedStudentId == -1) {
            showWarning("Selecciona un estudiante en la tabla primero.");
            return;
        }
        if (!validateForm()) return;

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "¿Deseas actualizar los datos de este estudiante?",
            "Confirmar actualización",
            JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            Student student = buildStudentFromForm();
            student.setId(selectedStudentId);
            boolean updated = dbComponent.update(student);

            if (updated) {
                showSuccess("Estudiante actualizado correctamente.");
                clearForm();
                loadStudents();
            } else {
                showWarning("No se encontró el estudiante para actualizar.");
            }

        } catch (SQLException e) {
            showError("Error al actualizar", e.getMessage());
        }
    }

    /**
     * Elimina el estudiante seleccionado en la tabla.
     */
    private void deleteStudent() {
        if (selectedStudentId == -1) {
            showWarning("Selecciona un estudiante en la tabla primero.");
            return;
        }

        int row = table.getSelectedRow();
        String nombre = tableModel.getValueAt(row, 1) + " " + tableModel.getValueAt(row, 2);

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "¿Deseas eliminar a: " + nombre + "?\nEsta acción no se puede deshacer.",
            "Confirmar eliminación",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            boolean deleted = dbComponent.delete(selectedStudentId);

            if (deleted) {
                showSuccess("Estudiante eliminado correctamente.");
                clearForm();
                loadStudents();
            } else {
                showWarning("No se encontró el estudiante para eliminar.");
            }

        } catch (SQLException e) {
            showError("Error al eliminar", e.getMessage());
        }
    }

    /**
     * Cuando el usuario selecciona una fila en la tabla:
     * carga sus datos en el formulario y activa los botones de edición.
     */
    private void onTableRowSelected() {
        int row = table.getSelectedRow();
        if (row == -1) return;

        selectedStudentId = (int) tableModel.getValueAt(row, 0);

        fieldFirstName.setText((String) tableModel.getValueAt(row, 1));
        fieldLastName .setText((String) tableModel.getValueAt(row, 2));
        fieldIdCard   .setText((String) tableModel.getValueAt(row, 3));
        fieldEmail    .setText((String) tableModel.getValueAt(row, 4));
        fieldCareer   .setText((String) tableModel.getValueAt(row, 5));

        btnUpdate.setEnabled(true);
        btnDelete.setEnabled(true);
        btnInsert.setEnabled(false); // No insertar mientras hay selección
    }

    /**
     * Limpia el formulario y restablece el estado de los botones.
     */
    private void clearForm() {
        fieldFirstName.setText("");
        fieldLastName .setText("");
        fieldIdCard   .setText("");
        fieldEmail    .setText("");
        fieldCareer   .setText("");

        selectedStudentId = -1;
        table.clearSelection();

        btnInsert.setEnabled(true);
        btnUpdate.setEnabled(false);
        btnDelete.setEnabled(false);
    }

    // =========================================================================
    //  MÉTODOS AUXILIARES
    // =========================================================================

    /** Construye un objeto Student con los datos actuales del formulario. */
    private Student buildStudentFromForm() {
        return new Student(
            fieldFirstName.getText().trim(),
            fieldLastName .getText().trim(),
            fieldIdCard   .getText().trim(),
            fieldEmail    .getText().trim(),
            fieldCareer   .getText().trim()
        );
    }

    /** Valida que todos los campos del formulario estén completos. */
    private boolean validateForm() {
        if (fieldFirstName.getText().isBlank() ||
            fieldLastName .getText().isBlank() ||
            fieldIdCard   .getText().isBlank() ||
            fieldEmail    .getText().isBlank() ||
            fieldCareer   .getText().isBlank()) {

            showWarning("Todos los campos son obligatorios.");
            return false;
        }
        if (!fieldEmail.getText().contains("@")) {
            showWarning("El correo electrónico no tiene un formato válido.");
            return false;
        }
        return true;
    }

    /** Actualiza el indicador de conexión en el header. */
    private void updateConnectionStatus() {
        if (dbComponent.isConnected()) {
            labelConnectionStatus.setText("● Conectado");
            labelConnectionStatus.setForeground(new Color(187, 247, 208));
        } else {
            labelConnectionStatus.setText("● Sin conexión");
            labelConnectionStatus.setForeground(new Color(254, 202, 202));
        }
    }

    /** Cierra la conexión al salir de la aplicación. */
    private void disconnectSafely() {
        try {
            dbComponent.disconnect();
        } catch (SQLException e) {
            System.err.println("Error al cerrar conexión: " + e.getMessage());
        }
    }

    // ── Diálogos de mensajes ──────────────────────────────────────────────────

    private void showSuccess(String message) {
        JOptionPane.showMessageDialog(this, message, "✅ Éxito",
            JOptionPane.INFORMATION_MESSAGE);
    }

    private void showWarning(String message) {
        JOptionPane.showMessageDialog(this, message, "⚠️ Atención",
            JOptionPane.WARNING_MESSAGE);
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, "❌ " + title,
            JOptionPane.ERROR_MESSAGE);
    }
}
