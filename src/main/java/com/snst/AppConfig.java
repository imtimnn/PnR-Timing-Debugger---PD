/**
 * Đọc config từ file config.properties
 *
 * @since   1.0.0
 * @package com.snst
 */
package com.snst;

import java.io.InputStream;
import java.util.Properties;

public class AppConfig {

    private static final Properties props = new Properties();

    // Tự động load khi class được dùng lần đầu
    static {
        try {
            InputStream is = AppConfig.class
                .getResourceAsStream("/config.properties");
            if (is == null) {
                System.err.println("[AppConfig] KHÔNG TÌM THẤY config.properties!");
            } else {
                props.load(is);
                System.out.println("[AppConfig] Load thành công!");
                System.out.println("[AppConfig] app.mode = " + props.getProperty("app.mode"));
                System.out.println("[AppConfig] dev.tool.ic = " + props.getProperty("dev.tool.ic"));
                System.out.println("[AppConfig] dev.tool.primetime = " + props.getProperty("dev.tool.primetime"));
            }
        } catch (Exception e) {
            System.err.println("[AppConfig] Lỗi: " + e.getMessage());
        }
    }

    /**
     * Lấy giá trị theo key
     */
    public static String get(String key) {
        return props.getProperty(key, "");
    }

    /**
     * Kiểm tra đang chạy chế độ dev không
     */
    public static boolean isDevMode() {
        return "dev".equals(get("app.mode"));
    }

    /**
     * Lấy lệnh ic phù hợp với môi trường
     */
    public static String getIcCommand() {
        return isDevMode() ? get("dev.tool.ic") : get("tool.ic");
    }

    /**
     * Lấy lệnh pt_shell phù hợp với môi trường
     */
    public static String getIcc2Command() {
        return isDevMode() ? get("dev.tool.icc2") : get("tool.icc2");
    }

    /**
 * Lấy đường dẫn file Tcl khuôn mẫu (gốc, không đổi)
 */
public static String getTclTemplatePath() {
    return isDevMode() ? get("dev.tcl.template") : get("tcl.template");
}

    /**
     * Lấy đường dẫn file Tcl tạm (sẽ bị ghi đè mỗi lần Run)
     */
    public static String getTclRuntimePath() {
        return isDevMode() ? get("dev.tcl.runtime") : get("tcl.runtime");
    }
}