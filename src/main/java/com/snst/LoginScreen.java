/**
 * Màn hình Login
 *
 * @since   3.2.0
 * @package com.snst
 * @author  tritin
 */
package com.snst;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.FillRule;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

public class LoginScreen {

    private static final String COLOR_RED = "#C62828";

    private TextField     usernameField;
    private PasswordField passwordField;
    private TextField     passwordVisible;
    private boolean       isPasswordShown = false;

    public void show(Stage stage) {
        stage.setTitle("PD QuickTime Analysis - SNST VIETNAM");
        stage.setWidth(1280);
        stage.setHeight(800);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.centerOnScreen();

        StackPane root = buildRoot();
        stage.setScene(new Scene(root));
        stage.show();
    }

    // ═══════════════════════════════════════════════════════════════
    private StackPane buildRoot() {
        StackPane root = new StackPane();

        // Lớp 1 — Ảnh nền
        Image bgImage = new Image(getClass().getResourceAsStream("/images/login_bkgr_bk.jpg"));
        ImageView bgView = new ImageView(bgImage);
        bgView.setPreserveRatio(false);
        bgView.setSmooth(true);
        bgView.fitWidthProperty().bind(root.widthProperty());
        bgView.fitHeightProperty().bind(root.heightProperty());

        // Lớp 2 — Overlay tối
        // 0.0 = trong suốt hoàn toàn | 1.0 = đen hoàn toàn
        // Tăng số = tối hơn | Giảm số = sáng hơn
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.30);");

        // Lớp 3 — Header: chỉ logo, góc trên trái
        HBox header = buildHeader();
        header.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        StackPane.setAlignment(header, Pos.TOP_LEFT);
        StackPane.setMargin(header, new Insets(16, 0, 0, 20));

        // Lớp 4 — Nội dung giữa (title app + form)
        VBox centerContent = buildCenterContent();

        StackPane.setAlignment(centerContent, Pos.CENTER_RIGHT);

        StackPane.setMargin(centerContent, new Insets(0, 80, 0, 0));
        root.widthProperty().addListener((obs, oldVal, newVal) -> {
            double margin = Math.max(40, newVal.doubleValue() * 0.08);
            StackPane.setMargin(centerContent, new Insets(0, margin, 0, 0));
        });

        root.getChildren().addAll(bgView, overlay, header, centerContent);
        return root;
    }

    // ═══════════════════════════════════════════════════════════════
    //  HEADER — Chỉ logo, góc trên trái
    // ═══════════════════════════════════════════════════════════════
    private HBox buildHeader() {
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(0, 0, 0, 0));
        header.setAlignment(Pos.TOP_LEFT);


        ImageView logo = new ImageView(
            new Image(getClass().getResourceAsStream("/images/logo_rm_bkgr_white.png"))
        );
        logo.setFitWidth(160);
        logo.setFitHeight(160);
        logo.setPreserveRatio(true);

        header.getChildren().add(logo);
        return header;
    }

    // ═══════════════════════════════════════════════════════════════
    //  CENTER — Title app + Form login
    // ═══════════════════════════════════════════════════════════════
    private VBox buildCenterContent() {
        VBox center = new VBox(28);
        center.setAlignment(Pos.CENTER);
        center.setMaxWidth(440);

        center.getChildren().addAll(buildTitleSection(), buildLoginForm());
        return center;
    }

    // ── Title: chỉ PD QUICKTIME ANALYSIS ───────────────────────────
    private VBox buildTitleSection() {
        VBox section = new VBox(8);
        section.setAlignment(Pos.CENTER);

        // ── Dòng 1: WELCOME TO ───────────────────────────────────────

        Label welcomeTo = new Label("WELCOME TO");
        welcomeTo.setFont(Font.font("Arial", FontWeight.NORMAL, 18));
        welcomeTo.setStyle(
            "-fx-text-fill: #62748E;" +
            "-fx-letter-spacing: 6;"
        );

        // ── Dòng 2: PD QUICKTIME  + ANALYSIS ────
        Label brandLabel = new Label("PD QUICKTIME ");
        brandLabel.setFont(Font.font("Arial", FontWeight.BOLD, 30));
        brandLabel.setStyle(
            "-fx-text-fill: white;" +
            "-fx-effect: dropshadow(gaussian, rgba(255,255,255,0.3), 8, 0, 0, 0);"
        );

       
        Label suffixLabel = new Label("ANALYSIS");
        suffixLabel.setFont(Font.font("Arial", FontWeight.BOLD, 30));
        suffixLabel.setStyle(
            "-fx-text-fill: #90A1B9;" +
            "-fx-effect: dropshadow(gaussian, rgba(255,255,255,0.15), 8, 0, 0, 0);"
        );

        HBox appNameRow = new HBox(0, brandLabel, suffixLabel);
        appNameRow.setAlignment(Pos.CENTER);

        // [MỚI] Chữ "PD GROUP" — tagline nhỏ dưới tiêu đề chính, style
       
        Label pdGroupLabel = new Label("PD GROUP");
        pdGroupLabel.setFont(Font.font("Arial", FontWeight.SEMI_BOLD, 13));
        pdGroupLabel.setStyle(
            "-fx-text-fill: rgba(255,255,255,0.45);" +
            "-fx-letter-spacing: 4;"
        );

        section.getChildren().addAll(welcomeTo, appNameRow, pdGroupLabel);
        return section;
    }

    // ═══════════════════════════════════════════════════════════════
    //  FORM LOGIN 
    // ═══════════════════════════════════════════════════════════════
    private VBox buildLoginForm() {
        VBox form = new VBox(16);
        form.setAlignment(Pos.CENTER_LEFT);
        form.setPadding(new Insets(32, 36, 28, 36));
        form.setMaxWidth(440);
        form.setStyle(
            // [SỬA] Tăng độ sáng nền panel (13,21,33 -> 30,44,64) và tăng
            // độ đục (0.82 -> 0.88) để panel nổi rõ hơn trên nền tối
            "-fx-background-color: rgba(30,44,64,0.88);" +
            "-fx-background-radius: 16;" +
            "-fx-border-color: rgba(201,162,80,0.3);" +
            "-fx-border-radius: 16;" +
            "-fx-border-width: 1;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 32, 0, 0, 8);"
        );

        // ── USERNAME ───────────────────────────────────────
        Label usernameLabel = new Label("USERNAME");
        usernameLabel.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        usernameLabel.setStyle(
            "-fx-text-fill: rgba(255,255,255,0.6);" +
            "-fx-letter-spacing: 1;"
        );

        usernameField = buildDarkTextField("your.name");
        usernameField.setOnAction(e -> passwordField.requestFocus());

        // ── PASSWORD ───────────────────────────────────────
        Label passwordLabel = new Label("PASSWORD");
        passwordLabel.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        passwordLabel.setStyle(
            "-fx-text-fill: rgba(255,255,255,0.6);" +
            "-fx-letter-spacing: 1;"
        );

        StackPane pwBox = buildPasswordBox();

        // ── Login button ──────────────────────────────────────────
        Button loginBtn = buildLoginButton();

        // ── Version ───────────────────────────────────────────────
        Label versionLabel = new Label("v2.4.1  ·  © 2026 ADTechnology & SNST VIETNAM");
        versionLabel.setFont(Font.font("Arial", 11));
        versionLabel.setStyle("-fx-text-fill: rgba(255,255,255,0.25);");
        VBox.setMargin(versionLabel, new Insets(4, 0, 0, 0));

        HBox versionRow = new HBox();
        versionRow.setAlignment(Pos.CENTER);
        versionRow.getChildren().add(versionLabel);

        form.getChildren().addAll(
            usernameLabel, usernameField,
            passwordLabel, pwBox,
            loginBtn,
            versionRow
        );
        return form;
    }

    private TextField buildDarkTextField(String placeholder) {
        TextField field = new TextField();
        field.setPromptText(placeholder);
        field.setPrefHeight(46);
        field.setFont(Font.font("Arial", 13));
        field.setMaxWidth(Double.MAX_VALUE);
        field.setStyle(
            "-fx-background-color: rgba(255,255,255,0.07);" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: rgba(255,255,255,0.12);" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 0 16 0 16;" +
            "-fx-text-fill: white;" +
            "-fx-prompt-text-fill: rgba(255,255,255,0.3);"
        );
        return field;
    }

    private StackPane buildPasswordBox() {
        String fieldStyle =
            "-fx-background-color: rgba(255,255,255,0.07);" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: rgba(255,255,255,0.12);" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 0 44 0 16;" +
            "-fx-text-fill: white;" +
            "-fx-prompt-text-fill: rgba(255,255,255,0.3);";

        passwordField = new PasswordField();
        passwordField.setPromptText("••••••••");
        passwordField.setPrefHeight(46);
        passwordField.setMaxWidth(Double.MAX_VALUE);
        passwordField.setFont(Font.font("Arial", 13));
        passwordField.setStyle(fieldStyle);
        passwordField.setOnAction(e -> handleLogin());

        passwordVisible = new TextField();
        passwordVisible.setPromptText("••••••••");
        passwordVisible.setPrefHeight(46);
        passwordVisible.setMaxWidth(Double.MAX_VALUE);
        passwordVisible.setFont(Font.font("Arial", 13));
        passwordVisible.setVisible(false);
        passwordVisible.setManaged(false);
        passwordVisible.setStyle(fieldStyle);
        passwordVisible.setOnAction(e -> handleLogin());

        // ═══════════════════════════════════════════════════════════
        //   Icon con mắt — đổi từ Button chứa emoji "👁" sang vẽ
        //  bằng SVGPath (hình học thuần).

        // ═══════════════════════════════════════════════════════════
        SVGPath eyeIcon = new SVGPath();
        eyeIcon.setContent(
            "M12,9A3,3 0 0,0 9,12A3,3 0 0,0 12,15A3,3 0 0,0 15,12A3,3 0 0,0 12,9" +
            "M12,17A5,5 0 0,1 7,12A5,5 0 0,1 12,7A5,5 0 0,1 17,12A5,5 0 0,1 12,17" +
            "M12,4.5C7,4.5 2.73,7.61 1,12C2.73,16.39 7,19.5 12,19.5C17,19.5 21.27,16.39 23,12C21.27,7.61 17,4.5 12,4.5Z"
        );
        eyeIcon.setFillRule(FillRule.EVEN_ODD);
        // Trạng thái ẩn mật khẩu (mặc định) → màu mờ
        eyeIcon.setFill(Color.rgb(255, 255, 255, 0.5));
        // ViewBox gốc 24x24 — thu nhỏ lại còn ~14px cho vừa vùng bấm 20x20
        eyeIcon.setScaleX(0.6);
        eyeIcon.setScaleY(0.6);

        // Đặt trong StackPane để bắt sự kiện click — SVGPath
        // vùng bấm cố định 20x20px
        StackPane toggleBtn = new StackPane(eyeIcon);
        toggleBtn.setPrefSize(20, 20);
        toggleBtn.setMinSize(20, 20);
        toggleBtn.setMaxSize(20, 20);
        toggleBtn.setCursor(Cursor.HAND);
        toggleBtn.setOnMouseClicked(e -> togglePassword(eyeIcon));

        StackPane box = new StackPane();
        // Vị trí sát mép phải, margin phải 10px 
    
        StackPane.setAlignment(toggleBtn, Pos.CENTER_RIGHT);
        StackPane.setMargin(toggleBtn, new Insets(0, 10, 0, 0));
        box.getChildren().addAll(passwordField, passwordVisible, toggleBtn);
        return box;
    }

    //  Giữ nguyên 100% logic show/hide password cũ (2 field
    // PasswordField/TextField, toggle qua setVisible/setManaged) — chỉ
  
    private void togglePassword(SVGPath eyeIcon) {
        if (isPasswordShown) {
            passwordField.setText(passwordVisible.getText());
            passwordField.setVisible(true);
            passwordField.setManaged(true);
            passwordVisible.setVisible(false);
            passwordVisible.setManaged(false);
            // Ẩn mật khẩu → màu mờ
            eyeIcon.setFill(Color.rgb(255, 255, 255, 0.5));
            isPasswordShown = false;
        } else {
            passwordVisible.setText(passwordField.getText());
            passwordVisible.setVisible(true);
            passwordVisible.setManaged(true);
            passwordField.setVisible(false);
            passwordField.setManaged(false);
            //  Hiện mật khẩu → màu trắng đầy đủ
            eyeIcon.setFill(Color.WHITE);
            isPasswordShown = true;
        }
    }

    private Button buildLoginButton() {
        Button btn = new Button("LOG IN  →");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setPrefHeight(50);
        btn.setFont(Font.font("Arial", FontWeight.BOLD, 15));
        btn.setStyle(
            "-fx-background-color: " + COLOR_RED + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 25;" +
            "-fx-cursor: hand;"
        );
        btn.setOnMouseEntered(e -> btn.setStyle(
            "-fx-background-color: #B71C1C;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 25;" +
            "-fx-cursor: hand;"
        ));
        btn.setOnMouseExited(e -> btn.setStyle(
            "-fx-background-color: " + COLOR_RED + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 25;" +
            "-fx-cursor: hand;"
        ));
        btn.setOnAction(e -> handleLogin());
        return btn;
    }

    // ═══════════════════════════════════════════════════════════════
    //  LOGIC
    // ═══════════════════════════════════════════════════════════════
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = isPasswordShown
            ? passwordVisible.getText().trim()
            : passwordField.getText().trim();

        if (username.isEmpty() || password.isEmpty()) {
            showAlert("Please enter your username and password!");
            return;
        }

        if (username.equals("admin") && password.equals("admin")) {
            Stage stage = (Stage) usernameField.getScene().getWindow();
            new HomeScreen().show(stage);
        } else {
            showAlert("Invalid username or password!");
        }
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Notification");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}