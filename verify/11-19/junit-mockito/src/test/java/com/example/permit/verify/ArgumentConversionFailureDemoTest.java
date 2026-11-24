package com.example.permit.verify;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * 引数の変換に失敗するテスト。既定の mvn test では動かない。
 * mvn -B test -P failure-demo で動かし、出力を log/mvn-test-failure-demo.log に残した。
 */
@Tag("failure-demo")
class ArgumentConversionFailureDemoTest {

    @ParameterizedTest
    @CsvSource({ "DOCUMENT, " })
    void 空の列をintで受け取る(String kind, int days) {
        System.out.println("[conversion] " + kind + ", " + days);
    }

    @ParameterizedTest
    @CsvSource({ "2026-11-31" })
    void ありえない日付をLocalDateで受け取る(LocalDate date) {
        System.out.println("[conversion] " + date);
    }
}
