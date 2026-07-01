/**
 * Màn hình Home — PnR Timing Debugger
 *
 * @since   11.0.0
 * @package com.snst
 * @author  triti
 */
package com.snst;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.io.File;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HomeScreen {

    private TextArea         terminalArea;
    private Label            clockLabel;
    private Label            statusBarLabel;
    private Label            cwdBarLabel;
    private Label            lineCountLabel;
    private Button           runBtn;
    private TextField        workingDirField;
    private boolean          isRunning = false;
    private boolean          isBusy    = false;
    private int              lineCount = 0;
    private String           workingDir = "/Users/tritin/Study/Coding/SNST-app/mock";
    private int              inputStartPos = 0;

    private ComboBox<String> nlibBox;
    private ComboBox<String> blockBox;

    // ── Report section ────────────────────────────────────────────
    // Checkbox: tích = gen report khi Run (dùng file Tcl)
    // Browse:   chọn file .rpt có sẵn để xem
    // 2 lựa chọn loại trừ nhau — chọn 1 cái kia tự mờ
    private CheckBox         generateReportCheck;
    private TextField        reportPathField;
    private Button           reportBrowseBtn;
    // Đường dẫn file .rpt đã chọn qua Browse (null nếu chưa chọn)
    private String           selectedReportPath = null;

    public void show(Stage stage) {
        stage.setTitle("PnR Timing Debugger - SNST VIETNAM");
        stage.setWidth(1320);
        stage.setHeight(920);
        stage.setMinWidth(1000);
        stage.setMinHeight(720);
        stage.centerOnScreen();

        BorderPane root = buildRoot();
        stage.setScene(new Scene(root, Color.web("#F5F6F8")));
        stage.show();

        startClock();
        startTerminalSession();
    }

    // ═══════════════════════════════════════════════════════════════
    //  ROOT
    // ═══════════════════════════════════════════════════════════════
    private BorderPane buildRoot() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #F5F6F8;");
        root.setTop(buildHeader());

        VBox center = new VBox(0);
        VBox terminal = buildTerminal();
        VBox.setVgrow(terminal, Priority.ALWAYS);
        center.getChildren().addAll(
            buildToolbar(),
            buildWorkingDirBar(),
            buildDesignSelectorBar(),
            buildReportBar(),          // ← Thêm mới
            terminal
        );
        VBox.setVgrow(center, Priority.ALWAYS);

        root.setCenter(center);
        root.setBottom(buildStatusBar());
        return root;
    }

    // ═══════════════════════════════════════════════════════════════
    //  HEADER
    // ═══════════════════════════════════════════════════════════════
    private HBox buildHeader() {
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14, 28, 14, 28));
        header.setStyle("-fx-background-color: #0D1117;");

        ImageView logo = new ImageView(
            new Image(getClass().getResourceAsStream("/images/logo.png"))
        );
        logo.setFitWidth(140);
        logo.setFitHeight(140);
        logo.setPreserveRatio(true);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button logoutBtn = new Button("⇥  Logout");
        logoutBtn.setFont(Font.font("Arial", FontWeight.SEMI_BOLD, 13));
        logoutBtn.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: rgba(255,255,255,0.7);" +
            "-fx-cursor: hand;"
        );
        logoutBtn.setOnMouseEntered(e -> logoutBtn.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: white;" +
            "-fx-cursor: hand;"
        ));
        logoutBtn.setOnMouseExited(e -> logoutBtn.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: rgba(255,255,255,0.7);" +
            "-fx-cursor: hand;"
        ));
        logoutBtn.setOnAction(e -> {
            ToolLauncher.stopSession();
            Stage stage = (Stage) logoutBtn.getScene().getWindow();
            new LoginScreen().show(stage);
        });

        header.getChildren().addAll(logo, spacer, logoutBtn);
        return header;
    }

    // ═══════════════════════════════════════════════════════════════
    //  TOOLBAR
    // ═══════════════════════════════════════════════════════════════
    private HBox buildToolbar() {
        HBox bar = new HBox(14);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(16, 28, 16, 28));
        bar.setStyle("-fx-background-color: #F5F6F8;");

        runBtn            = buildBtn("▶  Run",     "#C62828", "#B71C1C", true);
        Button reportBtn  = buildBtn("  Report",   "#FFFFFF", "#F3F4F6", false);
        Button clearBtn   = buildBtn("  Clear",    "#FFFFFF", "#F3F4F6", false);
        Button refreshBtn = buildBtn("↻  Refresh", "#FFFFFF", "#F3F4F6", false);

        runBtn.setOnAction(e     -> handleRunStop());
        clearBtn.setOnAction(e   -> handleClear());
        refreshBtn.setOnAction(e -> handleRefresh());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label statusDot = new Label("●");
        statusDot.setStyle("-fx-text-fill: #9CA3AF; -fx-font-size: 10;");

        statusBarLabel = new Label("Idle");
        statusBarLabel.setFont(Font.font("Arial", FontWeight.SEMI_BOLD, 13));
        statusBarLabel.setStyle("-fx-text-fill: #374151;");

        HBox statusBadge = new HBox(8, statusDot, statusBarLabel);
        statusBadge.setAlignment(Pos.CENTER_LEFT);
        statusBadge.setPadding(new Insets(8, 16, 8, 16));
        statusBadge.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #D1D5DB;" +
            "-fx-border-radius: 8;" +
            "-fx-border-width: 1;"
        );

        bar.getChildren().addAll(
            runBtn, reportBtn, clearBtn, refreshBtn, spacer, statusBadge
        );
        return bar;
    }

    private Button buildBtn(String text, String bg, String hover, boolean isAccent) {
        Button btn = new Button(text);
        btn.setFont(Font.font("Arial", isAccent ? FontWeight.BOLD : FontWeight.SEMI_BOLD, 13));
        btn.setPrefHeight(36);
        btn.setPadding(new Insets(0, 18, 0, 18));

        String textColor = isAccent ? "white" : "#374151";

        String styleBase =
            "-fx-background-color: " + bg + ";" +
            "-fx-text-fill: " + textColor + ";" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: " + (isAccent ? bg : "#D1D5DB") + ";" +
            "-fx-border-radius: 8;" +
            "-fx-border-width: 1;" +
            "-fx-cursor: hand;";

        String styleHover =
            "-fx-background-color: " + hover + ";" +
            "-fx-text-fill: " + textColor + ";" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: " + (isAccent ? hover : "#D1D5DB") + ";" +
            "-fx-border-radius: 8;" +
            "-fx-border-width: 1;" +
            "-fx-cursor: hand;";

        btn.setStyle(styleBase);
        btn.setOnMouseEntered(e -> btn.setStyle(styleHover));
        btn.setOnMouseExited(e  -> btn.setStyle(styleBase));
        return btn;
    }

    // ═══════════════════════════════════════════════════════════════
    //  WORKING DIR BAR
    // ═══════════════════════════════════════════════════════════════
    private HBox buildWorkingDirBar() {
        HBox bar = new HBox(12);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 28, 16, 28));
        bar.setStyle("-fx-background-color: #F5F6F8;");

        Label folderIcon = new Label("📁");
        folderIcon.setStyle("-fx-text-fill: #C62828; -fx-font-size: 13;");

        Label workingDirTitleLabel = new Label("WORKING DIR");
        workingDirTitleLabel.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        workingDirTitleLabel.setStyle("-fx-text-fill: #6B7280;");

        HBox labelGroup = new HBox(6, folderIcon, workingDirTitleLabel);
        labelGroup.setAlignment(Pos.CENTER_LEFT);
        labelGroup.setPrefWidth(140);

        workingDirField = new TextField(workingDir);
        workingDirField.setEditable(false);
        workingDirField.setPrefHeight(40);
        workingDirField.setFont(Font.font("Consolas", 13));
        workingDirField.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #D1D5DB;" +
            "-fx-border-radius: 8;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 0 12 0 12;" +
            "-fx-text-fill: #1A1A1A;"
        );
        HBox.setHgrow(workingDirField, Priority.ALWAYS);

        Button browseBtn = new Button("📂  Browse...");
        browseBtn.setFont(Font.font("Arial", FontWeight.SEMI_BOLD, 13));
        browseBtn.setPrefHeight(40);
        browseBtn.setPadding(new Insets(0, 18, 0, 18));
        browseBtn.setStyle(
            "-fx-background-color: white;" +
            "-fx-text-fill: #374151;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #D1D5DB;" +
            "-fx-border-radius: 8;" +
            "-fx-border-width: 1;" +
            "-fx-cursor: hand;"
        );
        browseBtn.setOnAction(e -> handleBrowse(browseBtn));

        bar.getChildren().addAll(labelGroup, workingDirField, browseBtn);
        return bar;
    }

    private void handleBrowse(Button source) {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Chọn thư mục chứa design");
        File initial = new File(workingDir);
        if (initial.exists()) {
            chooser.setInitialDirectory(initial);
        }
        File selected = chooser.showDialog(source.getScene().getWindow());
        if (selected != null) {
            workingDir = selected.getAbsolutePath();
            workingDirField.setText(workingDir);
            cwdBarLabel.setText("dir: " + workingDir);
            ToolLauncher.changeDirectory(workingDir);
            refreshNlibDropdown();
        }
    }

    // ═══════════════════════════════════════════════════════════════
    //  DESIGN SELECTOR BAR — NLIB → BLOCK
    // ═══════════════════════════════════════════════════════════════
    private HBox buildDesignSelectorBar() {
        HBox bar = new HBox(20);
        bar.setPadding(new Insets(0, 28, 16, 28));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle("-fx-background-color: #F5F6F8;");

        nlibBox  = new ComboBox<>();
        blockBox = new ComboBox<>();

        nlibBox.setPrefWidth(500);

        VBox nlibCol  = buildDropdownColumn("NLIB",  nlibBox);
        VBox blockCol = buildDropdownColumn("BLOCK", blockBox);

        nlibBox.setOnAction(e -> {
            String selectedNlibPath = nlibBox.getValue();
            blockBox.getItems().clear();
            if (selectedNlibPath != null) {
                blockBox.getItems().addAll(listSubFolders(selectedNlibPath));
            }
        });

        refreshNlibDropdown();

        bar.getChildren().addAll(nlibCol, blockCol);
        return bar;
    }

    // ═══════════════════════════════════════════════════════════════
    //  REPORT BAR — Checkbox "Generate" + Browse file .rpt có sẵn
    //
    //  2 lựa chọn LOẠI TRỪ NHAU:
    //  [✓] Generate Timing Report  → khi tích, Browse bên dưới bị mờ
    //  📄 [đường dẫn file .rpt] [Browse] → khi chọn file, Checkbox bị mờ
    //
    //  Reset về mặc định (cả 2 available) khi bấm Clear
    // ═══════════════════════════════════════════════════════════════
    private VBox buildReportBar() {
        VBox bar = new VBox(10);
        bar.setPadding(new Insets(0, 28, 16, 28));
        bar.setStyle("-fx-background-color: #F5F6F8;");

        // ── Dòng 1: Checkbox Generate Timing Report ───────────────
        generateReportCheck = new CheckBox("Generate Timing Report");
        generateReportCheck.setFont(Font.font("Arial", FontWeight.SEMI_BOLD, 13));
        generateReportCheck.setStyle("-fx-text-fill: #374151;");

        // Khi tích checkbox → làm mờ Browse bên dưới
        generateReportCheck.selectedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) {
                // Có tích → mờ Browse, xoá file đã chọn
                setReportBrowseEnabled(false);
                selectedReportPath = null;
                reportPathField.setText("");
                reportPathField.setPromptText("Disabled — using generated report");
            } else {
                // Bỏ tích → mở lại Browse
                setReportBrowseEnabled(true);
                reportPathField.setPromptText("Select .rpt file to view...");
            }
        });

        // ── Dòng 2: Browse file .rpt có sẵn ─────────────────────
        HBox browseRow = new HBox(12);
        browseRow.setAlignment(Pos.CENTER_LEFT);

        Label reportIcon = new Label("📄");
        reportIcon.setStyle("-fx-font-size: 13;");

        Label reportLabel = new Label("VIEW REPORT");
        reportLabel.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        reportLabel.setStyle("-fx-text-fill: #6B7280;");

        HBox labelGroup = new HBox(6, reportIcon, reportLabel);
        labelGroup.setAlignment(Pos.CENTER_LEFT);
        labelGroup.setPrefWidth(140);

        reportPathField = new TextField();
        reportPathField.setEditable(false);
        reportPathField.setPromptText("Select .rpt file to view...");
        reportPathField.setPrefHeight(36);
        reportPathField.setFont(Font.font("Consolas", 12));
        reportPathField.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #D1D5DB;" +
            "-fx-border-radius: 8;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 0 12 0 12;" +
            "-fx-text-fill: #1A1A1A;"
        );
        HBox.setHgrow(reportPathField, Priority.ALWAYS);

        reportBrowseBtn = new Button("📂  Browse...");
        reportBrowseBtn.setFont(Font.font("Arial", FontWeight.SEMI_BOLD, 13));
        reportBrowseBtn.setPrefHeight(36);
        reportBrowseBtn.setPadding(new Insets(0, 18, 0, 18));
        reportBrowseBtn.setStyle(
            "-fx-background-color: white;" +
            "-fx-text-fill: #374151;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #D1D5DB;" +
            "-fx-border-radius: 8;" +
            "-fx-border-width: 1;" +
            "-fx-cursor: hand;"
        );

        // Khi chọn file .rpt → làm mờ Checkbox bên trên
        reportBrowseBtn.setOnAction(e -> handleReportBrowse(reportBrowseBtn));

        browseRow.getChildren().addAll(labelGroup, reportPathField, reportBrowseBtn);
        bar.getChildren().addAll(generateReportCheck, browseRow);
        return bar;
    }

    /**
     * Xử lý khi bấm Browse chọn file .rpt có sẵn
     * Khi chọn file xong → Checkbox bị mờ (2 lựa chọn loại trừ nhau)
     * Khi xoá file (chọn lại) → Checkbox mở lại
     */
    private void handleReportBrowse(Button source) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn file report (.rpt)");
        chooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Report files", "*.rpt"),
            new FileChooser.ExtensionFilter("All files", "*.*")
        );

        // Mở tại thư mục workingDir nếu có
        File initialDir = new File(workingDir);
        if (initialDir.exists()) {
            chooser.setInitialDirectory(initialDir);
        }

        File selected = chooser.showOpenDialog(source.getScene().getWindow());
        if (selected != null) {
            selectedReportPath = selected.getAbsolutePath();
            reportPathField.setText(selectedReportPath);

            // Có file .rpt → mờ Checkbox, không cho tích
            generateReportCheck.setSelected(false);
            generateReportCheck.setDisable(true);
            generateReportCheck.setStyle("-fx-text-fill: #9CA3AF;");
        }
    }

    /**
     * Bật/tắt Browse file .rpt
     * disabled = true  → mờ, không click được
     * disabled = false → bình thường
     */
    private void setReportBrowseEnabled(boolean enabled) {
        reportBrowseBtn.setDisable(!enabled);
        reportPathField.setDisable(!enabled);

        if (enabled) {
            reportBrowseBtn.setStyle(
                "-fx-background-color: white;" +
                "-fx-text-fill: #374151;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #D1D5DB;" +
                "-fx-border-radius: 8;" +
                "-fx-border-width: 1;" +
                "-fx-cursor: hand;"
            );
        } else {
            reportBrowseBtn.setStyle(
                "-fx-background-color: #F3F4F6;" +
                "-fx-text-fill: #9CA3AF;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E5E7EB;" +
                "-fx-border-radius: 8;" +
                "-fx-border-width: 1;" +
                "-fx-cursor: default;"
            );
        }
    }

    private VBox buildDropdownColumn(String label, ComboBox<String> box) {
        Label lbl = new Label(label);
        lbl.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        lbl.setStyle("-fx-text-fill: #6B7280;");

        box.setPrefHeight(36);
        if (box.getPrefWidth() == 0) box.setPrefWidth(220);
        box.setPromptText("Select...");
        box.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #D1D5DB;" +
            "-fx-border-radius: 8;" +
            "-fx-border-width: 1;" +
            "-fx-font-size: 13;" +
            "-fx-cursor: hand;"
        );

        VBox column = new VBox(4, lbl, box);
        column.setAlignment(Pos.CENTER_LEFT);
        return column;
    }

    private void refreshNlibDropdown() {
        nlibBox.getItems().clear();
        blockBox.getItems().clear();
        nlibBox.getItems().addAll(findAllNlibs(workingDir));
    }

    private List<String> findAllNlibs(String parentPath) {
        List<String> result = new ArrayList<>();
        if (parentPath == null || parentPath.isEmpty()) return result;

        File parent = new File(parentPath);
        if (!parent.exists() || !parent.isDirectory()) return result;

        searchNlibRecursive(parent, result);
        Collections.sort(result);
        return result;
    }

    private void searchNlibRecursive(File dir, List<String> result) {
        File[] children = dir.listFiles(File::isDirectory);
        if (children == null) return;

        for (File child : children) {
            if (child.getName().endsWith(".nlib")) {
                result.add(child.getAbsolutePath());
            } else {
                searchNlibRecursive(child, result);
            }
        }
    }

    private List<String> listSubFolders(String parentPath) {
        List<String> result = new ArrayList<>();
        if (parentPath == null || parentPath.isEmpty()) return result;

        File parent = new File(parentPath);
        if (!parent.exists() || !parent.isDirectory()) return result;

        File[] children = parent.listFiles(File::isDirectory);
        if (children == null) return result;

        for (File child : children) {
            result.add(child.getName());
        }
        Collections.sort(result);
        return result;
    }

    // ═══════════════════════════════════════════════════════════════
    //  TERMINAL
    // ═══════════════════════════════════════════════════════════════
    private VBox buildTerminal() {
        VBox wrapper = new VBox();
        wrapper.setPadding(new Insets(0, 16, 16, 16));
        VBox.setVgrow(wrapper, Priority.ALWAYS);

        VBox terminal = new VBox(0);
        terminal.setStyle(
            "-fx-background-color: #0D1117;" +
            "-fx-background-radius: 10;"
        );
        VBox.setVgrow(terminal, Priority.ALWAYS);

        HBox titleBar = new HBox(8);
        titleBar.setAlignment(Pos.CENTER_LEFT);
        titleBar.setPadding(new Insets(10, 16, 10, 16));
        titleBar.setStyle(
            "-fx-background-color: #161B22;" +
            "-fx-background-radius: 10 10 0 0;"
        );

        Label dotRed    = makeDot("#FF5F57");
        Label dotYellow = makeDot("#FEBC2E");
        Label dotGreen  = makeDot("#28C840");
        HBox dots = new HBox(6, dotRed, dotYellow, dotGreen);

        Label termTitle = new Label("pnr-debug — " + workingDir);
        termTitle.setFont(Font.font("Consolas", 12));
        termTitle.setStyle("-fx-text-fill: #8B949E;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        lineCountLabel = new Label("0 lines");
        lineCountLabel.setFont(Font.font("Consolas", 12));
        lineCountLabel.setStyle("-fx-text-fill: #8B949E;");

        titleBar.getChildren().addAll(dots, termTitle, spacer, lineCountLabel);

        terminalArea = new TextArea();
        terminalArea.setEditable(true);
        terminalArea.setWrapText(false);
        terminalArea.setFont(Font.font("Courier New", 13));
        terminalArea.setStyle(
            "-fx-control-inner-background: #0D1117;" +
            "-fx-text-fill: #39D353;" +
            "-fx-background-color: #0D1117;" +
            "-fx-border-color: transparent;" +
            "-fx-background-radius: 0 0 10 10;"
        );
        VBox.setVgrow(terminalArea, Priority.ALWAYS);

        terminalArea.setText(
            "$ pnr-debug ready.\n" +
            "  Browse to working dir, select NLib / Block, then press Run to launch ICC2.\n"
        );
        inputStartPos = terminalArea.getText().length();

        terminalArea.addEventFilter(KeyEvent.KEY_PRESSED, this::handleTerminalKeyPress);

        terminal.getChildren().addAll(titleBar, terminalArea);
        wrapper.getChildren().add(terminal);
        return wrapper;
    }

    private void handleTerminalKeyPress(KeyEvent event) {
        if (isBusy) {
            if (event.getCode() != KeyCode.UP && event.getCode() != KeyCode.DOWN
                && event.getCode() != KeyCode.PAGE_UP && event.getCode() != KeyCode.PAGE_DOWN) {
                event.consume();
            }
            return;
        }

        int caret = terminalArea.getCaretPosition();

        if (event.getCode() == KeyCode.ENTER) {
            event.consume();
            String fullText = terminalArea.getText();
            String typedCommand = fullText.substring(inputStartPos).trim();
            terminalArea.appendText("\n");
            if (!typedCommand.isEmpty()) {
                ToolLauncher.sendCommand(typedCommand);
            }
            inputStartPos = terminalArea.getText().length();
            return;
        }

        if (caret < inputStartPos &&
            (event.getCode() == KeyCode.BACK_SPACE || event.getCode() == KeyCode.DELETE)) {
            event.consume();
        }
    }

    private Label makeDot(String color) {
        Label dot = new Label("●");
        dot.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 11;");
        return dot;
    }

    // ═══════════════════════════════════════════════════════════════
    //  STATUS BAR
    // ═══════════════════════════════════════════════════════════════
    private HBox buildStatusBar() {
        HBox bar = new HBox(20);
        bar.setPadding(new Insets(8, 28, 8, 28));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle(
            "-fx-background-color: white;" +
            "-fx-border-color: #E5E7EB;" +
            "-fx-border-width: 1 0 0 0;"
        );

        Label dot = new Label("●");
        dot.setStyle("-fx-text-fill: #9CA3AF; -fx-font-size: 10;");

        Label idle = new Label("ICC2: Idle");
        idle.setFont(Font.font("Arial", 12));
        idle.setStyle("-fx-text-fill: #6B7280;");

        Label sep2 = new Label("|");
        sep2.setStyle("-fx-text-fill: #D1D5DB;");

        cwdBarLabel = new Label("dir: " + workingDir);
        cwdBarLabel.setFont(Font.font("Consolas", 12));
        cwdBarLabel.setStyle("-fx-text-fill: #6B7280;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        clockLabel = new Label("00:00:00");
        clockLabel.setFont(Font.font("Arial", 12));
        clockLabel.setStyle("-fx-text-fill: #6B7280;");

        bar.getChildren().addAll(dot, idle, sep2, cwdBarLabel, spacer, clockLabel);
        return bar;
    }

    // ═══════════════════════════════════════════════════════════════
    //  CLOCK
    // ═══════════════════════════════════════════════════════════════
    private void startClock() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm:ss");
        Timeline clock = new Timeline(
            new KeyFrame(Duration.seconds(1), e ->
                clockLabel.setText(LocalTime.now().format(fmt))
            )
        );
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();
        clockLabel.setText(LocalTime.now().format(fmt));
    }

    // ═══════════════════════════════════════════════════════════════
    //  TERMINAL SESSION
    // ═══════════════════════════════════════════════════════════════
    private void startTerminalSession() {
        ToolLauncher.startSession(
            workingDir,
            chunk -> appendOutput(chunk),
            busy -> setBusy(busy),
            () -> {
                appendOutput("\n[Session closed]\n");
                statusBarLabel.setText("Idle");
                setBusy(false);
            }
        );
    }

    // ═══════════════════════════════════════════════════════════════
    //  ACTIONS
    // ═══════════════════════════════════════════════════════════════
    private void handleRunStop() {
        if (isRunning) {
            handleStop();
        } else {
            handleRun();
        }
    }

    private void handleRun() {
        String nlibPath = nlibBox.getValue();
        String block    = blockBox.getValue();

        if (nlibPath == null || block == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Thiếu lựa chọn");
            alert.setHeaderText(null);
            alert.setContentText(
                "Vui lòng chọn đủ NLib và Block trước khi Run.\n" +
                "Nếu chọn sai, ICC2 vẫn mở lên nhưng không load được database."
            );
            alert.showAndWait();
            return;
        }

        isRunning = true;
        updateRunBtn();
        statusBarLabel.setText("Running...");

        if (!ToolLauncher.isSessionAlive()) {
            startTerminalSession();
        }

        String currentLib = nlibPath;
        String nlibName   = new File(nlibPath).getName();
        String step       = new File(nlibPath).getParentFile().getName();

        // ── Ghép đường dẫn report ────────────────────────────────────
        // Công thức: workingDir/reports/step/step.max.timing.rpt
        // workingDir = thư mục lớn người dùng Browse chọn
        // step       = tên thư mục cha của .nlib
        boolean generateReport  = generateReportCheck.isSelected();
        String  viewReportPath  = selectedReportPath; // null nếu chưa chọn

        // Đường dẫn report sẽ được gen ra (dùng để ghi vào file Tcl)
        String reportPath = null;
        if (generateReport) {
            reportPath = workingDir
                + File.separator + "reports"
                + File.separator + step
                + File.separator + step + ".max.timing.rpt";
        }

        // ── Log thông tin ─────────────────────────────────────────────
        appendOutput(String.format(
            "$ NLib: %s | Block: %s\n" +
            "  step        = %s\n" +
            "  current_lib = %s\n",
            nlibName, block, step, currentLib
        ));

        if (generateReport) {
            appendOutput("  report      = Generate → " + reportPath + "\n");
        } else if (viewReportPath != null) {
            appendOutput("  report      = View → " + viewReportPath + "\n");
        } else {
            appendOutput("  report      = None\n");
        }

        ToolLauncher.openIcc2WithDesign(
            step,
            currentLib,
            block,
            reportPath,       // đường dẫn report sẽ gen (null nếu không gen)
            generateReport,   // true = gen report
            viewReportPath,   // đường dẫn file .rpt có sẵn để xem (null nếu không xem)
            log -> appendOutput(log),
            () -> { /* onDone */ },
            err -> {
                isRunning = false;
                updateRunBtn();
                appendOutput("ERROR: " + err + "\n");
                statusBarLabel.setText("Error");
            }
        );
    }

    private void updateRunBtn() {
        runBtn.setText(isRunning ? "■  Stop" : "▶  Run");
        String accent = "#C62828";
        String hover  = "#B71C1C";
        String base =
            "-fx-background-color: " + accent + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: " + accent + ";" +
            "-fx-border-radius: 8;" +
            "-fx-border-width: 1;" +
            "-fx-cursor: hand;";
        String hoverStyle =
            "-fx-background-color: " + hover + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: " + hover + ";" +
            "-fx-border-radius: 8;" +
            "-fx-border-width: 1;" +
            "-fx-cursor: hand;";
        runBtn.setStyle(base);
        runBtn.setOnMouseEntered(e -> runBtn.setStyle(hoverStyle));
        runBtn.setOnMouseExited(e  -> runBtn.setStyle(base));
    }

    private void handleClear() {
        terminalArea.setText(
            "$ pnr-debug ready.\n" +
            "  Browse to working dir, select NLib / Block, then press Run to launch ICC2.\n"
        );
        inputStartPos = terminalArea.getText().length();
        lineCount = 0;
        lineCountLabel.setText("0 lines");

        // Reset report section về mặc định (cả 2 available)
        generateReportCheck.setSelected(false);
        generateReportCheck.setDisable(false);
        generateReportCheck.setStyle("-fx-text-fill: #374151;");
        selectedReportPath = null;
        reportPathField.setText("");
        reportPathField.setPromptText("Select .rpt file to view...");
        setReportBrowseEnabled(true);
    }

    private void handleStop() {
        ToolLauncher.stopSession();
        isRunning = false;
        updateRunBtn();
        appendOutput("\n$ Session stopped by user.\n");
        statusBarLabel.setText("Idle");
        startTerminalSession();
    }

    private void handleRefresh() {
        refreshNlibDropdown();
        ToolLauncher.sendCommand("echo Refreshed.");
    }

    // ═══════════════════════════════════════════════════════════════
    //  HELPERS
    // ═══════════════════════════════════════════════════════════════
    private void appendOutput(String chunk) {
        terminalArea.appendText(chunk);
        terminalArea.setScrollTop(Double.MAX_VALUE);
        inputStartPos = terminalArea.getText().length();

        for (char c : chunk.toCharArray()) {
            if (c == '\n') lineCount++;
        }
        lineCountLabel.setText(lineCount + " lines");
    }

    private void setBusy(boolean busy) {
        if (busy == isBusy) return;
        isBusy = busy;

        if (busy) {
            statusBarLabel.setText("Running...");
            terminalArea.setStyle(
                "-fx-control-inner-background: #0D1117;" +
                "-fx-text-fill: #6B7280;" +
                "-fx-background-color: #0D1117;" +
                "-fx-border-color: transparent;" +
                "-fx-background-radius: 0 0 10 10;" +
                "-fx-display-caret: false;"
            );
        } else {
            statusBarLabel.setText(isRunning ? "Running..." : "Idle");
            terminalArea.setStyle(
                "-fx-control-inner-background: #0D1117;" +
                "-fx-text-fill: #39D353;" +
                "-fx-background-color: #0D1117;" +
                "-fx-border-color: transparent;" +
                "-fx-background-radius: 0 0 10 10;" +
                "-fx-display-caret: true;"
            );
            terminalArea.requestFocus();
            terminalArea.positionCaret(terminalArea.getText().length());
        }
    }
}