package com.example.loan.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/** 11/11 午前の資料の4節（try-with-resources と suppressed 例外）の実測。 */
class TryWithResourcesTest {

    /** close したことを記録するリソース。failOnClose なら close で例外を投げる。 */
    static final class Res implements AutoCloseable {
        private final String name;
        private final List<String> log;
        private final boolean failOnClose;

        Res(String name, List<String> log, boolean failOnOpen, boolean failOnClose) {
            if (failOnOpen) {
                log.add("open " + name + " 失敗");
                throw new IllegalStateException("open " + name + " に失敗");
            }
            this.name = name;
            this.log = log;
            this.failOnClose = failOnClose;
            log.add("open " + name);
        }

        static Res ok(String name, List<String> log) {
            return new Res(name, log, false, false);
        }

        @Override
        public void close() {
            log.add("close " + name);
            if (failOnClose) {
                throw new IllegalStateException("close " + name + " に失敗");
            }
        }
    }

    @Test
    void closeは作った順の逆() {
        List<String> log = new ArrayList<>();
        try (Res a = Res.ok("A", log); Res b = Res.ok("B", log)) {
            log.add("本体");
        }
        System.out.println("[4-1] " + log);
        assertEquals(List.of("open A", "open B", "本体", "close B", "close A"), log);
    }

    @Test
    void 本体とcloseの両方で失敗する() {
        List<String> log = new ArrayList<>();
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> {
            try (Res a = new Res("A", log, false, true); Res b = new Res("B", log, false, true)) {
                log.add("本体");
                throw new IllegalStateException("本体で失敗");
            }
        });
        System.out.println("[4-2] " + log);
        System.out.println("[4-2] 投げられた例外 = " + e + ", getSuppressed() = " + Arrays.toString(e.getSuppressed()));
        ExceptionChainTest.printStackTrace("4-2", e);
        assertEquals("本体で失敗", e.getMessage());
        assertEquals(2, e.getSuppressed().length);
    }

    @Test
    void 二つ目のリソースの初期化で失敗する() {
        List<String> log = new ArrayList<>();
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> {
            try (Res a = Res.ok("A", log); Res b = new Res("B", log, true, false)) {
                log.add("本体");
            }
        });
        System.out.println("[4-3] " + log + " -> " + e);
        assertEquals(List.of("open A", "open B 失敗", "close A"), log);
    }

    @Test
    void catchとfinallyはcloseのあと() {
        List<String> log = new ArrayList<>();
        try (Res a = Res.ok("A", log)) {
            log.add("本体");
            throw new IllegalStateException("本体で失敗");
        } catch (IllegalStateException e) {
            log.add("catch");
        } finally {
            log.add("finally");
        }
        System.out.println("[4-4] " + log);
        assertEquals(List.of("open A", "本体", "close A", "catch", "finally"), log);
    }

    /** 比較：finally で close する昔の書き方。close の例外で本体の例外が消える。 */
    @Test
    void finallyでcloseすると本体の例外が消える() {
        List<String> log = new ArrayList<>();
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> {
            Res a = new Res("A", log, false, true);
            try {
                log.add("本体");
                throw new IllegalStateException("本体で失敗");
            } finally {
                a.close();
            }
        });
        System.out.println("[4-5] " + log + " -> 投げられた例外 = " + e + ", getSuppressed() = " + Arrays.toString(e.getSuppressed()));
        assertEquals("close A に失敗", e.getMessage());
    }
}
