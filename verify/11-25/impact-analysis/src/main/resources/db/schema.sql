-- 審査予定（この verify では DB に流さない。影響範囲の洗い出しの例として置いている）
CREATE TABLE review_schedule (
    id          integer PRIMARY KEY,
    reviewer    text    NOT NULL,
    review_date date    NOT NULL,
    status      text    NOT NULL
                CHECK (status IN ('PLANNED', 'CONFIRMED', 'DONE'))
);

-- 終わっていない審査予定を、審査日で探す（JdbcReviewScheduleRepository#findActive）
CREATE INDEX review_schedule_active_idx
    ON review_schedule (review_date)
 WHERE status IN ('PLANNED', 'CONFIRMED');
