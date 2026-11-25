package com.example.permit.verify;

import java.nio.charset.Charset;

import org.junit.jupiter.api.Test;

/** テストを動かす JVM（surefire が起動する JVM）の既定の文字コードを記録する。@Sql の文字コードの指定の理由。 */
class EnvironmentTest {

    @Test
    void 既定の文字コード() {
        System.out.println("[env] Charset.defaultCharset()=" + Charset.defaultCharset()
                + ", file.encoding=" + System.getProperty("file.encoding")
                + ", java.version=" + System.getProperty("java.version"));
    }
}
