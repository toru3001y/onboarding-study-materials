package com.example.permit.verify;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;

/** テストインスタンスがいくつ作られるか。既定（PER_METHOD）と PER_CLASS を比べる。 */
class PerClassLifecycleTest {

    static void log(String event) {
        System.out.println("[instance] " + event);
    }

    @Nested
    class 既定のPER_METHOD {
        private int calls;

        既定のPER_METHOD() {
            log("PER_METHOD: new（identityHashCode=" + System.identityHashCode(this) + "）");
        }

        @Test
        void テスト1() {
            calls++;
            log("PER_METHOD: テスト1 calls=" + calls + "（identityHashCode=" + System.identityHashCode(this) + "）");
        }

        @Test
        void テスト2() {
            calls++;
            log("PER_METHOD: テスト2 calls=" + calls + "（identityHashCode=" + System.identityHashCode(this) + "）");
        }
    }

    @Nested
    @TestInstance(Lifecycle.PER_CLASS)
    class PER_CLASS {
        private int calls;

        PER_CLASS() {
            log("PER_CLASS: new（identityHashCode=" + System.identityHashCode(this) + "）");
        }

        // PER_CLASS なら、@BeforeAll を static でないメソッドに書ける（ユーザーガイド 2.11）
        @BeforeAll
        void beforeAllNonStatic() {
            log("PER_CLASS: static でない @BeforeAll（identityHashCode=" + System.identityHashCode(this) + "）");
        }

        @Test
        void テスト1() {
            calls++;
            log("PER_CLASS: テスト1 calls=" + calls + "（identityHashCode=" + System.identityHashCode(this) + "）");
        }

        @Test
        void テスト2() {
            calls++;
            log("PER_CLASS: テスト2 calls=" + calls + "（identityHashCode=" + System.identityHashCode(this) + "）");
        }
    }

}
