/**
 * Quản lý 1 session bash sống xuyên suốt — giống mở Terminal Linux thật
 * Có khả năng phát hiện khi nào lệnh chạy xong (dựa vào prompt bash quay lại)
 * Có khả năng đọc/sửa/ghi file Tcl khuôn mẫu để load đúng design theo lựa chọn
 *
 * @since   6.0.0
 * @package com.snst
 */
package com.snst;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.function.Consumer;

public class ToolLauncher {

    private static Process     bashProcess  = null;
    private static PrintWriter bashInput    = null;
    private static Thread      readerThread = null;
    private static boolean     sessionAlive = false;

    private static StringBuilder tailBuffer = new StringBuilder();

    public static synchronized void startSession(
        String            workingDir,
        Consumer<String>  onLog,
        Consumer<Boolean> onBusyChanged,
        Runnable          onClosed
    ) {
        if (sessionAlive) return;

        try {
            ProcessBuilder pb = new ProcessBuilder("bash", "-i");
            pb.redirectErrorStream(true);

            if (workingDir != null && !workingDir.isEmpty()) {
                File dir = new File(workingDir);
                if (dir.exists() && dir.isDirectory()) {
                    pb.directory(dir);
                }
            }

            bashProcess = pb.start();
            sessionAlive = true;
            tailBuffer.setLength(0);

            OutputStream stdin = bashProcess.getOutputStream();
            bashInput = new PrintWriter(stdin, true);

            readerThread = new Thread(() -> {
                try {
                    InputStream is = bashProcess.getInputStream();
                    InputStreamReader reader = new InputStreamReader(is);
                    char[] buffer = new char[1024];
                    int charsRead;

                    while ((charsRead = reader.read(buffer)) != -1) {
                        final String outputChunk = new String(buffer, 0, charsRead);
                        javafx.application.Platform.runLater(() -> onLog.accept(outputChunk));

                        tailBuffer.append(outputChunk);
                        if (tailBuffer.length() > 200) {
                            tailBuffer.delete(0, tailBuffer.length() - 200);
                        }

                        boolean looksLikePrompt = isPromptEnding(tailBuffer.toString());
                        javafx.application.Platform.runLater(() -> onBusyChanged.accept(!looksLikePrompt));
                    }
                } catch (Exception e) {
                    // Bình thường khi session đóng
                } finally {
                    sessionAlive = false;
                    javafx.application.Platform.runLater(onClosed);
                }
            });
            readerThread.setDaemon(true);
            readerThread.start();

        } catch (Exception e) {
            javafx.application.Platform.runLater(() ->
                onLog.accept("ERROR: Không thể mở session: " + e.getMessage())
            );
        }
    }

    private static boolean isPromptEnding(String text) {
        String trimmed = text.replaceAll("\\s+$", "");
        if (trimmed.isEmpty()) return false;
        String lastLine = trimmed.substring(trimmed.lastIndexOf('\n') + 1);
        return lastLine.matches(".*[\\$#]\\s*$") && lastLine.length() < 100;
    }

    public static synchronized void sendCommand(String command) {
        if (!sessionAlive || bashInput == null) return;
        bashInput.print(command + "\n");
        bashInput.flush();
    }

    public static void runIcc2Sequence() {
        sendCommand(AppConfig.getIcCommand());
        sendCommand(AppConfig.getIcc2Command());
    }

    public static void changeDirectory(String dir) {
        sendCommand("cd \"" + dir + "\"");
    }

    public static boolean isSessionAlive() {
        return sessionAlive;
    }

    public static synchronized void stopSession() {
        if (bashProcess != null && bashProcess.isAlive()) {
            bashProcess.destroyForcibly();
        }
        sessionAlive = false;
        bashProcess  = null;
        bashInput    = null;
    }

    // ═══════════════════════════════════════════════════════════════
    //  TCL SCRIPT — đọc khuôn mẫu, sửa biến, ghi file tạm
    // ═══════════════════════════════════════════════════════════════

    /**
     * Đọc file Tcl khuôn mẫu, thay 4 biến:
     *   step              = tên design step
     *   current_lib       = đường dẫn đầy đủ tới .nlib
     *   block_name        = tên block
     *   report_timing_rpt = đường dẫn file .rpt sẽ được gen ra
     *
     * @param step        Tên Step (tên thư mục cha của .nlib)
     * @param currentLib  Đường dẫn đầy đủ tới NLib
     * @param blockName   Tên Block đã chọn
     * @param reportPath  Đường dẫn file .rpt sẽ gen ra (null nếu không gen)
     */
    public static String prepareTclScript(
        String step,
        String currentLib,
        String blockName,
        String reportPath
    ) {
        try {
            String templatePath = AppConfig.getTclTemplatePath();
            String runtimePath  = AppConfig.getTclRuntimePath();

            String content = new String(Files.readAllBytes(Paths.get(templatePath)));

            // Thay set step
            content = content.replaceAll(
                "set\\s+step\\s+\"[^\"]*\"",
                "set step              \"" + step + "\""
            );

            // Thay set current_lib
            content = content.replaceAll(
                "set\\s+current_lib\\s+\"[^\"]*\"",
                "set current_lib    \"" + currentLib + "\""
            );

            // Thay set block_name
            content = content.replaceAll(
                "set\\s+block_name\\s+\"[^\"]*\"",
                "set block_name      \"" + blockName + "\""
            );

            // Thay set report_timing_rpt nếu có đường dẫn report
            if (reportPath != null && !reportPath.isEmpty()) {
                content = content.replaceAll(
                    "set\\s+report_timing_rpt\\s+\"[^\"]*\"",
                    "set report_timing_rpt  \"" + reportPath + "\""
                );
            }

            Files.write(Paths.get(runtimePath), content.getBytes());
            return runtimePath;

        } catch (Exception e) {
            System.err.println("[ToolLauncher] Lỗi xử lý file Tcl: " + e.getMessage());
            return null;
        }
    }

    /**
     * Mở ICC2 với database cụ thể + tuỳ chọn gen/xem report
     *
     * @param step           Tên Step
     * @param currentLib     Đường dẫn đầy đủ tới NLib
     * @param blockName      Tên Block
     * @param reportPath     Đường dẫn file .rpt sẽ gen ra (null nếu không gen)
     * @param generateReport true = gen report khi chạy xong
     * @param viewReportPath Đường dẫn file .rpt có sẵn để cat lên terminal (null nếu không xem)
     */
    public static void openIcc2WithDesign(
        String            step,
        String            currentLib,
        String            blockName,
        String            reportPath,
        boolean           generateReport,
        String            viewReportPath,
        Consumer<String>  onLog,
        Runnable          onDone,
        Consumer<String>  onError
    ) {
        Thread thread = new Thread(() -> {
            try {
                javafx.application.Platform.runLater(() ->
                    onLog.accept("$ Preparing design script...\n")
                );

                // Bước 1: Tạo file Tcl tạm với các biến đã sửa
                String runtimeScript = prepareTclScript(step, currentLib, blockName, reportPath);
                if (runtimeScript == null) {
                    javafx.application.Platform.runLater(() ->
                        onError.accept("Không thể chuẩn bị file script Tcl.")
                    );
                    return;
                }

                javafx.application.Platform.runLater(() ->
                    onLog.accept("  Script ready: " + runtimeScript + "\n")
                );

                // Bước 2: Chạy ic
                sendCommand(AppConfig.getIcCommand());

                // Bước 3: Chạy icc2_shell -f file_tạm
                String fullCmd = AppConfig.getIcc2Command() + " -f " + runtimeScript;
                sendCommand(fullCmd);

                // Bước 4: Nếu có xem report có sẵn → cat file đó lên terminal
                // (Dùng cho trường hợp Browse file .rpt có sẵn)
                if (viewReportPath != null && !viewReportPath.isEmpty()) {
                    javafx.application.Platform.runLater(() ->
                        onLog.accept("\n$ cat " + viewReportPath + "\n")
                    );
                    sendCommand("cat \"" + viewReportPath + "\"");
                }

                javafx.application.Platform.runLater(onDone);

            } catch (Exception e) {
                javafx.application.Platform.runLater(() ->
                    onError.accept("Lỗi: " + e.getMessage())
                );
            }
        });

        thread.setDaemon(true);
        thread.start();
    }
}