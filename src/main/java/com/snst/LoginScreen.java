/**
 * Màn hình Login — background GIF toàn màn hình, form login góc phải
 *
 * @since   2.5.0
 * @package com.snst
 * @author  triti
 */
package com.snst;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

public class LoginScreen {

    private static final String COLOR_RED     = "#C62828";
    private static final String COLOR_GRAY_BG = "#F0F2F5";

    private TextField     usernameField;
    private PasswordField passwordField;
    private TextField     passwordVisible;
    private Button        toggleBtn;
    private boolean       isPasswordShown = false;

    /**
     * Hiển thị màn hình login
     *
     * @since 2.0.0
     * @param stage Cửa sổ chính của app
     */
    public void show(Stage stage) {
        stage.setTitle("PnR Timing Debugger - SNST VIETNAM");
        stage.setWidth(1100);
        stage.setHeight(660);
        stage.setMinWidth(800);
        stage.setMinHeight(500);
        stage.centerOnScreen();

        StackPane root = buildRoot();
        stage.setScene(new Scene(root));
        stage.show();
    }

    /**
     * Xây dựng layout chính — các lớp chồng nhau
     * Lớp 1: GIF background
     * Lớp 2: Overlay tối
     * Lớp 3: Vignette làm tối 4 góc
     * Lớp 4: Text góc dưới trái + Form góc phải giữa
     *
     * @since 2.5.0
     */
    private StackPane buildRoot() {
        StackPane root = new StackPane();

        // Lớp 1: GIF background
        ImageView bgView = buildBackground(root);

        // Lớp 2: Overlay tối cơ bản
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.45);");

        // Lớp 3: Vignette — chỉnh mức tối 4 góc tại đây
        // rgba(0,0,0,0.7) = độ tối ở 4 góc → tăng để tối hơn (max 1.0)
        // radius 60%      = vùng sáng ở giữa → giảm để tối lan vào giữa hơn
        StackPane vignette = new StackPane();
        vignette.setStyle(
            "-fx-background-color: radial-gradient(" +
            "center 50% 50%, radius 60%, " +
            "rgba(0,0,0,0) 0%, " +
            "rgba(0,0,0,0.7) 100%);"
        );

        // Lớp 4a: Text góc dưới trái
        VBox bottomText = buildBottomText();
        StackPane.setAlignment(bottomText, Pos.BOTTOM_LEFT);
        StackPane.setMargin(bottomText, new Insets(0, 0, 48, 64));

        // Lớp 4b: Form login góc phải
        VBox loginForm = buildLoginForm();
        StackPane.setAlignment(loginForm, Pos.CENTER_RIGHT);
    // Form chiếm 32% chiều rộng cửa sổ

        loginForm.prefWidthProperty().bind(root.widthProperty().multiply(0.32));
        loginForm.maxWidthProperty().bind(root.widthProperty().multiply(0.32));
    // Height scale theo width để giữ tỉ lệ cân đối

        loginForm.prefHeightProperty().bind(root.widthProperty().multiply(0.38));
        loginForm.maxHeightProperty().bind(root.widthProperty().multiply(0.38));
        root.widthProperty().addListener((obs, oldVal, newVal) -> {
            double margin = newVal.doubleValue() * 0.06;
            StackPane.setMargin(loginForm, new Insets(0, margin, 0, 0));
        });

        root.getChildren().addAll(bgView, overlay, vignette, bottomText, loginForm);
        return root;
    }

    private ImageView buildBackground(StackPane root) {
        Image     bgImage = new Image(getClass().getResourceAsStream("/images/login_background.gif"));
        ImageView bgView  = new ImageView(bgImage);
        bgView.setPreserveRatio(false);
        bgView.setSmooth(true);
        bgView.fitWidthProperty().bind(root.widthProperty());
        bgView.fitHeightProperty().bind(root.heightProperty());
        return bgView;
    }

    // ===== TEXT GÓC DƯỚI TRÁI =====
    private VBox buildBottomText() {
        VBox area = new VBox(8);
        area.setAlignment(Pos.BOTTOM_LEFT);

        Label welcome = new Label("Welcome to");
        welcome.setFont(Font.font("Arial", FontWeight.BOLD, 36));
        welcome.setStyle("-fx-text-fill: white;");

        Canvas gradientTitle = buildGradientText("SNST Vietnam", 36);

        Label sub = new Label("We Provide The Best IC Design Services");
        sub.setFont(Font.font("Arial", 14));
        sub.setStyle("-fx-text-fill: rgba(255,255,255,0.7);");

        area.getChildren().addAll(welcome, gradientTitle, sub);
        return area;
    }

    /**
     * Vẽ text gradient trắng → đỏ cam trên Canvas
     *
     * @since 2.4.0
     * @param text     Chữ cần vẽ
     * @param fontSize Kích thước chữ
     */
    private Canvas buildGradientText(String text, double fontSize) {
        double canvasW = text.length() * fontSize * 0.65;
        double canvasH = fontSize * 1.4;

        Canvas          canvas = new Canvas(canvasW, canvasH);
        GraphicsContext gc     = canvas.getGraphicsContext2D();

        LinearGradient gradient = new LinearGradient(
            0, 0, canvasW, 0,
            false,
            CycleMethod.NO_CYCLE,
            new Stop(0.0, Color.WHITE),
            new Stop(1.0, Color.web("#C62828"))
        );

        gc.setFill(gradient);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, fontSize));
        gc.fillText(text, 0, fontSize);

        return canvas;
    }

    // ===== FORM LOGIN =====
    private VBox buildLoginForm() {
        VBox form = new VBox(10);
        form.setPrefWidth(340);
        form.setMaxWidth(340);
        //form.setPrefHeight(380);
        //form.setMaxHeight(380);
        form.setAlignment(Pos.CENTER_LEFT);
        form.setPadding(new Insets(28, 36, 28, 36));
        form.setStyle(
            "-fx-background-color: rgba(255,255,255,0.95);" +
            "-fx-background-radius: 16;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 24, 0, 0, 4);"
        );

        Image     logoImage = new Image(getClass().getResourceAsStream("/images/logo_rm_bkgr.png"));
        ImageView logoView  = new ImageView(logoImage);
        logoView.setFitWidth(150);
        logoView.setFitHeight(150);
        logoView.setPreserveRatio(true);

        StackPane logoBox = new StackPane(logoView);
        logoBox.setAlignment(Pos.CENTER);
        logoBox.setMaxWidth(Double.MAX_VALUE);

        Label usernameLabel = new Label("USERNAME");
        usernameLabel.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        usernameLabel.setStyle("-fx-text-fill: #888888;");

        usernameField = buildTextField("your.name", "👤");
        // Nhấn Enter ở username → tự động nhảy xuống password
        usernameField.setOnAction(e -> passwordField.requestFocus());

        Label passwordLabel = new Label("PASSWORD");
        passwordLabel.setFont(Font.font("Arial", FontWeight.BOLD, 11));
        passwordLabel.setStyle("-fx-text-fill: #888888;");

        StackPane pwBox  = buildPasswordBox();
        // Nhấn Enter ở password → login luôn
        passwordField.setOnAction(e -> handleLogin());
        passwordVisible.setOnAction(e -> handleLogin());
        Button    loginBtn = buildLoginButton();

        form.getChildren().addAll(
            logoBox,
            usernameLabel, usernameField,
            passwordLabel, pwBox,
            loginBtn
        );
        return form;
    }

    private TextField buildTextField(String placeholder, String icon) {
        TextField field = new TextField();
        field.setPromptText(placeholder);
        field.setPrefHeight(44);
        field.setFont(Font.font("Arial", 13));
        field.setStyle(
            "-fx-background-color: #E8EAF0;" +          // ← xám đậm hơn
            "-fx-background-radius: 10;" +
            "-fx-border-color: transparent;" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 0 12 0 12;" +
            "-fx-prompt-text-fill: #AAAAAA;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 6, 0, 0, 2);"  // ← đổ bóng
        );
        return field;
    }

    /**
     * Tạo ô password có nút bật/tắt hiện mật khẩu
     *
     * @since 1.1.0
     */
    private StackPane buildPasswordBox() {
        String fieldStyle =
            "-fx-background-color: #E8EAF0;" +          // ← xám đậm hơn
            "-fx-background-radius: 10;" +
            "-fx-border-color: transparent;" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 0 40 0 12;" +
            "-fx-prompt-text-fill: #AAAAAA;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 6, 0, 0, 2);"; // ← đổ bóng

        passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        passwordField.setPrefHeight(44);
        passwordField.setMaxWidth(Double.MAX_VALUE);
        passwordField.setFont(Font.font("Arial", 13));
        passwordField.setStyle(fieldStyle);

        passwordVisible = new TextField();
        passwordVisible.setPromptText("Password");
        passwordVisible.setPrefHeight(44);
        passwordVisible.setMaxWidth(Double.MAX_VALUE);
        passwordVisible.setFont(Font.font("Arial", 13));
        passwordVisible.setVisible(false);
        passwordVisible.setManaged(false);
        passwordVisible.setStyle(fieldStyle);

        toggleBtn = new Button("*");
        toggleBtn.setFont(Font.font(14));
        toggleBtn.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 0;"
        );
        toggleBtn.setOnAction(e -> togglePassword());

        StackPane box = new StackPane();
        StackPane.setAlignment(toggleBtn, Pos.CENTER_RIGHT);
        StackPane.setMargin(toggleBtn, new Insets(0, 10, 0, 0));
        box.getChildren().addAll(passwordField, passwordVisible, toggleBtn);
        return box;
    }

    private void togglePassword() {
        if (isPasswordShown) {
            passwordField.setText(passwordVisible.getText());
            passwordField.setVisible(true);
            passwordField.setManaged(true);
            passwordVisible.setVisible(false);
            passwordVisible.setManaged(false);
            toggleBtn.setOpacity(0.5);
            isPasswordShown = false;
        } else {
            passwordVisible.setText(passwordField.getText());
            passwordVisible.setVisible(true);
            passwordVisible.setManaged(true);
            passwordField.setVisible(false);
            passwordField.setManaged(false);
            toggleBtn.setOpacity(1.0);
            isPasswordShown = true;
        }
    }

    private Button buildLoginButton() {
        Button btn = new Button("LOG IN  →");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setPrefHeight(46);
        btn.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        btn.setStyle(
            "-fx-background-color: " + COLOR_RED + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 10;" +
            "-fx-cursor: hand;"
        );
        btn.setOnMouseEntered(e -> btn.setStyle(
            "-fx-background-color: #B71C1C;" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 10;" +
            "-fx-cursor: hand;"
        ));
        btn.setOnMouseExited(e -> btn.setStyle(
            "-fx-background-color: " + COLOR_RED + ";" +
            "-fx-text-fill: white;" +
            "-fx-background-radius: 10;" +
            "-fx-cursor: hand;"
        ));
        btn.setOnAction(e -> handleLogin());
        return btn;
    }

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
            // Lấy stage hiện tại và chuyển sang HomeScreen
            Stage stage = (Stage) usernameField.getScene().getWindow();
            HomeScreen home = new HomeScreen();
            home.show(stage);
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