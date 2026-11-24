package com.example.permit.review.support;

import java.util.Optional;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

/**
 * テストごとの結果を「[結果] 成功 v1 BadAssertionTest#表示名」の形で標準出力に出す。
 * surefire のログには失敗したテストしか並ばないので、通ったテスト（＝見逃したテスト）も並べるために使う。
 * junit-platform.properties と META-INF/services で、すべてのテストクラスに自動で付く。
 */
public class ResultLogger implements TestWatcher {

    @Override
    public void testSuccessful(ExtensionContext context) {
        print("成功", context, null);
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        print("失敗", context, cause);
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        print("中断", context, cause);
    }

    @Override
    public void testDisabled(ExtensionContext context, Optional<String> reason) {
        print("無効", context, null);
    }

    private static void print(String result, ExtensionContext context, Throwable cause) {
        Class<?> testClass = context.getRequiredTestClass();
        String pkg = testClass.getPackageName();
        String viewpoint = pkg.substring(pkg.lastIndexOf('.') + 1);
        String line = "[結果] " + result + " " + viewpoint + " " + testClass.getSimpleName() + "#" + context.getDisplayName();
        if (cause != null) {
            String message = String.valueOf(cause.getMessage()).lines().findFirst().orElse("");
            line += " ← " + cause.getClass().getSimpleName() + ": " + message;
        }
        System.out.println(line);
    }
}
