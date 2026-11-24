-- 11/24 午前の資料で使う3つのテーブルと初期データ。
-- study データベースのスキーマ verify_1124 に作る（public には触らない）。何度流しても同じ状態になる。
DROP SCHEMA IF EXISTS verify_1124 CASCADE;
CREATE SCHEMA verify_1124;
SET search_path TO verify_1124;

CREATE TABLE reviewer (
    id   integer PRIMARY KEY,
    name text    NOT NULL
);

CREATE TABLE review_schedule (
    id          integer PRIMARY KEY,
    reviewer_id integer REFERENCES reviewer (id),  -- NULL は審査員が未割り当て
    review_date date    NOT NULL,
    status      text    NOT NULL                   -- SCHEDULED / DONE / CANCELLED
);

CREATE TABLE review_schedule_event (
    id          integer   PRIMARY KEY,
    schedule_id integer   NOT NULL REFERENCES review_schedule (id),
    status      text      NOT NULL,
    changed_at  timestamp NOT NULL,
    note        text
);

INSERT INTO reviewer (id, name) VALUES
    (1, 'Sato'),
    (2, 'Suzuki'),
    (3, 'Tanaka');   -- 審査予定が1件もない

INSERT INTO review_schedule (id, reviewer_id, review_date, status) VALUES
    (101, 1,    '2026-12-07', 'SCHEDULED'),
    (102, 1,    '2026-11-10', 'DONE'),
    (103, 2,    '2026-11-20', 'CANCELLED'),
    (104, 2,    '2026-12-14', 'SCHEDULED'),
    (105, NULL, '2026-12-21', 'SCHEDULED');  -- 審査員が未割り当て。履歴もない

INSERT INTO review_schedule_event (id, schedule_id, status, changed_at, note) VALUES
    (1, 101, 'SCHEDULED', '2026-11-01 09:00', NULL),
    (2, 102, 'SCHEDULED', '2026-11-01 09:00', NULL),
    (3, 102, 'DONE',      '2026-11-10 17:00', NULL),
    (4, 103, 'SCHEDULED', '2026-11-02 10:00', NULL),
    (5, 103, 'CANCELLED', '2026-11-05 15:30', 'reviewer unavailable'),
    (6, 104, 'SCHEDULED', '2026-11-02 10:00', NULL),
    (7, 104, 'SCHEDULED', '2026-11-02 10:00', 'date fixed');  -- 6 と同じ日時（同着）

SELECT 'reviewer' AS table_name, count(*) FROM reviewer
UNION ALL SELECT 'review_schedule', count(*) FROM review_schedule
UNION ALL SELECT 'review_schedule_event', count(*) FROM review_schedule_event;
