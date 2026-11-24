-- @Sql("data.sql")：テストクラスと同じパッケージ（com/example/permit/verify）のクラスパスから読む
INSERT INTO review_schedule (id, reviewer, review_date, status) VALUES
    (201, 'Sato',   '2026-12-07', 'SCHEDULED'),
    (202, 'Sato',   '2026-11-10', 'DONE'),
    (203, 'Suzuki', '2026-12-14', 'SCHEDULED');
