package com.dbcomponent.ui;

import com.dbcomponent.component.DBComponent;
import com.dbcomponent.core.ConnectionConfig;
import com.dbcomponent.core.DBComponentException;
import com.dbcomponent.core.DataAccessException;
import com.dbcomponent.core.DuplicateKeyException;
import com.dbcomponent.core.QueryResult;
import com.dbcomponent.datamodel.DataModel;
import com.dbcomponent.metadata.ColumnMetadata;
import com.dbcomponent.metadata.DatabaseMetadata;
import com.dbcomponent.metadata.ForeignKeyMetadata;
import com.dbcomponent.metadata.TableMetadata;
import com.dbcomponent.record.FieldDefinition;
import com.dbcomponent.record.RecordDefinition;
import com.dbcomponent.record.RecordRow;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
    //  DEPENDENCIAS
    // =========================================================================
    private final MainWindowController controller;
    private RecordDefinition definition;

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
    private JComboBox<String> contextCombo;

    private JButton btnInsert;
    private JButton btnUpdate;
    private JButton btnDelete;

    private JPanel centerHolder;

    // Componente spec (4.x)
    private final DBComponent dbComponent = new DBComponent();
    private JTextField txtConnUrl;
    private JTextField txtConnUser;
    private JPasswordField txtConnPassword;
    private JTextField txtConnDriver;
    private JComboBox<String> cmbConnManager;
    private JLabel lblSpecConnStatus;
    private JTextArea txtSql;
    private DefaultTableModel sqlTableModel;
    private JTable sqlTable;
    private JLabel lblSqlStatus;
    private JComboBox<String> cmbNamedQuery;
    private JTextField txtNamedParams;
    private DefaultTableModel namedTableModel;
    private JTable namedTable;
    private JTextArea txtNamedSql;
    private JTextArea txtTxLog;
    private JLabel lblTxStatus;
    private JTextArea txtModelOutput;
    private JTree metadataTree;
    private JTextArea txtMetadataInfo;

    // =========================================================================
    //  CONSTRUCTOR
    // =========================================================================

    public MainWindow(MainWindowController controller) {
        this.controller = controller;
        this.definition = controller.definition();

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
        setSize(1200, 720);
        setMinimumSize(new Dimension(1000, 620));
        setLocationRelativeTo(null);
        getContentPane().setBackground(COLOR_BG);
        setLayout(new BorderLayout(0, 0));

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                disconnectSafely();
            }
        });

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(FONT_LABEL);
        tabs.addTab("CRUD", buildCrudTab());
        tabs.addTab("Conexión", buildConnectionTab());
        tabs.addTab("Consultas SQL", buildSqlTab());
        tabs.addTab("Named Queries", buildNamedQueriesTab());
        tabs.addTab("Transacciones", buildTransactionsTab());
        tabs.addTab("Modelo de datos", buildDataModelTab());
        tabs.addTab("Metadatos", buildMetadataTab());
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildCrudTab() {
        JPanel crud = new JPanel(new BorderLayout(0, 0));
        crud.setBackground(COLOR_BG);
        crud.add(buildHeader(), BorderLayout.NORTH);
        centerHolder = new JPanel(new BorderLayout());
        centerHolder.setBackground(COLOR_BG);
        crud.add(centerHolder, BorderLayout.CENTER);
        crud.add(buildStatusBar(), BorderLayout.SOUTH);
        return crud;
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

        contextCombo = new JComboBox<>(controller.contextNames().toArray(new String[0]));
        contextCombo.setSelectedItem(controller.activeName());
        contextCombo.setFont(FONT_STATUS);
        contextCombo.setBackground(Color.WHITE);
        contextCombo.addActionListener(e -> {
            if (table != null) {
                switchContext((String) contextCombo.getSelectedItem());
            }
        });

        labelConnectionStatus = new JLabel();
        labelConnectionStatus.setFont(FONT_STATUS);
        labelConnectionStatus.setForeground(COLOR_HEADER_FG);

        right.add(originLabel);
        right.add(contextCombo);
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
        button.setUI(new BasicButtonUI());
        button.setFont(FONT_BTN);
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setBorder(new EmptyBorder(8, 12, 8, 12));
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        return button;
    }

    // =========================================================================
    //  DELEGACIÓN DE ACCIONES (la vista sólo renderiza y muestra mensajes)
    // =========================================================================

    private void loadRows() {
        try {
            List<RecordRow> rows = controller.rows();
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
        try {
            Map<String, Object> values = controller.validated(buildValuesFromForm());
            RecordRow created = controller.insert(values);
            showSuccess(definition.entityName() + " registrado correctamente con ID: " + created.id());
            clearForm();
            loadRows();
        } catch (MainWindowController.ValidationException e) {
            showWarning(e.getMessage());
        } catch (DuplicateKeyException e) {
            showError("Datos duplicados", "El valor ingresado ya existe en la base de datos.");
        } catch (DataAccessException e) {
            showError("Error al registrar", e.getMessage());
        }
    }

    private void updateRow() {
        if (selectedId == null) {
            showWarning("Selecciona un registro en la tabla primero.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            "¿Deseas actualizar los datos de este " + definition.entityName().toLowerCase() + "?",
            "Confirmar actualización", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            Map<String, Object> values = controller.validated(buildValuesFromForm());
            if (controller.update(selectedId, values)) {
                showSuccess(definition.entityName() + " actualizado correctamente.");
                clearForm();
                loadRows();
            } else {
                showWarning("No se encontró el registro para actualizar.");
            }
        } catch (MainWindowController.ValidationException e) {
            showWarning(e.getMessage());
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
            if (controller.delete(selectedId)) {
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

    /** Sólo lee el formulario; la validación es responsabilidad del controlador. */
    private Map<String, Object> buildValuesFromForm() {
        Map<String, Object> values = new LinkedHashMap<>();
        for (FieldDefinition field : definition.editableFields()) {
            JTextField textField = fields.get(field.property());
            values.put(field.property(), textField == null ? "" : textField.getText());
        }
        return values;
    }

    /** Cambia de base de datos y de dominio delegando en el controlador. */
    private void switchContext(String name) {
        if (name == null || name.equals(controller.activeName())) {
            return;
        }
        try {
            controller.switchContext(name);
            definition = controller.definition();
            rebuildCenter();
            updateTitles();
            updateConnectionStatus();
            loadRows();
        } catch (RuntimeException e) {
            showError("No se pudo cambiar de origen", e.getMessage());
            contextCombo.setSelectedItem(controller.activeName());
        }
    }

    private void updateTitles() {
        String title = "Gestión de " + definition.pluralName();
        setTitle("DB Component — " + title);
        labelTitle.setText("🗄️  " + title);
        labelTableTitle.setText(definition.pluralName() + " Registrados");
    }

    private void updateConnectionStatus() {
        if (controller.isConnected()) {
            labelConnectionStatus.setText("● Conectado");
            labelConnectionStatus.setForeground(STATUS_OK);
        } else {
            labelConnectionStatus.setText("● Sin conexión");
            labelConnectionStatus.setForeground(STATUS_ERR);
        }
    }

    private void disconnectSafely() {
        try {
            controller.close();
        } catch (RuntimeException e) {
            System.err.println("Error al cerrar los contextos: " + e.getMessage());
        }
        try {
            dbComponent.close();
        } catch (RuntimeException e) {
            System.err.println("Error al cerrar DBComponent: " + e.getMessage());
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

    // =========================================================================
    //  SPEC TABS (4.1 - 4.7)
    // =========================================================================

    private JScrollPane buildConnectionTab() {
        JPanel panel = baseCardPanel();
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        cmbConnManager = new JComboBox<>(new String[]{"PostgreSQL", "SQLite"});
        txtConnUrl = new JTextField("jdbc:sqlite:./app.db", 40);
        txtConnUser = new JTextField("", 20);
        txtConnPassword = new JPasswordField("", 20);
        txtConnDriver = new JTextField("org.sqlite.JDBC", 30);
        lblSpecConnStatus = new JLabel("● Sin conexión");
        lblSpecConnStatus.setForeground(STATUS_ERR);

        cmbConnManager.addActionListener(e -> applyManagerDefaults());
        int row = 0;
        addRow(form, c, row++, "Gestor", cmbConnManager);
        addRow(form, c, row++, "URL", txtConnUrl);
        addRow(form, c, row++, "Usuario", txtConnUser);
        addRow(form, c, row++, "Contraseña", txtConnPassword);
        addRow(form, c, row++, "Driver JDBC", txtConnDriver);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton btnConnect = createButton("Conectar", BTN_INSERT);
        JButton btnDisconnect = createButton("Desconectar", BTN_DELETE);
        JButton btnStatus = createButton("Estado", BTN_REFRESH);
        btnConnect.addActionListener(e -> connectSpec());
        btnDisconnect.addActionListener(e -> disconnectSpec());
        btnStatus.addActionListener(e -> refreshSpecStatus());
        actions.add(btnConnect);
        actions.add(btnDisconnect);
        actions.add(btnStatus);
        actions.add(lblSpecConnStatus);

        c.gridx = 0; c.gridy = row; c.gridwidth = 2;
        form.add(actions, c);

        panel.add(sectionTitle("Conexión (Connect / Disconnect)"), BorderLayout.NORTH);
        panel.add(form, BorderLayout.CENTER);
        applyManagerDefaults();
        return wrapScroll(panel);
    }

    private JPanel buildSqlTab() {
        JPanel panel = baseCardPanel();
        panel.setLayout(new BorderLayout(8, 8));

        txtSql = new JTextArea(8, 60);
        txtSql.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        txtSql.setText("SELECT name FROM sqlite_master WHERE type='table'");
        sqlTableModel = new DefaultTableModel();
        sqlTable = new JTable(sqlTableModel);
        styleTable(sqlTable);
        lblSqlStatus = new JLabel("Listo");

        JButton run = createButton("Ejecutar SQL", BTN_INSERT);
        run.addActionListener(e -> runSql());

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.setOpaque(false);
        top.add(new JScrollPane(txtSql), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(run);
        actions.add(lblSqlStatus);
        top.add(actions, BorderLayout.SOUTH);

        panel.add(sectionTitle("Consultas SQL (encapsuladas por DBComponent)"), BorderLayout.NORTH);
        panel.add(top, BorderLayout.PAGE_START);
        panel.add(new JScrollPane(sqlTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildNamedQueriesTab() {
        JPanel panel = baseCardPanel();
        cmbNamedQuery = new JComboBox<>();
        txtNamedParams = new JTextField(30);
        txtNamedSql = new JTextArea(4, 60);
        txtNamedSql.setEditable(false);
        txtNamedSql.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        namedTableModel = new DefaultTableModel();
        namedTable = new JTable(namedTableModel);
        styleTable(namedTable);

        JButton load = createButton("Cargar Queries.json", BTN_REFRESH);
        JButton loadFile = createButton("Cargar archivo...", BTN_CLEAR);
        JButton run = createButton("Ejecutar Named Query", BTN_INSERT);
        load.addActionListener(e -> loadNamedQueriesResource());
        loadFile.addActionListener(e -> loadNamedQueriesFile());
        run.addActionListener(e -> runNamedQuery());
        cmbNamedQuery.addActionListener(e -> showSelectedNamedQuery());

        JPanel controls = new JPanel(new GridBagLayout());
        controls.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        addRow(controls, c, 0, "Consulta", cmbNamedQuery);
        addRow(controls, c, 1, "Parámetros (coma)", txtNamedParams);
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2;
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false); actions.add(load); actions.add(loadFile); actions.add(run);
        controls.add(actions, c);
        c.gridy = 3; controls.add(new JScrollPane(txtNamedSql), c);

        panel.setLayout(new BorderLayout(8, 8));
        panel.add(sectionTitle("Named Queries (Queries.json)"), BorderLayout.NORTH);
        panel.add(controls, BorderLayout.PAGE_START);
        panel.add(new JScrollPane(namedTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildTransactionsTab() {
        JPanel panel = baseCardPanel();
        txtTxLog = new JTextArea(12, 60);
        txtTxLog.setEditable(false);
        txtTxLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        lblTxStatus = new JLabel("Transacción: inactiva");

        JButton begin = createButton("Begin", BTN_CLEAR);
        JButton commit = createButton("Commit", BTN_UPDATE);
        JButton rollback = createButton("Rollback", BTN_DELETE);
        JButton demo = createButton("Demo commit/rollback", BTN_INSERT);
        begin.addActionListener(e -> txBegin());
        commit.addActionListener(e -> txCommit());
        rollback.addActionListener(e -> txRollback());
        demo.addActionListener(e -> txDemo());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(begin); actions.add(commit); actions.add(rollback); actions.add(demo); actions.add(lblTxStatus);

        panel.setLayout(new BorderLayout(8, 8));
        panel.add(sectionTitle("Transacciones (BEGIN / COMMIT / ROLLBACK)"), BorderLayout.NORTH);
        panel.add(actions, BorderLayout.PAGE_START);
        panel.add(new JScrollPane(txtTxLog), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildDataModelTab() {
        JPanel panel = baseCardPanel();
        txtModelOutput = new JTextArea(20, 70);
        txtModelOutput.setEditable(false);
        txtModelOutput.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JButton load = createButton("Cargar Model.yml (resource)", BTN_INSERT);
        JButton loadFile = createButton("Cargar archivo...", BTN_REFRESH);
        load.addActionListener(e -> loadModelResource());
        loadFile.addActionListener(e -> loadModelFile());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false); actions.add(load); actions.add(loadFile);
        panel.setLayout(new BorderLayout(8, 8));
        panel.add(sectionTitle("Load Data Model (YAML)"), BorderLayout.NORTH);
        panel.add(actions, BorderLayout.PAGE_START);
        panel.add(new JScrollPane(txtModelOutput), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildMetadataTab() {
        JPanel panel = baseCardPanel();
        metadataTree = new JTree(new javax.swing.tree.DefaultMutableTreeNode("Sin metadatos"));
        txtMetadataInfo = new JTextArea(8, 40);
        txtMetadataInfo.setEditable(false);
        txtMetadataInfo.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JButton load = createButton("Listar metadatos", BTN_INSERT);
        load.addActionListener(e -> loadMetadata());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false); actions.add(load);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(metadataTree), new JScrollPane(txtMetadataInfo));
        split.setDividerLocation(350);
        panel.setLayout(new BorderLayout(8, 8));
        panel.add(sectionTitle("List Metadata (DatabaseMetaData)"), BorderLayout.NORTH);
        panel.add(actions, BorderLayout.PAGE_START);
        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    // ── Spec actions ────────────────────────────────────────────────────────

    private void applyManagerDefaults() {
        String manager = (String) cmbConnManager.getSelectedItem();
        if ("PostgreSQL".equals(manager)) {
            txtConnUrl.setText("jdbc:postgresql://localhost:5432/sakila2");
            txtConnDriver.setText("org.postgresql.Driver");
            if (txtConnUser.getText().isBlank()) txtConnUser.setText("postgres");
        } else {
            txtConnUrl.setText("jdbc:sqlite:./app.db");
            txtConnDriver.setText("org.sqlite.JDBC");
        }
    }

    private void connectSpec() {
        try {
            String url = txtConnUrl.getText().trim();
            String user = txtConnUser.getText().trim();
            String pass = new String(txtConnPassword.getPassword());
            String driver = txtConnDriver.getText().trim();
            ConnectionConfig cfg = new ConnectionConfig(url, user.isBlank() ? null : user, pass.isBlank() ? null : pass, driver, 10);
            dbComponent.connect(cfg);
            refreshSpecStatus();
            showSuccess("Conexión establecida: " + url);
        } catch (Exception e) {
            showError("Conexión", e.getMessage());
            refreshSpecStatus();
        }
    }

    private void disconnectSpec() {
        try {
            dbComponent.disconnect();
            refreshSpecStatus();
        } catch (Exception e) {
            showError("Desconexión", e.getMessage());
        }
    }

    private void refreshSpecStatus() {
        boolean ok = dbComponent.isConnected();
        lblSpecConnStatus.setText(ok ? "● Conectado" : "● Sin conexión");
        lblSpecConnStatus.setForeground(ok ? STATUS_OK : STATUS_ERR);
    }

    private void runSql() {
        try {
            ensureSpecConnected();
            String sql = txtSql.getText();
            QueryResult result = dbComponent.executeQuery(sql);
            renderResult(result, sqlTableModel);
            lblSqlStatus.setText(result.isUpdate() ? "Filas afectadas: " + result.getAffectedRows() : "Filas: " + result.getRows().size());
        } catch (Exception e) {
            showError("Consulta SQL", e.getMessage());
        }
    }

    private void loadNamedQueriesResource() {
        try {
            dbComponent.loadNamedQueries("Queries.json");
            refreshNamedQueryList();
            showSuccess("Queries.json cargado desde recursos.");
        } catch (Exception e) {
            showError("Named Queries", e.getMessage());
        }
    }

    private void loadNamedQueriesFile() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try {
                dbComponent.loadNamedQueries(file.toPath());
                refreshNamedQueryList();
                showSuccess("Consultas cargadas: " + file.getName());
            } catch (Exception e) {
                showError("Named Queries", e.getMessage());
            }
        }
    }

    private void refreshNamedQueryList() {
        cmbNamedQuery.removeAllItems();
        for (String name : dbComponent.getNamedQueries().all().keySet()) {
            cmbNamedQuery.addItem(name);
        }
        showSelectedNamedQuery();
    }

    private void showSelectedNamedQuery() {
        String name = (String) cmbNamedQuery.getSelectedItem();
        if (name == null) { txtNamedSql.setText(""); return; }
        try { txtNamedSql.setText(dbComponent.getNamedQueries().get(name)); }
        catch (Exception e) { txtNamedSql.setText(""); }
    }

    private void runNamedQuery() {
        try {
            ensureSpecConnected();
            String name = (String) cmbNamedQuery.getSelectedItem();
            if (name == null || name.isBlank()) {
                showWarning("Selecciona o carga una consulta nombrada.");
                return;
            }
            Object[] params = parseParams(txtNamedParams.getText());
            QueryResult result = dbComponent.executeNamedQuery(name, params);
            renderResult(result, namedTableModel);
        } catch (Exception e) {
            showError("Named Query", e.getMessage());
        }
    }

    private void txBegin() {
        try { ensureSpecConnected(); dbComponent.beginTransaction(); txLog("BEGIN"); refreshTxStatus(); }
        catch (Exception e) { showError("Transacción", e.getMessage()); }
    }

    private void txCommit() {
        try { dbComponent.commit(); txLog("COMMIT"); refreshTxStatus(); }
        catch (Exception e) { showError("Transacción", e.getMessage()); }
    }

    private void txRollback() {
        try { dbComponent.rollback(); txLog("ROLLBACK"); refreshTxStatus(); }
        catch (Exception e) { showError("Transacción", e.getMessage()); }
    }

    private void txDemo() {
        try {
            ensureSpecConnected();
            String table = JOptionPane.showInputDialog(this, "Tabla para demo (debe existir):", "items");
            if (table == null || table.isBlank()) return;
            dbComponent.beginTransaction(); txLog("BEGIN demo");
            QueryResult r1 = dbComponent.executeQuery("INSERT INTO " + table + "(name, quantity, price) VALUES (?,?,?)", "TX_DEMO", 1, 1);
            txLog("INSERT demo filas=" + r1.getAffectedRows());
            dbComponent.rollback(); txLog("ROLLBACK demo");
            showSuccess("Demo completada: INSERT ejecutado y luego ROLLBACK. Verifica que no quedó el registro TX_DEMO.");
            refreshTxStatus();
        } catch (Exception e) {
            try { if (dbComponent.isTransactionActive()) dbComponent.rollback(); } catch (Exception ignored) {}
            txLog("ERROR demo: " + e.getMessage());
            refreshTxStatus();
            showError("Demo transacción", e.getMessage());
        }
    }

    private void loadModelResource() {
        try {
            DataModel model = dbComponent.loadDataModel("Model.yml");
            txtModelOutput.setText(renderModel(model));
        } catch (Exception e) { showError("Modelo YAML", e.getMessage()); }
    }

    private void loadModelFile() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                DataModel model = dbComponent.loadDataModel(chooser.getSelectedFile().toPath());
                txtModelOutput.setText(renderModel(model));
            } catch (Exception e) { showError("Modelo YAML", e.getMessage()); }
        }
    }

    private void loadMetadata() {
        try {
            ensureSpecConnected();
            DatabaseMetadata meta = dbComponent.listMetadata();
            txtMetadataInfo.setText("Producto: " + meta.getProductName() + "\nVersión: " + meta.getProductVersion()
                + "\nDriver: " + meta.getDriverName() + " " + meta.getDriverVersion()
                + "\nURL: " + meta.getUrl() + "\nUsuario: " + meta.getUserName()
                + "\nTablas: " + meta.getTables().size());
            javax.swing.tree.DefaultMutableTreeNode root = new javax.swing.tree.DefaultMutableTreeNode(meta.getProductName());
            for (TableMetadata t : meta.getTables()) {
                javax.swing.tree.DefaultMutableTreeNode tn = new javax.swing.tree.DefaultMutableTreeNode("Tabla: " + t.getName());
                javax.swing.tree.DefaultMutableTreeNode cols = new javax.swing.tree.DefaultMutableTreeNode("Columnas");
                for (ColumnMetadata col : t.getColumns()) {
                    cols.add(new javax.swing.tree.DefaultMutableTreeNode(col.getName() + " : " + col.getTypeName()
                        + (col.isNullable() ? "" : " NOT NULL") + (col.isAutoIncrement() ? " AUTO" : "")));
                }
                javax.swing.tree.DefaultMutableTreeNode pks = new javax.swing.tree.DefaultMutableTreeNode("PK: " + t.getPrimaryKeys());
                javax.swing.tree.DefaultMutableTreeNode fks = new javax.swing.tree.DefaultMutableTreeNode("FKs");
                for (ForeignKeyMetadata fk : t.getForeignKeys()) {
                    fks.add(new javax.swing.tree.DefaultMutableTreeNode(fk.getColumnName() + " -> " + fk.getReferencedTable() + "." + fk.getReferencedColumn()));
                }
                tn.add(cols); tn.add(pks); tn.add(fks);
                root.add(tn);
            }
            metadataTree.setModel(new javax.swing.tree.DefaultTreeModel(root));
            for (int i = 0; i < metadataTree.getRowCount(); i++) metadataTree.expandRow(i);
        } catch (Exception e) { showError("Metadatos", e.getMessage()); }
    }

    // ── Spec helpers ────────────────────────────────────────────────────────

    private void ensureSpecConnected() {
        if (!dbComponent.isConnected()) {
            throw new DBComponentException("No hay conexión activa en DBComponent. Usa la pestaña Conexión.");
        }
    }

    private Object[] parseParams(String text) {
        if (text == null || text.isBlank()) return new Object[0];
        String[] parts = text.split(",");
        Object[] params = new Object[parts.length];
        for (int i = 0; i < parts.length; i++) params[i] = parts[i].trim();
        return params;
    }

    private void renderResult(QueryResult result, DefaultTableModel model) {
        model.setRowCount(0);
        model.setColumnCount(0);
        if (result.isUpdate()) {
            model.setColumnIdentifiers(new Object[]{"affectedRows", "generatedKey"});
            model.addRow(new Object[]{result.getAffectedRows(), result.getGeneratedKey()});
            return;
        }
        for (String col : result.getColumns()) model.addColumn(col);
        for (Map<String, Object> row : result.getRows()) {
            Object[] data = new Object[result.getColumns().size()];
            for (int i = 0; i < result.getColumns().size(); i++) data[i] = row.get(result.getColumns().get(i));
            model.addRow(data);
        }
    }

    private String renderModel(DataModel model) {
        StringBuilder sb = new StringBuilder();
        sb.append("version: ").append(model.getVersion()).append('\n');
        sb.append("database: ").append(model.getDatabase()).append('\n');
        for (DataModel.EntityModel e : model.getEntities()) {
            sb.append("\nEntidad: ").append(e.getName()).append('\n');
            for (DataModel.ColumnModel c : e.getColumns()) {
                sb.append("  - ").append(c.getName()).append(" ").append(c.getType());
                if (Boolean.TRUE.equals(c.getPrimaryKey())) sb.append(" PK");
                if (Boolean.TRUE.equals(c.getAutoIncrement())) sb.append(" AUTO");
                if (Boolean.FALSE.equals(c.getNullable())) sb.append(" NOT NULL");
                if (c.getLength() != null) sb.append("(").append(c.getLength()).append(")");
                if (c.getReferences() != null) sb.append(" -> ").append(c.getReferences());
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    private void txLog(String msg) {
        txtTxLog.append(msg + "\n");
    }

    private void refreshTxStatus() {
        boolean active = dbComponent.isTransactionActive();
        lblTxStatus.setText("Transacción: " + (active ? "activa" : "inactiva"));
        lblTxStatus.setForeground(active ? BTN_UPDATE : STATUS_ERR);
    }

    private JPanel baseCardPanel() {
        JPanel card = new JPanel(new BorderLayout(0, 16));
        card.setBackground(COLOR_CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
            new EmptyBorder(20, 20, 20, 20)
        ));
        return card;
    }

    private JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 15));
        l.setForeground(new Color(30, 41, 59));
        l.setBorder(new EmptyBorder(0, 0, 8, 0));
        return l;
    }

    private void addRow(JPanel form, GridBagConstraints c, int row, String label, JComponent field) {
        c.gridwidth = 1; c.weightx = 0; c.gridx = 0; c.gridy = row;
        JLabel l = new JLabel(label);
        l.setFont(FONT_LABEL);
        form.add(l, c);
        c.gridx = 1; c.weightx = 1;
        form.add(field, c);
    }

    private JScrollPane wrapScroll(JPanel panel) {
        JScrollPane sp = new JScrollPane(panel);
        sp.setBorder(null);
        sp.getViewport().setBackground(COLOR_BG);
        return sp;
    }

    private void styleTable(JTable t) {
        t.setFont(FONT_INPUT);
        t.setRowHeight(26);
        t.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
    }
}
