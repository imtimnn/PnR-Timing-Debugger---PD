/**
 * Màn hình Splash — hiện logo 2 giây trước khi vào Login
 *
 * @since   1.5.0
 * @package com.snst
 * @author  triti
 */
package com.snst;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

public class SplashScreen {

    private static final double SPLASH_TIME = 2.0;
    private Stage       splashStage;
    private ProgressBar progressBar;
    private Label       percentLabel;

    /**
     * Hiển thị splash screen rồi gọi callback khi xong
     *
     * @since 1.4.0
     * @param appIcon    Icon của ứng dụng
     * @param onFinished Hàm được gọi sau khi splash kết thúc
     */
    public void show(Image appIcon, Runnable onFinished) {
        splashStage = new Stage();
        splashStage.initStyle(StageStyle.UNDECORATED);
        splashStage.setWidth(500);
        splashStage.setHeight(400);
        splashStage.getIcons().add(appIcon);

        StackPane root = buildLayout();

        Scene scene = new Scene(root);
        scene.setFill(Color.web("#0D1B2A"));

        splashStage.setScene(scene);
        splashStage.centerOnScreen();
        splashStage.show();

        animateProgress(onFinished);
    }

    /**
     * Xây dựng layout — StackPane làm root để GIF phủ toàn màn hình
     *
     * @since 1.5.0
     */
    private StackPane buildLayout() {
        StackPane root = new StackPane();

        // Lớp 1: GIF background
        Image     bgImage = new Image(getClass().getResourceAsStream("/images/splash_background.gif"));
        ImageView bgView  = new ImageView(bgImage);
        bgView.setPreserveRatio(false);
        bgView.setSmooth(true);
        bgView.fitWidthProperty().bind(splashStage.widthProperty());
        bgView.fitHeightProperty().bind(splashStage.heightProperty());

        // Lớp 2: Overlay tối nhẹ
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.45);");

        // Lớp 3: Logo căn giữa, to hơn
        Image     logoImage = new Image(getClass().getResourceAsStream("/images/logo_rm_bkgr_white.png"));
        ImageView logoView  = new ImageView(logoImage);
        logoView.setFitWidth(280);
        logoView.setFitHeight(280);
        logoView.setPreserveRatio(true);
        StackPane.setAlignment(logoView, Pos.CENTER);

        // Lớp 4: Bottom area — căn dưới cùng
        Label loading = new Label("Starting up...");
        loading.setFont(javafx.scene.text.Font.font("Arial", 16));
        loading.setStyle("-fx-text-fill: #FFFFFF;");
        loading.setAlignment(Pos.CENTER);
        loading.setMaxWidth(Double.MAX_VALUE);

        progressBar = new ProgressBar(0);
        progressBar.setPrefWidth(340);
        progressBar.setPrefHeight(6);
        progressBar.setStyle(
            "-fx-accent: #C62828;" +
            "-fx-background-color: rgba(255,255,255,0.2);" +
            "-fx-background-radius: 4;" +
            "-fx-background-insets: 0;"
        );

        percentLabel = new Label("0%");
        percentLabel.setFont(javafx.scene.text.Font.font("Arial", 12));
        percentLabel.setStyle("-fx-text-fill: rgba(255,255,255,0.7);");
        percentLabel.setAlignment(Pos.CENTER);
        percentLabel.setMaxWidth(Double.MAX_VALUE);

        VBox bottomArea = new VBox(8);
        bottomArea.setAlignment(Pos.CENTER);
        bottomArea.setMaxHeight(VBox.USE_PREF_SIZE); // ← không kéo giãn
        bottomArea.setPadding(new Insets(0, 80, 24, 80));
        StackPane.setAlignment(bottomArea, Pos.BOTTOM_CENTER);
        bottomArea.getChildren().addAll(loading, progressBar, percentLabel);

        root.getChildren().addAll(bgView, overlay, logoView, bottomArea);
        return root;
    }

    /**
     * Chạy animation thanh tiến trình từ 0% đến 100%
     *
     * @since 1.2.0
     * @param onFinished Hàm gọi khi tiến trình xong
     */
    private void animateProgress(Runnable onFinished) {
        int    steps    = 100;
        double stepTime = (SPLASH_TIME * 1000) / steps;

        Timeline timeline = new Timeline();

        for (int i = 1; i <= steps; i++) {
            double percent = i / 100.0;
            int    pctInt  = i;

            KeyFrame frame = new KeyFrame(
                Duration.millis(stepTime * i),
                e -> {
                    progressBar.setProgress(percent);
                    percentLabel.setText(pctInt + "%");

                    if (pctInt == 100) {
                        closeSplash(onFinished);
                    }
                }
            );
            timeline.getKeyFrames().add(frame);
        }

        FadeTransition fadeIn = new FadeTransition(Duration.millis(600), splashStage.getScene().getRoot());
        fadeIn.setFromValue(0.0);
        fadeIn.setToValue(1.0);
        fadeIn.setOnFinished(e -> timeline.play());
        fadeIn.play();
    }

    private void closeSplash(Runnable onFinished) {
        FadeTransition fadeOut = new FadeTransition(
            Duration.millis(400),
            splashStage.getScene().getRoot()
        );
        fadeOut.setFromValue(1.0);
        fadeOut.setToValue(0.0);
        fadeOut.setOnFinished(e -> {
            splashStage.close();
            onFinished.run();
        });
        fadeOut.play();
    }
}