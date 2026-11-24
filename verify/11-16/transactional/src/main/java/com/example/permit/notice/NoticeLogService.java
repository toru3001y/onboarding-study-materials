package com.example.permit.notice;

import java.util.List;

/** 通知の送信記録（study_notice_log）を書く。 */
public interface NoticeLogService {

    /** 1行書いてから、非検査例外（IllegalStateException）を投げる。 */
    void recordThenFailUnchecked(String receiptNo);

    /** 1行書いてから、検査例外（NoticeSendException）を投げる。 */
    void recordThenFailChecked(String receiptNo) throws NoticeSendException;

    /** 1行書いてから検査例外を投げる。rollbackFor を指定している。 */
    void recordThenFailCheckedWithRollbackFor(String receiptNo) throws NoticeSendException;

    /** 全件書く。"BAD" があれば IllegalArgumentException。@Transactional 付き。 */
    void recordAllOrNothing(List<String> receiptNos);

    /** @Transactional なし。中で this.recordAllOrNothing(...) を呼ぶ。 */
    void importAll(List<String> receiptNos);
}
