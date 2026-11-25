package com.example.loan.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.sql.SQLException;

import org.junit.jupiter.api.Test;

import com.example.loan.service.LoanServiceException;
import com.example.loan.web.LoanController;

/** 11/11 午前の資料の2・3・5節の実測。[n-m] は資料の節の番号。 */
class ExceptionChainTest {

    static void printStackTrace(String no, Throwable e) {
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));
        System.out.println("[" + no + "] ---- printStackTrace ここから ----");
        System.out.print(sw);
        System.out.println("[" + no + "] ---- printStackTrace ここまで ----");
    }

    // ---- 2. 包み直して投げる ----

    @Test
    void 三層で包み直したときのスタックトレース() {
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> new LoanController().show(99));
        printStackTrace("2-1", e);
        assertEquals(LoanServiceException.class, e.getCause().getClass());
        assertEquals(SQLException.class, e.getCause().getCause().getClass());
    }

    @Test
    void 原因だけを渡すコンストラクタのメッセージ() {
        SQLException cause = new SQLException("connection refused", "08001");
        RuntimeException withMessage = new RuntimeException("取得できない", cause);
        RuntimeException causeOnly = new RuntimeException(cause);
        System.out.println("[2-2] new RuntimeException(\"取得できない\", cause).getMessage() = " + withMessage.getMessage());
        System.out.println("[2-2] new RuntimeException(cause).getMessage() = " + causeOnly.getMessage());
        assertEquals("取得できない", withMessage.getMessage());
        assertEquals(cause.toString(), causeOnly.getMessage());
    }

    @Test
    void uncheckedの例外は包まれずにそのまま上がる() {
        ArrayIndexOutOfBoundsException e = assertThrows(ArrayIndexOutOfBoundsException.class,
                () -> new LoanController().show(5));
        printStackTrace("2-3", e);
    }

    // ---- 3. 大元の原因を探す ----

    @Test
    void 原因をたどって一番奥を見る() {
        Throwable e = assertThrows(IllegalStateException.class, () -> new LoanController().show(99));
        int depth = 0;
        StringBuilder chain = new StringBuilder();
        Throwable root = e;
        while (true) {
            chain.append("\n  ").append(depth).append(": ").append(root);
            if (root.getCause() == null) {
                break;
            }
            root = root.getCause();
            depth++;
        }
        System.out.println("[3-1] getCause() の連鎖:" + chain);
        System.out.println("[3-1] 一番奥の原因の最初のフレーム = " + root.getStackTrace()[0]);
        assertEquals(2, depth);
    }

    // ---- 5. 間違えやすい点 ----

    @Test
    void 原因を付けずに包み直すと連鎖が切れる() {
        LoanServiceException e = assertThrows(LoanServiceException.class,
                () -> new LoanController().showWithoutCause(99));
        printStackTrace("5-1", e);
        assertNull(e.getCause());
    }

    @Test
    void 握りつぶすと別の場所で失敗する() {
        NullPointerException e = assertThrows(NullPointerException.class,
                () -> new LoanController().showSwallowing(99));
        printStackTrace("5-2", e);
    }
}
