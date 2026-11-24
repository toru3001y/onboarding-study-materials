package com.example.permit.review;

import org.springframework.stereotype.Component;

/** インターフェースを実装していない Bean。 */
@Component
public class NoticeWriter {

    @ReviewerOnly("通知書の作成")
    public String write(String receiptNo) {
        return "通知書 " + receiptNo;
    }

    /** final のメソッド。CGLIB のサブクラスでは上書きできない。 */
    @ReviewerOnly("通知書の再作成")
    public final String rewrite(String receiptNo) {
        return "通知書（再） " + receiptNo;
    }
}
