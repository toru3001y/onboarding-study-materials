package com.example.permit.review;

import java.util.List;

public interface ReviewService {

    /** 承認する。@ReviewerOnly は実装クラスのメソッドに付けている。 */
    String approve(String receiptNo);

    /** 却下する。@ReviewerOnly はこのインターフェースのメソッドにだけ付けている。 */
    @ReviewerOnly("却下")
    String reject(String receiptNo);

    /** 状態を返す。"R-" で始まらない受付番号なら IllegalArgumentException。 */
    String status(String receiptNo);

    /** まとめて承認する。実装の中で this.approve(...) を呼ぶ。 */
    List<String> approveAll(List<String> receiptNos);
}
