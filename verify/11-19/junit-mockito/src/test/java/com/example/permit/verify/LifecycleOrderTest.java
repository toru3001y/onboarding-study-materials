package com.example.permit.verify;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** 外側と @Nested の内側で、ライフサイクルメソッドとコンストラクタがどの順に呼ばれるか。 */
class LifecycleOrderTest {

    private static final AtomicInteger OUTER_COUNT = new AtomicInteger();
    private static final AtomicInteger INNER_COUNT = new AtomicInteger();
    private static final AtomicInteger DEEPEST_COUNT = new AtomicInteger();

    static void log(String event) {
        System.out.println("[lifecycle] " + event);
    }

    private final String name = "外側#" + OUTER_COUNT.incrementAndGet();

    LifecycleOrderTest() {
        log("new " + name);
    }

    @BeforeAll
    static void outerBeforeAll() {
        log("外側 @BeforeAll");
    }

    @AfterAll
    static void outerAfterAll() {
        log("外側 @AfterAll");
    }

    @BeforeEach
    void outerBeforeEach() {
        log("外側 @BeforeEach（" + name + "）");
    }

    @AfterEach
    void outerAfterEach() {
        log("外側 @AfterEach（" + name + "）");
    }

    @Test
    void 外側のテスト() {
        log("外側のテスト（" + name + "）");
    }

    @Nested
    class 内側 {

        private final String innerName = "内側#" + INNER_COUNT.incrementAndGet();

        内側() {
            log("new " + innerName + "（外側のインスタンスは " + name + "）");
        }

        // Java 16 以降は、@Nested のクラスにも static の @BeforeAll・@AfterAll を書ける（ユーザーガイド 2.12）
        @BeforeAll
        static void innerBeforeAll() {
            log("内側 @BeforeAll");
        }

        @AfterAll
        static void innerAfterAll() {
            log("内側 @AfterAll");
        }

        @BeforeEach
        void innerBeforeEach() {
            log("内側 @BeforeEach（" + innerName + "）");
        }

        @AfterEach
        void innerAfterEach() {
            log("内側 @AfterEach（" + innerName + "）");
        }

        @Test
        void 内側のテスト() {
            log("内側のテスト（" + innerName + "）");
        }

        @Nested
        class さらに内側 {

            private final String deepestName = "さらに内側#" + DEEPEST_COUNT.incrementAndGet();

            さらに内側() {
                log("new " + deepestName + "（外側のインスタンスは " + innerName + "）");
            }

            @BeforeEach
            void deepestBeforeEach() {
                log("さらに内側 @BeforeEach（" + deepestName + "）");
            }

            @AfterEach
            void deepestAfterEach() {
                log("さらに内側 @AfterEach（" + deepestName + "）");
            }

            @Test
            void さらに内側のテスト() {
                log("さらに内側のテスト（" + deepestName + "）");
            }
        }
    }
}
