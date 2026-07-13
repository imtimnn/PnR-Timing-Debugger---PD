/**
 * Màn hình Home — PD QuickTime Analysis
 *
 * @since   13.0.0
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
    private Label            termTitle;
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
    // [REVERT] cursorPos giờ đóng vai trò y hệt "inputStartPos" bản gốc
    // — điểm bắt đầu dòng đang gõ dở, chưa gửi. Bỏ hẳn "promptEndPos"
    // (không cần trong mô hình đơn giản, gộp cả dòng mới gửi 1 lần).
    private int              cursorPos = 0;

    private ComboBox<String> nlibBox;
    private ComboBox<String> blockBox;

    private CheckBox         generateReportCheck;
    private TextField        reportPathField;
    private Button           reportBrowseBtn;
    private String           selectedReportPath = null;
    private Label            statusDot;

    public void show(Stage stage) {
        stage.setTitle("PD QuickTime Analysis - SNST VIETNAM");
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

        // [MỚI] Tự động đưa focus bàn phím vào terminal ngay khi mở màn
        // hình — nếu không, JavaFX có thể tự gán focus vào 1 ô khác
        // (ví dụ ô Working Directory), làm gõ phím không có tác dụng gì
        // trên terminal cho tới khi bạn tự tay click vào đó trước.
        // Dùng Platform.runLater() để đảm bảo chạy SAU khi Scene đã
        // thực sự dựng xong và hiển thị — gọi requestFocus() quá sớm
        // (trước khi Node được gắn vào 1 Window đang show) sẽ không ăn.
        javafx.application.Platform.runLater(() -> terminalArea.requestFocus());
    }

    // ═══════════════════════════════════════════════════════════════
    //  ROOT — [SỬA] Bỏ toolbar full-width phía trên. Giờ chỉ còn Header
    //  + SplitArea (Sidebar trái / Terminal phải). Nút Run chuyển
    //  xuống cuối Sidebar, Clear/Refresh chuyển lên header Terminal
    //  (theo đúng bố cục tham khảo bạn gửi).
    // ═══════════════════════════════════════════════════════════════
    private BorderPane buildRoot() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #F5F6F8;");
        root.setTop(buildHeader());

        VBox center = new VBox(0);
        center.getChildren().addAll(
            buildSplitArea()
        );
        VBox.setVgrow(center, Priority.ALWAYS);

        root.setCenter(center);
        root.setBottom(buildStatusBar());
        return root;
    }

    // ═══════════════════════════════════════════════════════════════
    //  SPLIT AREA — [MỚI] HBox chia 2 cột: Sidebar trái (cố định
    //  340px) + Terminal phải (co giãn hết phần còn lại)
    // ═══════════════════════════════════════════════════════════════
    private HBox buildSplitArea() {
        HBox split = new HBox(0);
        VBox.setVgrow(split, Priority.ALWAYS);

        VBox sidebar = buildSidebar();

        VBox terminalWrapper = buildTerminal();
        HBox.setHgrow(terminalWrapper, Priority.ALWAYS);

        split.getChildren().addAll(sidebar, terminalWrapper);
        return split;
    }

    // ═══════════════════════════════════════════════════════════════
    //  SIDEBAR — [MỚI] Cột trái cố định, gộp Working Dir + NLIB/BLOCK
    //  + Report thành các khối xếp dọc (trước đây là 3 hàng ngang
    //  riêng biệt: buildWorkingDirBar / buildDesignSelectorBar /
    //  buildReportBar). Logic bên trong giữ nguyên 100%, chỉ đổi
    //  hướng layout từ ngang (HBox) sang dọc (VBox) cho vừa cột hẹp.
    // ═══════════════════════════════════════════════════════════════
    private VBox buildSidebar() {
        VBox sidebar = new VBox(24);
        sidebar.setPrefWidth(340);
        sidebar.setMinWidth(340);
        sidebar.setMaxWidth(340);
        sidebar.setPadding(new Insets(20, 20, 20, 28));
        sidebar.setStyle(
            "-fx-background-color: #FFFFFF;" +
            "-fx-border-color: #E5E7EB;" +
            "-fx-border-width: 0 1 0 0;"
        );

        // [MỚI] Spacer co giãn để đẩy khối Run xuống tận đáy sidebar
        Region pushDown = new Region();
        VBox.setVgrow(pushDown, Priority.ALWAYS);

        sidebar.getChildren().addAll(
            buildSidebarWorkingDir(),
            buildSidebarDesignSelector(),
            buildSidebarReportSection(),
            pushDown,
            buildSidebarRunSection()
        );
        return sidebar;
    }

    // ═══════════════════════════════════════════════════════════════
    //  RUN SECTION — [SỬA] Chỉ còn nút Run. Bỏ dòng trạng thái nhỏ
    //  bên dưới — status giờ hiển thị duy nhất ở footer (buildStatusBar),
    //  tránh lặp 2 chỗ cùng hiện trạng thái.
    // ═══════════════════════════════════════════════════════════════
    private VBox buildSidebarRunSection() {
        VBox box = new VBox(10);

        runBtn = new Button("▶  Run");
        runBtn.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        runBtn.setPrefHeight(46);
        runBtn.setMaxWidth(Double.MAX_VALUE);
        runBtn.setOnAction(e -> handleRunStop());
        updateRunBtn();

        box.getChildren().addAll(runBtn);
        return box;
    }

    private Label buildSidebarSectionTitle(String text) {
        Label lbl = new Label(text);
        lbl.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        lbl.setStyle("-fx-text-fill: #6B7280;");
        return lbl;
    }

    // ── WORKING DIR (dọc) ──────────────────────────────────────────
    private VBox buildSidebarWorkingDir() {
        VBox box = new VBox(8);

        Label title = buildSidebarSectionTitle("WORKING DIR");

        workingDirField = new TextField(workingDir);
        workingDirField.setEditable(false);
        workingDirField.setPrefHeight(40);
        workingDirField.setFont(Font.font("Consolas", 12));
        workingDirField.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #D1D5DB;" +
            "-fx-border-radius: 8;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 0 12 0 12;" +
            "-fx-text-fill: #1A1A1A;"
        );
        workingDirField.setMaxWidth(Double.MAX_VALUE);

        Button browseBtn = new Button("Browse...");
        browseBtn.setFont(Font.font("Arial", FontWeight.SEMI_BOLD, 13));
        browseBtn.setPrefHeight(38);
        browseBtn.setMaxWidth(Double.MAX_VALUE);
        String browseBase  = "-fx-background-color: #EDEEF1; -fx-text-fill: #374151; -fx-background-radius: 8; -fx-border-color: #D1D5DB; -fx-border-radius: 8; -fx-border-width: 1; -fx-cursor: hand;";
        String browseHover = "-fx-background-color: #E2E4E8; -fx-text-fill: #374151; -fx-background-radius: 8; -fx-border-color: #C7CACF; -fx-border-radius: 8; -fx-border-width: 1; -fx-cursor: hand;";
        browseBtn.setStyle(browseBase);
        browseBtn.setOnMouseEntered(e -> browseBtn.setStyle(browseHover));
        browseBtn.setOnMouseExited(e  -> browseBtn.setStyle(browseBase));
        browseBtn.setOnAction(e -> handleBrowse(browseBtn));

        box.getChildren().addAll(title, workingDirField, browseBtn);
        return box;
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
            termTitle.setText("pd-quicktime — " + workingDir);
            ToolLauncher.changeDirectory(workingDir);
            refreshNlibDropdown();
        }
    }

    // ── NLIB / BLOCK (dọc, xếp chồng thay vì cạnh nhau) ─────────────
    private VBox buildSidebarDesignSelector() {
        VBox box = new VBox(16);

        nlibBox  = new ComboBox<>();
        blockBox = new ComboBox<>();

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
        box.getChildren().addAll(nlibCol, blockCol);
        return box;
    }

    private VBox buildDropdownColumn(String label, ComboBox<String> box) {
        Label lbl = buildSidebarSectionTitle(label);

        box.setPrefHeight(38);
        box.setMaxWidth(Double.MAX_VALUE);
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

        VBox column = new VBox(8, lbl, box);
        return column;
    }

    // ── REPORT (dọc, checkbox trên cùng rồi tới ô path + browse) ────
    private VBox buildSidebarReportSection() {
        VBox box = new VBox(10);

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

        Separator sep = new Separator();

        Label reportLabel = buildSidebarSectionTitle("VIEW REPORT");

        reportPathField = new TextField();
        reportPathField.setEditable(false);
        reportPathField.setPromptText("Select .rpt file to view...");
        reportPathField.setPrefHeight(38);
        reportPathField.setMaxWidth(Double.MAX_VALUE);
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

        reportBrowseBtn = new Button("Browse...");
        reportBrowseBtn.setFont(Font.font("Arial", FontWeight.SEMI_BOLD, 12));
        reportBrowseBtn.setPrefHeight(36);
        reportBrowseBtn.setMaxWidth(Double.MAX_VALUE);
        reportBrowseBtn.setStyle(
            "-fx-background-color: #EDEEF1;" +
            "-fx-text-fill: #374151;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #D1D5DB;" +
            "-fx-border-radius: 8;" +
            "-fx-border-width: 1;" +
            "-fx-cursor: hand;"
        );
        reportBrowseBtn.setOnAction(e -> handleReportBrowse(reportBrowseBtn));

        box.getChildren().addAll(
            generateReportCheck,
            sep,
            reportLabel,
            reportPathField,
            reportBrowseBtn
        );
        return box;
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
                "-fx-background-color: #EDEEF1;" +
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
    //  HEADER (giữ nguyên logic cũ)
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

        Region spacerLeft = new Region();
        HBox.setHgrow(spacerLeft, Priority.ALWAYS);

        Label appTitle = new Label("PD QUICKTIME ANALYSIS");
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
    //  TERMINAL — [SỬA] Giờ nằm bên PHẢI (trong buildSplitArea),
    //  không còn full width phía dưới các bar như trước. Logic bên
    //  trong giữ nguyên 100%.
    // ═══════════════════════════════════════════════════════════════
    // ═══════════════════════════════════════════════════════════════
    //  TERM HEADER BUTTON — [MỚI] Nút nhỏ, nhẹ, dùng cho Clear/Refresh
    //  trên nền tối của header terminal (khác buildBtn — cái đó dùng
    //  cho nền sáng bên ngoài).
    // ═══════════════════════════════════════════════════════════════
    private Button buildTermHeaderBtn(String text) {
        Button btn = new Button(text);
        btn.setFont(Font.font("Arial", FontWeight.SEMI_BOLD, 11));
        String base  = "-fx-background-color: transparent; -fx-text-fill: #8B949E; -fx-cursor: hand; -fx-padding: 4 8 4 8;";
        String hover = "-fx-background-color: rgba(255,255,255,0.08); -fx-text-fill: #C9D1D9; -fx-cursor: hand; -fx-padding: 4 8 4 8; -fx-background-radius: 4;";
        btn.setStyle(base);
        btn.setOnMouseEntered(e -> btn.setStyle(hover));
        btn.setOnMouseExited(e  -> btn.setStyle(base));
        return btn;
    }

    private VBox buildTerminal() {
        VBox wrapper = new VBox();
        // [SỬA] Bỏ padding (trước là 20 quanh 4 cạnh) — cho terminal
        // tràn sát hết mép của cột bên phải, không còn khoảng cách nào
        wrapper.setPadding(Insets.EMPTY);
        VBox.setVgrow(wrapper, Priority.ALWAYS);

        VBox terminal = new VBox(0);
        // [SỬA] Khai báo rõ "0" thay vì bỏ trống — JavaFX có sẵn 1 chút
        // bo góc mặc định trong stylesheet gốc (Modena), khai báo rõ để
        // chắc chắn vuông 100%, không phụ thuộc mặc định.
        terminal.setStyle("-fx-background-color: #0F172B; -fx-background-radius: 0;");
        VBox.setVgrow(terminal, Priority.ALWAYS);

        HBox titleBar = new HBox(8);
        titleBar.setAlignment(Pos.CENTER_LEFT);
        titleBar.setPadding(new Insets(10, 16, 10, 16));
        titleBar.setStyle("-fx-background-color: #1D293D; -fx-background-radius: 0;");

        termTitle = new Label("pd-quicktime — " + workingDir);
        termTitle.setFont(Font.font("Consolas", 12));
        termTitle.setStyle("-fx-text-fill: #8B949E;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // [MỚI] Clear + Refresh chuyển vào đây (ít xài, để nhỏ gọn trên
        // header terminal thay vì chiếm chỗ ở toolbar chính như trước)
        Button clearBtn = buildTermHeaderBtn("Clear");
        clearBtn.setOnAction(e -> handleClear());

        Button refreshBtn = buildTermHeaderBtn("↻ Refresh");
        refreshBtn.setOnAction(e -> handleRefresh());

        lineCountLabel = new Label("0 lines");
        lineCountLabel.setFont(Font.font("Consolas", 12));
        lineCountLabel.setStyle("-fx-text-fill: #8B949E;");

        titleBar.getChildren().addAll(termTitle, spacer, clearBtn, refreshBtn, lineCountLabel);

        terminalArea = new TextArea();
        terminalArea.setEditable(true);
        terminalArea.setWrapText(false);
        terminalArea.setFont(Font.font("DejaVu Sans Mono", 14));
        terminalArea.setStyle(
            "-fx-control-inner-background: #0F172B;" +
            "-fx-text-fill: #ffffff;" +
            "-fx-background-color: #0F172B;" +
            "-fx-border-color: transparent;" +
            "-fx-background-radius: 0;"
            // [SỬA] Khai báo rõ 0 thay vì bỏ trống — chắc chắn vuông
        );
        VBox.setVgrow(terminalArea, Priority.ALWAYS);

        terminalArea.setText(
            "$ pd-quicktime ready.\n" +
            "  Browse to working dir, select NLib / Block, then press Run to launch ICC2.\n"
        );
        cursorPos = terminalArea.getText().length();

        // [REVERT] Quay lại đúng 1 filter KEY_PRESSED như bản gốc ổn
        // định — gộp cả dòng bạn gõ, chỉ gửi 1 lần khi Enter (qua
        // sendCommand(), đường đã chứng minh chạy đúng cho Run/Report).
        // Bỏ hẳn KEY_TYPED filter và toàn bộ cơ chế gửi từng phím sống.
        terminalArea.addEventFilter(KeyEvent.KEY_PRESSED, this::handleTerminalKeyPress);

        terminal.getChildren().addAll(titleBar, terminalArea);
        wrapper.getChildren().add(terminal);
        return wrapper;
    }

    // ═══════════════════════════════════════════════════════════════
    //  [REVERT] Quay lại đúng bản gốc ổn định — 1 hàm duy nhất, gộp cả
    //  dòng bạn gõ (TextArea tự vẽ chữ theo cơ chế mặc định của nó,
    //  không cần code tự vẽ/gửi từng phím nữa), chỉ gửi xuống bash
    //  ĐÚNG 1 LẦN khi Enter — qua sendCommand(), đường đã chứng minh
    //  chạy ổn định 100% (dùng chung với Run/Report).
    //
    //  Đánh đổi đã thống nhất: Tab-completion / mũi tên lịch sử lệnh
    //  / Ctrl+C ngắt lệnh KHÔNG còn hoạt động — đổi lấy sự ổn định.
    // ═══════════════════════════════════════════════════════════════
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
            String typedCommand = terminalArea.getText().substring(cursorPos).trim();

            // [SỬA] Windows (dev, chạy qua MSYS Git Bash) TỰ ĐỘNG echo
            // lại đúng dòng lệnh nó nhận được — nếu vẫn giữ chữ hiển thị
            // cục bộ (do TextArea tự vẽ lúc gõ) thì sẽ hiện 2 lần. Xoá nó
            // đi trước khi gửi, để bản echo từ MSYS là bản DUY NHẤT hiện
            // ra. Linux thật (prod) thì bash KHÔNG tự echo (không có PTY),
            // nên giữ nguyên cách cũ: tự xuống dòng, không xoá gì cả.
            if (AppConfig.isDevMode()) {
                terminalArea.deleteText(cursorPos, terminalArea.getText().length());
            } else {
                terminalArea.appendText("\n");
            }

            if (!typedCommand.isEmpty()) ToolLauncher.sendCommand(typedCommand);
            cursorPos = terminalArea.getText().length();
            return;
        }
        if (caret < cursorPos &&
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
    //  STATUS BAR (giữ nguyên logic cũ)
    // ═══════════════════════════════════════════════════════════════
    private HBox buildStatusBar() {
        HBox bar = new HBox(20);
        bar.setPadding(new Insets(8, 28, 8, 28));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle("-fx-background-color: white; -fx-border-color: #E5E7EB; -fx-border-width: 1 0 0 0;");

        // [SỬA] Dùng statusDot + statusBarLabel THẬT (field của class,
        // được cập nhật sống động bởi updateStatusBadge()/handleRun()...)
        // thay vì Label tĩnh "ICC2: Idle" cũ không bao giờ đổi.
        statusDot = new Label("●");
        statusDot.setStyle("-fx-text-fill: #9CA3AF; -fx-font-size: 10;");

        Label icc2Prefix = new Label("ICC2:");
        icc2Prefix.setFont(Font.font("Arial", 12));
        icc2Prefix.setStyle("-fx-text-fill: #6B7280;");

        statusBarLabel = new Label("Idle");
        statusBarLabel.setFont(Font.font("Arial", 12));
        statusBarLabel.setStyle("-fx-text-fill: #6B7280;");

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

        bar.getChildren().addAll(statusDot, icc2Prefix, statusBarLabel, sep2, cwdBarLabel, spacer, clockLabel);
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
            // [SỬA] Bỏ dùng "busy" đoán qua chữ để tô xám nữa — thay vào
            // đó setBusy() giờ được gọi TRỰC TIẾP ở handleRun()/handleStop()
            // (xem 2 hàm đó), dựa vào isRunning đáng tin cậy hơn nhiều.
            busy -> { /* không dùng nữa, xem giải thích ở trên */ },
            () -> {
                appendOutput("\n[Session closed]\n");
                statusBarLabel.setText("Idle");
                updateStatusBadge(false);
                setBusy(false);
            }
        );
    }

    // ═══════════════════════════════════════════════════════════════
    //  ACTIONS (giữ nguyên logic cũ)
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
        updateStatusBadge(true);
        setBusy(true); // [MỚI] Xám ngay khi bấm Run, không đợi đoán qua chữ nữa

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
                setBusy(false); // [MỚI] Hết xám khi lỗi
                appendOutput("ERROR: " + err + "\n");
                statusBarLabel.setText("Error");
            }
        );
    }

    // ═══════════════════════════════════════════════════════════════
    //  XEM REPORT (giữ nguyên logic cũ)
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
            "$ pd-quicktime ready.\n" +
            "  Browse to working dir, select NLib / Block, then press Run to launch ICC2.\n"
        );
        cursorPos = terminalArea.getText().length();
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
                setBusy(false); // [MỚI] Hết xám khi Stop xong
                appendOutput("$ Session stopped.\n");
                startTerminalSession();
            });
        });
        stopThread.setDaemon(true);
        stopThread.start();
    }

    // ═══════════════════════════════════════════════════════════════
    //  REFRESH (đã trả về logic bình thường, không còn dùng để chẩn
    //  đoán terminal nữa)
    // ═══════════════════════════════════════════════════════════════
    private void handleRefresh() {
        refreshNlibDropdown();
        ToolLauncher.sendCommand("echo Refreshed.");
    }

    // ═══════════════════════════════════════════════════════════════
    //  HELPERS
    // ═══════════════════════════════════════════════════════════════
    // [REVERT] Quay lại bản gốc đơn giản — chỉ nối chữ vào cuối, không
    // còn diễn giải \r/\b/promptEndPos gì nữa (toàn bộ logic đó chỉ
    // cần thiết cho mô hình gõ-từng-phím-sống đã bị bỏ). An toàn tuyệt
    // đối vì đây là cách gốc đã chạy ổn định xuyên suốt cho tới trước
    // khi thử nghiệm Tab/mũi tên.
    private void appendOutput(String chunk) {
        terminalArea.appendText(chunk);
        terminalArea.setScrollTop(Double.MAX_VALUE);
        cursorPos = terminalArea.getText().length();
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
            // [SỬA] Giữ chữ trắng "#ffffff" kể cả khi đang chạy (busy) —
            // trước đây "#6B7280" (xám) khó đọc theo đúng phản hồi của bạn.
            // Chỉ còn khác biệt duy nhất: "-fx-display-caret: false" (ẩn
            // con trỏ nhấp nháy khi đang bận, không liên quan tới màu chữ).
            terminalArea.setStyle(
                "-fx-control-inner-background: #0F172B;" +
                "-fx-text-fill: #ffffff;" +
                "-fx-background-color: #0F172B;" +
                "-fx-border-color: transparent;" +
                "-fx-background-radius: 0;" +
                "-fx-display-caret: false;"
            );
        } else {
            statusBarLabel.setText(isRunning ? "Running..." : "Idle");
            terminalArea.setStyle(
                "-fx-control-inner-background: #0F172B;" +
                "-fx-text-fill: #ffffff;" +
                "-fx-background-color: #0F172B;" +
                "-fx-border-color: transparent;" +
                "-fx-background-radius: 0;" +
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
            statusBarLabel.setStyle("-fx-text-fill: #030303;");
        } else {
            statusDot.setStyle("-fx-text-fill: #22C55E; -fx-font-size: 10;");
            statusBarLabel.setText("Idle");
            statusBarLabel.setStyle("-fx-text-fill: #374151;");
        }
    }


}