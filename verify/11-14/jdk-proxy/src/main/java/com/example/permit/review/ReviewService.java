package com.example.permit.review;

import java.util.List;

/** 審査の操作。プロキシはこのインターフェースを実装する。 */
public interface ReviewService {

    /** 承認する。インターフェースのメソッドに @ReviewerOnly を付けている。 */
    @ReviewerOnly("承認")
    String approve(String receiptNo);

    /** 却下する。@ReviewerOnly は実装クラスのメソッドにだけ付けている。 */
    String reject(String receiptNo);

    /** 状態を返す。存在しない受付番号なら IllegalArgumentException。 */
    String status(String receiptNo);

    /** まとめて承認する。実装の中で this.approve(...) を呼ぶ。 */
    List<String> approveAll(List<String> receiptNos);
}
