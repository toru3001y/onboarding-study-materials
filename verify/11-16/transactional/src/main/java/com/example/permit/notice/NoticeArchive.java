package com.example.permit.notice;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** インターフェースを実装していない Service。 */
@Service
public class NoticeArchive {

    private static final String INSERT = "insert into study_notice_log (receipt_no) values (?)";

    private final JdbcTemplate jdbc;
    private final TxProbe probe;

    public NoticeArchive(JdbcTemplate jdbc, TxProbe probe) {
        this.jdbc = jdbc;
        this.probe = probe;
    }

    @Transactional
    public void archiveThenFail(String receiptNo) {
        probe.record("archiveThenFail");
        jdbc.update(INSERT, receiptNo);
        throw new IllegalStateException("保管に失敗: " + receiptNo);
    }

    /** public でないメソッドに @Transactional を付けた。 */
    @Transactional
    void archiveThenFailPackagePrivate(String receiptNo) {
        probe.record("archiveThenFailPackagePrivate");
        jdbc.update(INSERT, receiptNo);
        throw new IllegalStateException("保管に失敗: " + receiptNo);
    }
}
