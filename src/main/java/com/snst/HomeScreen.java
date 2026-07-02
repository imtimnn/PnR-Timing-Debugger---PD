/**
 * Màn hình Home — PnR Timing Debugger
 *
 * @since   12.1.0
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

    private CheckBox         generateReportCheck;
    private TextField        reportPathField;
    private Button           reportBrowseBtn;
    private String           selectedReportPath = null;
    private Label            statusDot;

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
            buildReportBar(),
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

        // Thay spacer đơn bằng spacer đôi + title giữa
        Region spacerLeft = new Region();
        HBox.setHgrow(spacerLeft, Priority.ALWAYS);

        Label appTitle = new Label("PNR TIMING DEBUGGER");
        appTitle.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        appTitle.setStyle("-fx-text-fill: white; -fx-letter-spacing: 2;");

        Region spacerRight = new Region();
        HBox.setHgrow(spacerRight, Priority.ALWAYS);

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

        header.getChildren().addAll(logo, spacerLeft, appTitle, spacerRight, logoutBtn);
        return header;
    }

    // ═══════════════════════════════════════════════════════════════
    //  TOOLBAR — [SỬA] Thêm return bar, bỏ comment thừa
    // ═══════════════════════════════════════════════════════════════
    private HBox buildToolbar() {
        HBox bar = new HBox(14);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(16, 28, 16, 28));
        bar.setStyle("-fx-background-color: #F5F6F8;");

        runBtn            = buildBtn("▶  Run",     "#C62828", "#B71C1C", true);
        Button clearBtn   = buildBtn("  Clear",    "#FFFFFF", "#F3F4F6", false);
        Button refreshBtn = buildBtn("↻  Refresh", "#FFFFFF", "#F3F4F6", false);

        runBtn.setOnAction(e     -> handleRunStop());
        clearBtn.setOnAction(e   -> handleClear());
        refreshBtn.setOnAction(e -> handleRefresh());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        statusDot = new Label("●");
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

        bar.getChildren().addAll(runBtn, clearBtn, refreshBtn, spacer, statusBadge);
        return bar; // ← [SỬA] Thêm return bar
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

        // Label folderIcon = new Label("📁");
        // folderIcon.setStyle("-fx-text-fill: #C62828; -fx-font-size: 13;");

        Label workingDirTitleLabel = new Label("WORKING DIR");
        workingDirTitleLabel.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        workingDirTitleLabel.setStyle("-fx-text-fill: #6B7280;");

        HBox labelGroup = new HBox(6, workingDirTitleLabel);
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

        Button browseBtn = new Button("Browse...");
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
        chooser.setTitle("Select working directory");
        File initial = new File(workingDir);
        if (initial.exists()) chooser.setInitialDirectory(initial);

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
    //  DESIGN SELECTOR BAR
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
    //  REPORT BAR
    // ═══════════════════════════════════════════════════════════════
    private HBox buildReportBar() {
        HBox bar = new HBox(20);
        bar.setPadding(new Insets(0, 28, 16, 28));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle("-fx-background-color: #F5F6F8;");

        // ── Checkbox Generate Timing Report ──────────────────────────
        generateReportCheck = new CheckBox("Generate Timing Report");
        generateReportCheck.setFont(Font.font("Arial", FontWeight.SEMI_BOLD, 13));
        generateReportCheck.setStyle("-fx-text-fill: #374151;");
        generateReportCheck.selectedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) {
                setReportBrowseEnabled(false);
                selectedReportPath = null;
                reportPathField.setText("");
                reportPathField.setPromptText("Disabled — using generated report");
            } else {
                setReportBrowseEnabled(true);
                reportPathField.setPromptText("Select .rpt file to view...");
            }
        });

        // ── Separator ─────────────────────────────────────────────────
        Label sep = new Label("|");
        sep.setStyle("-fx-text-fill: #D1D5DB; -fx-font-size: 16;");

        // ── VIEW REPORT label ─────────────────────────────────────────
        // Label reportIcon = new Label("📄");
        // reportIcon.setStyle("-fx-font-size: 13;");

        Label reportLabel = new Label("VIEW REPORT");
        reportLabel.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        reportLabel.setStyle("-fx-text-fill: #6B7280;");

        HBox labelGroup = new HBox(6, reportLabel);
        labelGroup.setAlignment(Pos.CENTER_LEFT);

        // ── Report path field ─────────────────────────────────────────
        reportPathField = new TextField();
        reportPathField.setEditable(false);
        reportPathField.setPromptText("Select .rpt file to view...");
        reportPathField.setPrefHeight(32);
        reportPathField.setPrefWidth(320);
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

        // ── Browse button ─────────────────────────────────────────────
        reportBrowseBtn = new Button("Browse...");
        reportBrowseBtn.setFont(Font.font("Arial", FontWeight.SEMI_BOLD, 12));
        reportBrowseBtn.setPrefHeight(32);
        reportBrowseBtn.setPadding(new Insets(0, 14, 0, 14));
        reportBrowseBtn.setStyle(
            "-fx-background-color: white;" +
            "-fx-text-fill: #374151;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #D1D5DB;" +
            "-fx-border-radius: 8;" +
            "-fx-border-width: 1;" +
            "-fx-cursor: hand;"
        );
        reportBrowseBtn.setOnAction(e -> handleReportBrowse(reportBrowseBtn));

        bar.getChildren().addAll(
            generateReportCheck,
            sep,
            labelGroup,
            reportPathField,
            reportBrowseBtn
        );
        return bar;
    }

    private void handleReportBrowse(Button source) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select report file (.rpt)");
        chooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Report files", "*.rpt"),
            new FileChooser.ExtensionFilter("All files", "*.*")
        );
        File initialDir = new File(workingDir);
        if (initialDir.exists()) chooser.setInitialDirectory(initialDir);

        File selected = chooser.showOpenDialog(source.getScene().getWindow());
        if (selected != null) {
            selectedReportPath = selected.getAbsolutePath();
            reportPathField.setText(selectedReportPath);
            generateReportCheck.setSelected(false);
            generateReportCheck.setDisable(true);
            generateReportCheck.setStyle("-fx-text-fill: #9CA3AF;");
        }
    }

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
        for (File child : children) result.add(child.getName());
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
        terminal.setStyle("-fx-background-color: #0D1117; -fx-background-radius: 10;");
        VBox.setVgrow(terminal, Priority.ALWAYS);

        HBox titleBar = new HBox(8);
        titleBar.setAlignment(Pos.CENTER_LEFT);
        titleBar.setPadding(new Insets(10, 16, 10, 16));
        titleBar.setStyle("-fx-background-color: #161B22; -fx-background-radius: 10 10 0 0;");

        Label termTitle = new Label("pnr-debug — " + workingDir);
        termTitle.setFont(Font.font("Consolas", 12));
        termTitle.setStyle("-fx-text-fill: #8B949E;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        lineCountLabel = new Label("0 lines");
        lineCountLabel.setFont(Font.font("Consolas", 12));
        lineCountLabel.setStyle("-fx-text-fill: #8B949E;");

        titleBar.getChildren().addAll(termTitle, spacer, lineCountLabel);

        terminalArea = new TextArea();
        terminalArea.setEditable(true);
        terminalArea.setWrapText(false);
        terminalArea.setFont(Font.font("DejaVu Sans Mono", 14));
        terminalArea.setStyle(
            "-fx-control-inner-background: #0D1117;" +
            "-fx-text-fill: #ffffff;" +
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
            String typedCommand = terminalArea.getText().substring(inputStartPos).trim();
            terminalArea.appendText("\n");
            if (!typedCommand.isEmpty()) ToolLauncher.sendCommand(typedCommand);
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
        bar.setStyle("-fx-background-color: white; -fx-border-color: #E5E7EB; -fx-border-width: 1 0 0 0;");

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
            new KeyFrame(Duration.seconds(1), e -> clockLabel.setText(LocalTime.now().format(fmt)))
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
                updateStatusBadge(false);
                setBusy(false);
            }
        );
    }

    // ═══════════════════════════════════════════════════════════════
    //  ACTIONS
    // ═══════════════════════════════════════════════════════════════
    private void handleRunStop() {
        if (isRunning) handleStop();
        else handleRun();
    }

    private void handleRun() {
        String nlibPath = nlibBox.getValue();
        String block    = blockBox.getValue();

        if (nlibPath == null || block == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Missing Selection");
            alert.setHeaderText(null);
            alert.setContentText(
                "Please select both NLib and Block before running.\n" +
                "If selected incorrectly, ICC2 will still open but won't load the database."
            );
            alert.showAndWait();
            return;
        }

        isRunning = true;
        updateRunBtn();
        statusBarLabel.setText("Running...");

        if (!ToolLauncher.isSessionAlive()) startTerminalSession();

        String currentLib   = nlibPath;
        String nlibFileName = new File(nlibPath).getName();

        // step = tên file .nlib bỏ đuôi ".nlib"
        String step = nlibFileName.endsWith(".nlib")
            ? nlibFileName.substring(0, nlibFileName.length() - 5)
            : nlibFileName;

        boolean generateReport = generateReportCheck.isSelected();

        String reportPath = null;
        if (generateReport) {
            reportPath = workingDir
                + File.separator + "reports"
                + File.separator + step
                + File.separator + step + ".max.timing.rpt";
        }

        appendOutput(String.format(
            "$ NLib: %s | Block: %s\n" +
            "  step        = %s\n" +
            "  current_lib = %s\n",
            nlibFileName, block, step, currentLib
        ));

        if (generateReport) {
            appendOutput("  report      = Generate → " + reportPath + "\n");
        } else {
            appendOutput("  report      = None (click Report button to view existing .rpt file)\n");
        }

        ToolLauncher.openIcc2WithDesign(
            step,
            currentLib,
            block,
            reportPath,
            generateReport,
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

    // ═══════════════════════════════════════════════════════════════
    //  XEM REPORT — [SỬA] Fix step lấy đúng từ tên file .nlib
    // ═══════════════════════════════════════════════════════════════
    private void handleViewReport() {
        String reportPath = null;

        if (selectedReportPath != null) {
            reportPath = selectedReportPath;

        } else if (generateReportCheck.isSelected()) {
            String nlibPath = nlibBox.getValue();
            if (nlibPath == null) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Missing Selection");
                alert.setHeaderText(null);
                alert.setContentText("Please select an NLib to determine the report path.");
                alert.showAndWait();
                return;
            }
            // [SỬA] Lấy step từ tên file .nlib bỏ đuôi — giống handleRun()
            String nlibFileName = new File(nlibPath).getName();
            String step = nlibFileName.endsWith(".nlib")
                ? nlibFileName.substring(0, nlibFileName.length() - 5)
                : nlibFileName;

            reportPath = workingDir
                + File.separator + "reports"
                + File.separator + step
                + File.separator + step + ".max.timing.rpt";

        } else {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("No Report Selected");
            alert.setHeaderText(null);
            alert.setContentText(
                "Please:\n" +
                "• Check 'Generate Timing Report' to view the generated report, or\n" +
                "• Browse to select a .rpt file to view."
            );
            alert.showAndWait();
            return;
        }

        appendOutput("\n$ Viewing report: " + reportPath + "\n");
        if (!ToolLauncher.isSessionAlive()) startTerminalSession();
        ToolLauncher.catReportFile(reportPath);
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

        generateReportCheck.setSelected(false);
        generateReportCheck.setDisable(false);
        generateReportCheck.setStyle("-fx-text-fill: #374151;");
        selectedReportPath = null;
        reportPathField.setText("");
        reportPathField.setPromptText("Select .rpt file to view...");
        setReportBrowseEnabled(true);
    }

    private void handleStop() {
        appendOutput("\n$ Stopping session...\n");
        runBtn.setDisable(true); // khoá nút trong lúc đang dừng

        Thread stopThread = new Thread(() -> {
            ToolLauncher.stopSession();
            javafx.application.Platform.runLater(() -> {
                isRunning = false;
                updateRunBtn();
                runBtn.setDisable(false);
                updateStatusBadge(false);
                appendOutput("$ Session stopped.\n");
                startTerminalSession();
            });
        });
        stopThread.setDaemon(true);
        stopThread.start();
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
                "-fx-text-fill: #ffffff;" +
                "-fx-background-color: #0D1117;" +
                "-fx-border-color: transparent;" +
                "-fx-background-radius: 0 0 10 10;" +
                "-fx-display-caret: true;"
            );
            terminalArea.requestFocus();
            terminalArea.positionCaret(terminalArea.getText().length());
        }
    }
    private void updateStatusBadge(boolean running) {
        if (running) {
            statusDot.setStyle("-fx-text-fill: #C62828; -fx-font-size: 10;");
            statusBarLabel.setText("Running...");
            updateStatusBadge(true);
            statusBarLabel.setStyle("-fx-text-fill: #030303;");
        } else {
            statusDot.setStyle("-fx-text-fill: #22C55E; -fx-font-size: 10;");
            statusBarLabel.setText("Idle");
            statusBarLabel.setStyle("-fx-text-fill: #374151;");
        }
    }


}