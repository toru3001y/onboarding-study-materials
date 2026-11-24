package com.example.permit.notice;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoticeLogServiceImpl implements NoticeLogService {

    private static final String INSERT = "insert into study_notice_log (receipt_no) values (?)";

    private final JdbcTemplate jdbc;
    private final TxProbe probe;

    public NoticeLogServiceImpl(JdbcTemplate jdbc, TxProbe probe) {
        this.jdbc = jdbc;
        this.probe = probe;
    }

    @Override
    @Transactional
    public void recordThenFailUnchecked(String receiptNo) {
        probe.record("recordThenFailUnchecked");
        jdbc.update(INSERT, receiptNo);
        throw new IllegalStateException("送信に失敗: " + receiptNo);
    }

    @Override
    @Transactional
    public void recordThenFailChecked(String receiptNo) throws NoticeSendException {
        probe.record("recordThenFailChecked");
        jdbc.update(INSERT, receiptNo);
        throw new NoticeSendException("送信に失敗: " + receiptNo);
    }

    @Override
    @Transactional(rollbackFor = NoticeSendException.class)
    public void recordThenFailCheckedWithRollbackFor(String receiptNo) throws NoticeSendException {
        probe.record("recordThenFailCheckedWithRollbackFor");
        jdbc.update(INSERT, receiptNo);
        throw new NoticeSendException("送信に失敗: " + receiptNo);
    }

    @Override
    @Transactional
    public void recordAllOrNothing(List<String> receiptNos) {
        probe.record("recordAllOrNothing");
        for (String no : receiptNos) {
            if ("BAD".equals(no)) {
                throw new IllegalArgumentException("不正な受付番号: " + no);
            }
            jdbc.update(INSERT, no);
        }
    }

    @Override
    public void importAll(List<String> receiptNos) {
        probe.record("importAll");
        this.recordAllOrNothing(receiptNos); // 自分自身のメソッドを直接呼ぶ
    }
}
