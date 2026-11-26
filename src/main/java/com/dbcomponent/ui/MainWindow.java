package com.dbcomponent.ui;

import com.dbcomponent.core.DataAccessException;
import com.dbcomponent.core.DataContext;
import com.dbcomponent.core.DataContextProvider;
import com.dbcomponent.core.DuplicateKeyException;
import com.dbcomponent.record.FieldDefinition;
import com.dbcomponent.record.RecordDefinition;
import com.dbcomponent.record.RecordRow;
import com.dbcomponent.record.RecordService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Interfaz genérica: construye formulario, tabla y títulos a partir de un
 * {@link RecordDefinition}. No conoce entidades, tablas ni SQL. Al cambiar de
 * contexto cambia también el dominio completo, no sólo la conexión.
 */
public class MainWindow extends JFrame {

    // =========================================================================
    //  PALETA DE COLORES — Cambiar aquí para actualizar el tema completo
    // =========================================================================
    private static final Color COLOR_BG        = new Color(245, 247, 250);
    private static final Color COLOR_HEADER_BG = new Color(37, 99, 235);
    private static final Color COLOR_HEADER_FG = Color.WHITE;
    private static final Color COLOR_CARD_BG   = Color.WHITE;
    private static final Color COLOR_BORDER    = new Color(220, 226, 235);

    private static final Color BTN_INSERT  = new Color(37, 99, 235);
    private static final Color BTN_UPDATE  = new Color(16, 185, 129);
    private static final Color BTN_DELETE  = new Color(239, 68, 68);
    private static final Color BTN_CLEAR   = new Color(107, 114, 128);
    private static final Color BTN_REFRESH = new Color(245, 158, 11);

    private static final Color STATUS_OK   = new Color(16, 185, 129);
    private static final Color STATUS_ERR  = new Color(239, 68, 68);

    private static final Font FONT_TITLE  = new Font("Segoe UI", Font.BOLD, 20);
    private static final Font FONT_LABEL  = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_INPUT  = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BTN    = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font FONT_STATUS = new Font("Segoe UI", Font.BOLD, 12);

    // =========================================================================
    //  DEPENDENCIAS (siempre interfaces)
    // =========================================================================
    private final DataContextProvider contexts;
    private DataContext context;
    private RecordService service;
    private RecordDefinition definition;
    private String currentProfile;

    // =========================================================================
    //  COMPONENTES VISUALES
    // =========================================================================
    private final Map<String, JTextField> fields = new LinkedHashMap<>();
    private Object selectedId;

    private JTable table;
    private DefaultTableModel tableModel;
    private JLabel labelConnectionStatus;
    private JLabel labelTitle;
    private JLabel labelTableTitle;
    private JComboBox<String> profileCombo;

    private JButton btnInsert;
    private JButton btnUpdate;
    private JButton btnDelete;

    private JPanel centerHolder;

    // =========================================================================
    //  CONSTRUCTOR
    // =========================================================================

    public MainWindow(DataContextProvider contexts) {
        this.contexts = contexts;
        this.currentProfile = contexts.activeName();
        if (this.currentProfile == null) {
            throw new IllegalStateException("El catálogo de contextos está vacío");
        }
        this.context = contexts.get(this.currentProfile);
        this.service = context.service();
        this.definition = service.definition();

        buildUI();
        rebuildCenter();
        updateTitles();
        updateConnectionStatus();
        loadRows();
    }

    // =========================================================================
    //  CONSTRUCCIÓN DE LA INTERFAZ
    // =========================================================================

    private void buildUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1050, 650);
        setMinimumSize(new Dimension(900, 550));
        setLocationRelativeTo(null);
        getContentPane().setBackground(COLOR_BG);
        setLayout(new BorderLayout(0, 0));

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                disconnectSafely();
            }
        });

        add(buildHeader(),    BorderLayout.NORTH);
        centerHolder = new JPanel(new BorderLayout());
        centerHolder.setBackground(COLOR_BG);
        add(centerHolder,     BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(COLOR_HEADER_BG);
        header.setBorder(new EmptyBorder(16, 24, 16, 24));

        labelTitle = new JLabel();
        labelTitle.setFont(FONT_TITLE);
        labelTitle.setForeground(COLOR_HEADER_FG);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);

        JLabel originLabel = new JLabel("Origen:");
        originLabel.setFont(FONT_STATUS);
        originLabel.setForeground(COLOR_HEADER_FG);

        profileCombo = new JComboBox<>(contexts.names().toArray(new String[0]));
        profileCombo.setSelectedItem(currentProfile);
        profileCombo.setFont(FONT_STATUS);
        profileCombo.setBackground(Color.WHITE);
        profileCombo.addActionListener(e -> {
            if (table != null) {
                switchProfile((String) profileCombo.getSelectedItem());
            }
        });

        labelConnectionStatus = new JLabel();
        labelConnectionStatus.setFont(FONT_STATUS);
        labelConnectionStatus.setForeground(COLOR_HEADER_FG);

        right.add(originLabel);
        right.add(profileCombo);
        right.add(labelConnectionStatus);

        header.add(labelTitle, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void rebuildCenter() {
        fields.clear();
        selectedId = null;
        centerHolder.removeAll();
        centerHolder.add(buildCenter(), BorderLayout.CENTER);
        centerHolder.revalidate();
        centerHolder.repaint();
    }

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

    private JPanel buildFormPanel() {
        JPanel card = new JPanel(new BorderLayout(0, 16));
        card.setBackground(COLOR_CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
            new EmptyBorder(20, 20, 20, 20)
        ));

        JLabel formTitle = new JLabel("Datos del " + definition.entityName());
        formTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        formTitle.setForeground(new Color(30, 41, 59));
        formTitle.setBorder(new EmptyBorder(0, 0, 8, 0));

        JPanel formFields = new JPanel(new GridBagLayout());
        formFields.setBackground(COLOR_CARD_BG);

        List<FieldDefinition> editable = definition.editableFields();
        for (int i = 0; i < editable.size(); i++) {
            FieldDefinition field = editable.get(i);
            JTextField textField = createTextField();
            fields.put(field.property(), textField);
            addFormRow(formFields, field.label(), textField, i);
        }

        card.add(formTitle,   BorderLayout.NORTH);
        card.add(formFields,  BorderLayout.CENTER);
        card.add(buildButtonPanel(), BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildButtonPanel() {
        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 8));
        panel.setBackground(COLOR_CARD_BG);
        panel.setBorder(new EmptyBorder(16, 0, 0, 0));

        btnInsert  = createButton("➕ Registrar",   BTN_INSERT);
        btnUpdate  = createButton("✏️ Actualizar",  BTN_UPDATE);
        btnDelete  = createButton("🗑️ Eliminar",   BTN_DELETE);
        JButton btnClear   = createButton("🧹 Limpiar",     BTN_CLEAR);
        JButton btnRefresh = createButton("🔄 Recargar",    BTN_REFRESH);

        btnUpdate.setEnabled(false);
        btnDelete.setEnabled(false);

        btnInsert .addActionListener(e -> insertRow());
        btnUpdate .addActionListener(e -> updateRow());
        btnDelete .addActionListener(e -> deleteRow());
        btnClear  .addActionListener(e -> clearForm());
        btnRefresh.addActionListener(e -> loadRows());

        panel.add(btnInsert);
        panel.add(btnClear);
        panel.add(btnUpdate);
        panel.add(btnRefresh);
        panel.add(btnDelete);
        panel.add(new JLabel());
        return panel;
    }

    private JPanel buildTablePanel() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(COLOR_CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
            new EmptyBorder(20, 20, 20, 20)
        ));

        labelTableTitle = new JLabel(definition.pluralName() + " Registrados");
        labelTableTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        labelTableTitle.setForeground(new Color(30, 41, 59));
        labelTableTitle.setBorder(new EmptyBorder(0, 0, 8, 0));

        List<FieldDefinition> visible = definition.tableFields();
        String[] columns = visible.stream().map(FieldDefinition::label).toArray(String[]::new);
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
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

        if (table.getColumnModel().getColumnCount() > 0) {
            table.getColumnModel().getColumn(0).setMaxWidth(60);
            table.getColumnModel().getColumn(0).setPreferredWidth(50);
        }

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onTableRowSelected();
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));
        scrollPane.getViewport().setBackground(Color.WHITE);

        card.add(labelTableTitle, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 6));
        bar.setBackground(new Color(248, 250, 252));
        bar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, COLOR_BORDER));

        JLabel hint = new JLabel("Selecciona un registro en la tabla para editarlo o eliminarlo.");
        hint.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        hint.setForeground(new Color(100, 116, 139));
        bar.add(hint);
        return bar;
    }

    // =========================================================================
    //  HELPERS DE CONSTRUCCIÓN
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
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row * 2;
        labelConstraints.gridwidth = 2;
        labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(6, 0, 2, 0);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 0;
        fieldConstraints.gridy = row * 2 + 1;
        fieldConstraints.gridwidth = 2;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.weightx = 1.0;
        fieldConstraints.insets = new Insets(0, 0, 10, 0);

        JLabel label = new JLabel(labelText);
        label.setFont(FONT_LABEL);
        label.setForeground(new Color(51, 65, 85));

        panel.add(label, labelConstraints);
        panel.add(field, fieldConstraints);
    }

    private JButton createButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setFont(FONT_BTN);
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setBorder(new EmptyBorder(8, 12, 8, 12));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);
        return button;
    }

    // =========================================================================
    //  LÓGICA DE EVENTOS
    // =========================================================================

    private void loadRows() {
        try {
            List<RecordRow> rows = service.findAll();
            List<FieldDefinition> visible = definition.tableFields();
            tableModel.setRowCount(0);

            for (RecordRow row : rows) {
                Object[] data = new Object[visible.size()];
                for (int i = 0; i < visible.size(); i++) {
                    FieldDefinition field = visible.get(i);
                    data[i] = field.isKey() ? row.id() : row.get(field.property());
                }
                tableModel.addRow(data);
            }
        } catch (DataAccessException e) {
            showError("Error al cargar " + definition.pluralName().toLowerCase(), e.getMessage());
        }
    }

    private void insertRow() {
        Map<String, Object> values = buildValuesFromForm();
        if (values == null) {
            return;
        }
        try {
            RecordRow created = service.insert(values);
            showSuccess(definition.entityName() + " registrado correctamente con ID: " + created.id());
            clearForm();
            loadRows();
        } catch (DuplicateKeyException e) {
            showError("Datos duplicados",
                "El valor ingresado ya existe en la base de datos.");
        } catch (DataAccessException e) {
            showError("Error al registrar", e.getMessage());
        }
    }

    private void updateRow() {
        if (selectedId == null) {
            showWarning("Selecciona un registro en la tabla primero.");
            return;
        }
        Map<String, Object> values = buildValuesFromForm();
        if (values == null) {
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            "¿Deseas actualizar los datos de este " + definition.entityName().toLowerCase() + "?",
            "Confirmar actualización", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            if (service.update(selectedId, values)) {
                showSuccess(definition.entityName() + " actualizado correctamente.");
                clearForm();
                loadRows();
            } else {
                showWarning("No se encontró el registro para actualizar.");
            }
        } catch (DuplicateKeyException e) {
            showError("Datos duplicados", "El valor ingresado ya existe en la base de datos.");
        } catch (DataAccessException e) {
            showError("Error al actualizar", e.getMessage());
        }
    }

    private void deleteRow() {
        if (selectedId == null) {
            showWarning("Selecciona un registro en la tabla primero.");
            return;
        }

        int row = table.getSelectedRow();
        String description = row >= 0 && tableModel.getColumnCount() > 1
            ? String.valueOf(tableModel.getValueAt(row, 1))
            : String.valueOf(selectedId);

        int confirm = JOptionPane.showConfirmDialog(this,
            "¿Deseas eliminar: " + description + "?\nEsta acción no se puede deshacer.",
            "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            if (service.delete(selectedId)) {
                showSuccess(definition.entityName() + " eliminado correctamente.");
                clearForm();
                loadRows();
            } else {
                showWarning("No se encontró el registro para eliminar.");
            }
        } catch (DataAccessException e) {
            showError("Error al eliminar", e.getMessage());
        }
    }

    private void onTableRowSelected() {
        int row = table.getSelectedRow();
        if (row == -1) {
            return;
        }

        selectedId = tableModel.getValueAt(row, 0);
        List<FieldDefinition> visible = definition.tableFields();
        for (int i = 1; i < visible.size(); i++) {
            FieldDefinition field = visible.get(i);
            JTextField textField = fields.get(field.property());
            if (textField != null) {
                Object value = tableModel.getValueAt(row, i);
                textField.setText(value == null ? "" : value.toString());
            }
        }

        btnUpdate.setEnabled(true);
        btnDelete.setEnabled(true);
        btnInsert.setEnabled(false);
    }

    private void clearForm() {
        fields.values().forEach(field -> field.setText(""));
        selectedId = null;
        table.clearSelection();

        btnInsert.setEnabled(true);
        btnUpdate.setEnabled(false);
        btnDelete.setEnabled(false);
    }

    private Map<String, Object> buildValuesFromForm() {
        Map<String, Object> values = new LinkedHashMap<>();
        for (FieldDefinition field : definition.editableFields()) {
            JTextField textField = fields.get(field.property());
            String text = textField == null ? "" : textField.getText().trim();
            String error = field.validate(text);
            if (error != null) {
                showWarning(error);
                return null;
            }
            values.put(field.property(), text);
        }
        return values;
    }

    /** Cambia de base de datos Y de entidad: servicio, definición, campos y tabla. */
    private void switchProfile(String profile) {
        if (profile == null || profile.equals(currentProfile)) {
            return;
        }
        DataContext candidate = null;
        try {
            candidate = contexts.get(profile);
            candidate.open();
            RecordService nextService = candidate.service();
            service.close();

            context = candidate;
            service = nextService;
            currentProfile = profile;
            definition = service.definition();

            rebuildCenter();
            updateTitles();
            updateConnectionStatus();
            loadRows();
        } catch (RuntimeException e) {
            if (candidate != null && candidate != context) {
                try {
                    candidate.close();
                } catch (RuntimeException ignored) {
                    // Se conserva el error original del cambio de contexto.
                }
            }
            showError("No se pudo cambiar de origen", e.getMessage());
            profileCombo.setSelectedItem(currentProfile);
        }
    }

    private void updateTitles() {
        String title = "Gestión de " + definition.pluralName();
        setTitle("DB Component — " + title);
        labelTitle.setText("🗄️  " + title);
        labelTableTitle.setText(definition.pluralName() + " Registrados");
    }

    private void updateConnectionStatus() {
        if (service.isConnected()) {
            labelConnectionStatus.setText("● Conectado");
            labelConnectionStatus.setForeground(STATUS_OK);
        } else {
            labelConnectionStatus.setText("● Sin conexión");
            labelConnectionStatus.setForeground(STATUS_ERR);
        }
    }

    private void disconnectSafely() {
        try {
            contexts.close();
        } catch (RuntimeException e) {
            System.err.println("Error al cerrar los contextos: " + e.getMessage());
        }
    }

    // ── Diálogos de mensajes ──────────────────────────────────────────────────

    private void showSuccess(String message) {
        JOptionPane.showMessageDialog(this, message, "✅ Éxito", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showWarning(String message) {
        JOptionPane.showMessageDialog(this, message, "⚠️ Atención", JOptionPane.WARNING_MESSAGE);
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, "❌ " + title, JOptionPane.ERROR_MESSAGE);
    }
}
