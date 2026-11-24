SET search_path TO verify_1124;

-- 更新系はすべてトランザクションの中で試し、最後に ROLLBACK で戻す
BEGIN;

-- 4-1 INSERT ... RETURNING：入った行が返る
INSERT INTO review_schedule_event (id, schedule_id, status, changed_at)
VALUES (8, 101, 'DONE', '2026-12-07 16:00')
RETURNING id, schedule_id, status;

-- 4-2 UPDATE ... RETURNING：返るのは更新後の値
UPDATE review_schedule
   SET status = 'DONE'
 WHERE id = 101
RETURNING id, status;

-- 4-3 WITH で更新前と更新後を並べる：同じスナップショットで動くので、before は更新前の値を読む
WITH before AS (
         SELECT id, review_date FROM review_schedule WHERE id = 104
     ),
     after AS (
         UPDATE review_schedule SET review_date = review_date + 7 WHERE id = 104
         RETURNING id, review_date
     )
SELECT b.id, b.review_date AS before_date, a.review_date AS after_date
  FROM before b JOIN after a USING (id);

-- 4-4 DELETE ... RETURNING：消した行の内容が返る
DELETE FROM review_schedule_event
 WHERE id = 8
RETURNING id, schedule_id, status;

-- 4-5 WHERE を付け忘れた UPDATE：すべての行が更新される（UPDATE のあとに出る件数を見る）
UPDATE review_schedule SET status = 'CANCELLED';
SELECT status, count(*) FROM review_schedule GROUP BY status;

ROLLBACK;

-- 4-6 ROLLBACK のあと：元に戻っている
SELECT id, review_date, status FROM review_schedule ORDER BY id;
SELECT count(*) AS events FROM review_schedule_event;
