import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.ToolFactory;
import org.eclipse.jdt.core.formatter.CodeFormatter;
import org.eclipse.jdt.core.formatter.DefaultCodeFormatterConstants;
import org.eclipse.jface.text.Document;
import org.eclipse.text.edits.TextEdit;

/**
 * Eclipse の Java フォーマッタ（JDT の CodeFormatter）で、ファイル全体を整形する。
 * Eclipse の画面の Ctrl+Shift+F の代わりに使う。設定は、Eclipse の既定値に、
 * 引数で渡した prefs ファイルの org.eclipse.jdt.core.formatter.* を重ねたもの。
 *
 * 使い方（run.sh から呼ぶ）:
 *   java -cp <Eclipse の plugins の jar> FormatWithWorkspaceSettings.java <prefs> <入力> <出力>
 */
public class FormatWithWorkspaceSettings {

    public static void main(String[] args) throws Exception {
        Properties prefs = new Properties();
        try (InputStream in = Files.newInputStream(Path.of(args[0]))) {
            prefs.load(in);
        }
        Map<String, String> options = new HashMap<>(DefaultCodeFormatterConstants.getEclipseDefaultSettings());
        int overridden = 0;
        for (String key : prefs.stringPropertyNames()) {
            if (key.startsWith("org.eclipse.jdt.core.formatter.")) {
                options.put(key, prefs.getProperty(key));
                overridden++;
            }
        }
        options.put(JavaCore.COMPILER_SOURCE, "17");
        options.put(JavaCore.COMPILER_COMPLIANCE, "17");
        options.put(JavaCore.COMPILER_CODEGEN_TARGET_PLATFORM, "17");

        System.out.println("formatter keys from prefs: " + overridden);
        for (String key : new String[] {
                DefaultCodeFormatterConstants.FORMATTER_TAB_CHAR,
                DefaultCodeFormatterConstants.FORMATTER_TAB_SIZE,
                DefaultCodeFormatterConstants.FORMATTER_INDENTATION_SIZE,
                DefaultCodeFormatterConstants.FORMATTER_LINE_SPLIT }) {
            System.out.println(key + "=" + options.get(key)
                    + " (Eclipse default: " + DefaultCodeFormatterConstants.getEclipseDefaultSettings().get(key) + ")");
        }

        String source = Files.readString(Path.of(args[1]));
        CodeFormatter formatter = ToolFactory.createCodeFormatter(options);
        TextEdit edit = formatter.format(CodeFormatter.K_COMPILATION_UNIT | CodeFormatter.F_INCLUDE_COMMENTS,
                source, 0, source.length(), 0, "\n");
        if (edit == null) {
            throw new IllegalStateException("整形できませんでした（構文エラー）: " + args[1]);
        }
        Document document = new Document(source);
        edit.apply(document);
        Files.writeString(Path.of(args[2]), document.get());
        System.out.println("formatted: " + args[1] + " -> " + args[2]);
    }
}
