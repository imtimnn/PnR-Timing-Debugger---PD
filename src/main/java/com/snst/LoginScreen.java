/**
 * Màn hình Login
 *
 * @since   3.2.0
 * @package com.snst
 * @author  triti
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
        stage.setTitle("PnR Timing Debugger - SNST VIETNAM");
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
    //  ROOT — [SỬA] Đẩy cụm tiêu đề+form (centerContent) qua bên phải
    //  thay vì căn giữa — hợp với ảnh nền mới bạn vừa thay.
    // ═══════════════════════════════════════════════════════════════
    private StackPane buildRoot() {
        StackPane root = new StackPane();

        // Lớp 1 — Ảnh nền
        Image bgImage = new Image(getClass().getResourceAsStream("/images/login_bkgr_bk.png"));
        ImageView bgView = new ImageView(bgImage);
        bgView.setPreserveRatio(false);
        bgView.setSmooth(true);
        bgView.fitWidthProperty().bind(root.widthProperty());
        bgView.fitHeightProperty().bind(root.heightProperty());

        // Lớp 2 — Overlay tối
        // ── CHỈNH ĐỘ MỜ Ở ĐÂY ──────────────────────────────────
        // 0.0 = trong suốt hoàn toàn | 1.0 = đen hoàn toàn
        // Tăng số = tối hơn | Giảm số = sáng hơn
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.30);");

        // Lớp 3 — Header: chỉ logo, góc trên trái
        HBox header = buildHeader();
        header.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        StackPane.setAlignment(header, Pos.TOP_LEFT);
        StackPane.setMargin(header, new Insets(16, 0, 0, 20));

        // Lớp 4 — Nội dung giữa (title PNR + form)
        VBox centerContent = buildCenterContent();
        // [SỬA] Đổi từ Pos.CENTER sang Pos.CENTER_RIGHT — đẩy cụm
        // tiêu đề + form qua bên phải màn hình
        StackPane.setAlignment(centerContent, Pos.CENTER_RIGHT);

        // [MỚI] Margin phải tính theo % chiều rộng cửa sổ (10%) — để
        // dù bạn kéo giãn/thu nhỏ cửa sổ, khoảng cách tới mép phải vẫn
        // tỉ lệ hợp lý, không bị dính sát mép hoặc quá xa khi resize.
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
    //  CENTER — Title PNR + Form login
    // ═══════════════════════════════════════════════════════════════
    private VBox buildCenterContent() {
        VBox center = new VBox(28);
        center.setAlignment(Pos.CENTER);
        center.setMaxWidth(440);

        center.getChildren().addAll(buildTitleSection(), buildLoginForm());
        return center;
    }

    // ── Title: chỉ PNR TIMING DEBUGGER ───────────────────────────
    private VBox buildTitleSection() {
        VBox section = new VBox(8);
        section.setAlignment(Pos.CENTER);

        // ── Dòng 1: WELCOME TO ───────────────────────────────────────
        // [SỬA] Đổi từ trắng thuần sang xanh xám #62748E — đúng màu
        // lấy được từ ảnh mẫu bạn gửi
        Label welcomeTo = new Label("WELCOME TO");
        welcomeTo.setFont(Font.font("Arial", FontWeight.NORMAL, 18));
        welcomeTo.setStyle(
            "-fx-text-fill: #62748E;" +
            "-fx-letter-spacing: 6;"
        );

        // ── Dòng 2: PNR TIMING (trắng) + DEBUGGER (xanh xám nhạt) ────
        Label pnrLabel = new Label("PNR TIMING ");
        pnrLabel.setFont(Font.font("Arial", FontWeight.BOLD, 30));
        pnrLabel.setStyle(
            "-fx-text-fill: white;" +
            "-fx-effect: dropshadow(gaussian, rgba(255,255,255,0.3), 8, 0, 0, 0);"
        );

        // [SỬA] Đổi từ #fdfdfd (gần trắng) sang #90A1B9 (xanh xám nhạt)
        // — đúng màu lấy được từ ảnh mẫu bạn gửi
        Label debuggerLabel = new Label("DEBUGGER");
        debuggerLabel.setFont(Font.font("Arial", FontWeight.BOLD, 30));
        debuggerLabel.setStyle(
            "-fx-text-fill: #90A1B9;" +
            "-fx-effect: dropshadow(gaussian, rgba(255,255,255,0.15), 8, 0, 0, 0);"
        );

        HBox appNameRow = new HBox(0, pnrLabel, debuggerLabel);
        appNameRow.setAlignment(Pos.CENTER);

        // [MỚI] Chữ "PD GROUP" — tagline nhỏ dưới tiêu đề chính, style
        // nhẹ nhàng (letter-spacing + màu mờ) giống dòng "WELCOME TO"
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
    //  FORM LOGIN — [SỬA] Nền panel đổi sang TRẮNG để nổi bật trên nền
    //  mới, kéo theo phải đổi màu toàn bộ chữ/viền/ô nhập bên trong
    //  từ "trắng trên nền tối" sang "tối trên nền trắng"
    // ═══════════════════════════════════════════════════════════════
    private VBox buildLoginForm() {
        VBox form = new VBox(16);
        form.setAlignment(Pos.CENTER_LEFT);
        form.setPadding(new Insets(32, 36, 28, 36));
        form.setMaxWidth(440);
        // [SỬA] Đổi từ trắng sang "kính mờ" navy tối (hoà với nền
        // #01080F~#1B2833 của ảnh mới), viền vàng đồng nhạt ăn theo
        // tông màu mạch điện trong ảnh — thay vì viền xám trơn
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
        Label versionLabel = new Label("PD GROUP  ·  © 2026 SNST VIETNAM");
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
        //  [SỬA] Icon con mắt — đổi từ Button chứa emoji "👁" sang vẽ
        //  bằng SVGPath (hình học thuần). Lý do: emoji cần font màu
        //  riêng (Noto Color Emoji...) mà CentOS 6.10 không có sẵn —
        //  icon bị mất/hiện ô trống khi chạy trên Linux thật. SVGPath
        //  là toạ độ vẽ thuần tuý, không phụ thuộc font hệ thống nào
        //  cả, đảm bảo hiện giống nhau trên mọi OS.
        //
        //  Path dùng đây là icon "eye" chuẩn của Material Design Icons
        //  (rất phổ biến, viewBox gốc 24x24) — gồm 3 đường:
        //  1. Vòng tròn nhỏ ở giữa (con ngươi, bán kính 3)
        //  2. Vòng tròn lớn hơn bao quanh (bán kính 5) — kết hợp với
        //     fill-rule EVEN_ODD sẽ tạo hiệu ứng "khoét rỗng" giữa 2
        //     vòng tròn, cho ra đúng hình con mắt (viền ngoài + đồng tử)
        //  3. Hình quả hạnh nhân bao ngoài cùng (mí mắt)
        // ═══════════════════════════════════════════════════════════
        SVGPath eyeIcon = new SVGPath();
        eyeIcon.setContent(
            "M12,9A3,3 0 0,0 9,12A3,3 0 0,0 12,15A3,3 0 0,0 15,12A3,3 0 0,0 12,9" +
            "M12,17A5,5 0 0,1 7,12A5,5 0 0,1 12,7A5,5 0 0,1 17,12A5,5 0 0,1 12,17" +
            "M12,4.5C7,4.5 2.73,7.61 1,12C2.73,16.39 7,19.5 12,19.5C17,19.5 21.27,16.39 23,12C21.27,7.61 17,4.5 12,4.5Z"
        );
        eyeIcon.setFillRule(FillRule.EVEN_ODD);
        // [YÊU CẦU 2] Trạng thái ẩn mật khẩu (mặc định) → màu mờ
        eyeIcon.setFill(Color.rgb(255, 255, 255, 0.5));
        // ViewBox gốc 24x24 — thu nhỏ lại còn ~14px cho vừa vùng bấm 20x20
        eyeIcon.setScaleX(0.6);
        eyeIcon.setScaleY(0.6);

        // [YÊU CẦU 3] Đặt trong StackPane để bắt sự kiện click — SVGPath
        // không tự có vùng bấm như Button, cần StackPane bao quanh làm
        // vùng bấm cố định 20x20px
        StackPane toggleBtn = new StackPane(eyeIcon);
        toggleBtn.setPrefSize(20, 20);
        toggleBtn.setMinSize(20, 20);
        toggleBtn.setMaxSize(20, 20);
        toggleBtn.setCursor(Cursor.HAND);
        toggleBtn.setOnMouseClicked(e -> togglePassword(eyeIcon));

        StackPane box = new StackPane();
        // [YÊU CẦU 4] Vị trí sát mép phải, margin phải 10px (giảm từ 14
        // xuống 10 theo đúng yêu cầu)
        StackPane.setAlignment(toggleBtn, Pos.CENTER_RIGHT);
        StackPane.setMargin(toggleBtn, new Insets(0, 10, 0, 0));
        box.getChildren().addAll(passwordField, passwordVisible, toggleBtn);
        return box;
    }

    // [YÊU CẦU 5] Giữ nguyên 100% logic show/hide password cũ (2 field
    // PasswordField/TextField, toggle qua setVisible/setManaged) — chỉ
    // đổi phần đổi màu icon (trước là toggleBtn.setStyle(), giờ là
    // eyeIcon.setFill())
    private void togglePassword(SVGPath eyeIcon) {
        if (isPasswordShown) {
            passwordField.setText(passwordVisible.getText());
            passwordField.setVisible(true);
            passwordField.setManaged(true);
            passwordVisible.setVisible(false);
            passwordVisible.setManaged(false);
            // [YÊU CẦU 2] Ẩn mật khẩu → màu mờ
            eyeIcon.setFill(Color.rgb(255, 255, 255, 0.5));
            isPasswordShown = false;
        } else {
            passwordVisible.setText(passwordField.getText());
            passwordVisible.setVisible(true);
            passwordVisible.setManaged(true);
            passwordField.setVisible(false);
            passwordField.setManaged(false);
            // [YÊU CẦU 2] Hiện mật khẩu → màu trắng đầy đủ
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