package com.example.permit.verify;

import org.junit.jupiter.api.Test;

/** 内側のクラスに @Nested を付け忘れると、そのテストは動くか。 */
class NestedForgottenTest {

    @Test
    void 外側のテスト() {
        System.out.println("[nested-forgotten] 外側のテストが動いた");
    }

    // @Nested を付け忘れた
    class 内側 {

        @Test
        void 内側のテスト() {
            System.out.println("[nested-forgotten] 内側のテストが動いた");
        }
    }
}
