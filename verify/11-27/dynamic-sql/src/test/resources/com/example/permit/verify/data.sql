-- 12件。審査日の同じ行（12/01・12/03・12/05）がある。名前に _ % \ を含む行がある（2・5・7）。
-- id の順に INSERT する（ORDER BY のない SELECT の順番を見る 5節で使う）。
INSERT INTO review_schedule (id, reviewer, review_date, status, created_at) VALUES
    (1,  '山田一郎',   DATE '2026-12-01', 'PLANNED',   TIMESTAMP '2026-11-20 09:00:00'),
    (2,  '鈴木_花子',  DATE '2026-12-01', 'CONFIRMED', TIMESTAMP '2026-11-20 13:30:00'),
    (3,  '鈴木花子',   DATE '2026-12-02', 'PLANNED',   TIMESTAMP '2026-11-21 00:00:00'),
    (4,  '佐藤次郎',   DATE '2026-12-03', 'DONE',      TIMESTAMP '2026-11-21 17:45:00'),
    (5,  '100%田中',   DATE '2026-12-03', 'PLANNED',   TIMESTAMP '2026-11-22 10:00:00'),
    (6,  '高橋三郎',   DATE '2026-12-04', 'CONFIRMED', TIMESTAMP '2026-11-23 10:00:00'),
    (7,  '伊藤\四郎',  DATE '2026-12-05', 'PLANNED',   TIMESTAMP '2026-11-24 10:00:00'),
    (8,  '渡辺五郎',   DATE '2026-12-05', 'PLANNED',   TIMESTAMP '2026-11-25 10:00:00'),
    (9,  '山本六郎',   DATE '2026-12-06', 'DONE',      TIMESTAMP '2026-11-26 10:00:00'),
    (10, '中村七郎',   DATE '2026-12-07', 'PLANNED',   TIMESTAMP '2026-11-27 10:00:00'),
    (11, '小林八郎',   DATE '2026-12-08', 'CONFIRMED', TIMESTAMP '2026-11-28 10:00:00'),
    (12, '加藤九郎',   DATE '2026-12-10', 'PLANNED',   TIMESTAMP '2026-11-29 10:00:00');
