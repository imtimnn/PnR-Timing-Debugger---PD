/**
 * Quản lý 1 session bash sống xuyên suốt — giống mở Terminal Linux thật
 * Có khả năng phát hiện khi nào lệnh chạy xong (dựa vào prompt bash quay lại)
 * Có khả năng đọc/sửa/ghi file Tcl khuôn mẫu để load đúng design theo lựa chọn
 *
 * @since   7.0.0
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
import java.util.regex.Pattern;

public class ToolLauncher {

    private static Process     bashProcess  = null;
    private static PrintWriter bashInput    = null;
    private static Thread      readerThread = null;
    private static boolean     sessionAlive = false;

    private static StringBuilder tailBuffer = new StringBuilder();

    // ═══════════════════════════════════════════════════════════════
    //  ANSI FILTER — [MỚI] Lọc bỏ mã màu/điều khiển ANSI mà bash tự in
    //  ra khi phát hiện đang chạy trong terminal thật (sau khi đổi
    //  sang dùng "script" bên dưới). TextArea của JavaFX không hiểu
    //  mã này nên nếu không lọc sẽ hiện thành chữ rác kiểu [32m, ]0;...
    //
    //  3 nhánh trong Pattern (cách nhau bởi dấu |):
    //    \u001B\[...[@-~]   → mã màu/định dạng, vd: \x1B[32m, \x1B[0m
    //    \u001B\]...\u0007  → mã đổi tiêu đề cửa sổ, vd: \x1B]0;title BEL
    //    \u001B[@-Z\\-_]    → các mã escape đơn lẻ khác (hiếm gặp)
    // ═══════════════════════════════════════════════════════════════
    // [SỬA] Chuẩn ANSI/ECMA-48 cho phép các ký tự tham số gồm:
    // 0-9, :, ;, <, =, >, ? — bản cũ chỉ có [;\d] (thiếu : < = > ?)
    // nên mã dạng "ESC[?1034h" (bật chế độ Meta key của readline,
    // RẤT PHỔ BIẾN, bash nào cũng gửi lúc khởi động) bị lọt lưới,
    // hiện nguyên văn ra thành chữ rác "[?1034h" như bạn thấy.
    private static final Pattern ANSI_PATTERN = Pattern.compile(
        "\u001B\\[[0-9:;<=>?]*[ -/]*[@-~]" +
        "|\u001B\\][^\u0007]*\u0007" +
        "|\u001B[@-Z\\\\-_]"
    );

    private static String stripAnsi(String text) {
        return ANSI_PATTERN.matcher(text).replaceAll("");
    }

    public static synchronized void startSession(
        String            workingDir,
        Consumer<String>  onLog,
        Consumer<Boolean> onBusyChanged,
        Runnable          onClosed
    ) {
        if (sessionAlive) return;

        try {
            // [REVERT] Bỏ hẳn toàn bộ thử nghiệm PTY (script/python
            // pty.spawn) và biến TERM — quay lại đúng bản gốc ổn định
            // ban đầu: mở "bash -i" đơn giản, không PTY thật. Đánh đổi:
            // mất tính năng Tab-completion/mũi tên lịch sử lệnh khi gõ
            // tay (đã chấp nhận đổi lấy sự ổn định), nhưng Run/Report
            // (dùng sendCommand()) không hề bị ảnh hưởng bởi thay đổi
            // này — vẫn hoạt động y hệt như trước giờ.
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
                        final String rawChunk = new String(buffer, 0, charsRead);
                        // [SỬA] Lọc mã ANSI ngay khi đọc được — dùng bản
                        // đã lọc (cleanChunk) cho MỌI việc bên dưới, để
                        // hiển thị và kiểm tra prompt luôn khớp nhau.
                        final String cleanChunk = stripAnsi(rawChunk);

                        javafx.application.Platform.runLater(() -> onLog.accept(cleanChunk));

                        tailBuffer.append(cleanChunk);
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

    // ═══════════════════════════════════════════════════════════════
    //  [MỚI] Gửi dữ liệu THÔ — không tự thêm "\n" như sendCommand().
    //  Dùng để gửi từng phím một (1 ký tự, hoặc 1 chuỗi mã điều khiển
    //  như mũi tên "\u001B[A") xuống bash ngay lập tức, thay vì đợi
    //  gộp thành cả dòng rồi mới gửi 1 lần như trước.
    //  → Đây là điều kiện để Tab-completion / mũi tên lịch sử lệnh
    //  hoạt động, vì readline của bash cần nhận được TỪNG PHÍM ngay
    //  lúc gõ, không phải nguyên cụm sau khi gõ xong.
    // ═══════════════════════════════════════════════════════════════
    public static synchronized void sendRawInput(String data) {
        if (!sessionAlive || bashInput == null) return;
        bashInput.print(data);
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
        sessionAlive = false;

        // Bước 1 — Gửi "exit" nhẹ nhàng trước để tool tự thoát sạch
        try {
            if (bashInput != null) {
                bashInput.print("exit\n");  // thoát icc2_shell
                bashInput.flush();
                bashInput.print("exit\n");  // thoát bash
                bashInput.flush();
            }
        } catch (Exception e) {
            // Bỏ qua nếu pipe đã đóng
        }

        // Bước 2 — Chờ tối đa 2 giây cho process tự thoát
        if (bashProcess != null) {
            try {
                bashProcess.waitFor(2, java.util.concurrent.TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // Bước 3 — Force kill nếu vẫn còn sống sau 2 giây
        if (bashProcess != null && bashProcess.isAlive()) {
            bashProcess.destroyForcibly();
        }

        bashProcess = null;
        bashInput   = null;
    }

    // ═══════════════════════════════════════════════════════════════
    //  TCL SCRIPT — đọc khuôn mẫu, sửa biến, ghi file tạm
    // ═══════════════════════════════════════════════════════════════

    /**
     * Đọc file Tcl khuôn mẫu, thay 5 biến:
     *   step              = tên design step
     *   current_lib       = đường dẫn đầy đủ tới .nlib
     *   block_name        = tên block
     *   create_rp         = "Y" nếu gen report, "N" nếu không
     *   report_timing_rpt = đường dẫn file .rpt sẽ gen ra
     */
    public static String prepareTclScript(
        String  step,
        String  currentLib,
        String  blockName,
        String  reportPath,
        boolean generateReport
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

            // [SỬA] Thay set create_rp theo trạng thái checkbox
            // → Checkbox tích = "Y" → ICC2 sẽ chạy source $generate_rp để gen report
            // → Checkbox không tích = "N" → bỏ qua bước gen report
            content = content.replaceAll(
                "set\\s+create_rp\\s+\"[^\"]*\"",
                "set create_rp          \"" + (generateReport ? "Y" : "N") + "\""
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
            System.err.println("[ToolLauncher] Error loading file Tcl: " + e.getMessage());
            return null;
        }
    }

    /**
     * Mở ICC2 với database cụ thể + tuỳ chọn gen report
     *
     * [SỬA] Bỏ tham số viewReportPath ra khỏi hàm này
     * → Việc xem report giờ được xử lý riêng qua catReportFile()
     * → Tách bạch 2 chức năng: Run ICC2 và View Report độc lập nhau
     */
    public static void openIcc2WithDesign(
        String            step,
        String            currentLib,
        String            blockName,
        String            reportPath,
        boolean           generateReport,
        Consumer<String>  onLog,
        Runnable          onDone,
        Consumer<String>  onError
    ) {
        Thread thread = new Thread(() -> {
            try {
                javafx.application.Platform.runLater(() ->
                    onLog.accept("$ Preparing design script...\n")
                );

                // Bước 1: Tạo file Tcl tạm — truyền generateReport vào để set create_rp đúng
                String runtimeScript = prepareTclScript(
                    step, currentLib, blockName, reportPath, generateReport
                );
                if (runtimeScript == null) {
                    javafx.application.Platform.runLater(() ->
                        onError.accept("Không thể chuẩn bị file script Tcl.")
                    );
                    return;
                }

                javafx.application.Platform.runLater(() ->
                    onLog.accept("  Script ready: " + runtimeScript + "\n")
                );

                // Bước 2: Chạy ic — setup môi trường Synopsys
                sendCommand(AppConfig.getIcCommand());

                // Bước 3: Chạy icc2_shell -f file_tạm
                String fullCmd = AppConfig.getIcc2Command() + " -f " + runtimeScript;
                sendCommand(fullCmd);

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

    // ═══════════════════════════════════════════════════════════════
    //  REPORT — Cat nội dung file .rpt lên terminal
    // ═══════════════════════════════════════════════════════════════

    /**
     * [MỚI] Cat nội dung file report lên terminal — giống lệnh "cat file.rpt" trong bash
     *
     * Dùng cho 2 trường hợp:
     *   1. Sau khi Generate: cat file report vừa được ICC2 gen ra
     *   2. Browse file có sẵn: cat file .rpt đã chọn
     *
     * Kiểm tra file có tồn tại không trước khi cat
     * → Có: in header + cat + in footer
     * → Không: báo lỗi rõ ràng lên terminal
     *
     * @param reportPath Đường dẫn đầy đủ tới file .rpt cần xem
     */
    public static void catReportFile(String reportPath) {
        if (reportPath == null || reportPath.isEmpty()) return;

        File f = new File(reportPath);
        if (!f.exists()) {
            // File chưa tồn tại — có thể ICC2 chưa chạy xong hoặc đường dẫn sai
            sendCommand("echo '[ERROR] Report file not found: " + reportPath + "'");
            sendCommand("echo 'Hint: Run ICC2 first to generate the report, then click View Report.'");
            return;
        }

        // File tồn tại → cat lên terminal với header/footer để dễ đọc
        sendCommand("echo ''");
        sendCommand("echo '============================================================'");
        sendCommand("echo '  TIMING REPORT'");
        sendCommand("echo '  " + reportPath + "'");
        sendCommand("echo '============================================================'");
        sendCommand("cat \"" + reportPath + "\"");
        sendCommand("echo '============================================================'");
        sendCommand("echo '  END OF REPORT'");
        sendCommand("echo '============================================================'");
        sendCommand("echo ''");
    }
}