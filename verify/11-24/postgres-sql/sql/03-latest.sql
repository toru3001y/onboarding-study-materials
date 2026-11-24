SET search_path TO verify_1124;

-- 3-1 同着の確認：同じ予定で changed_at が同じ履歴
SELECT schedule_id, changed_at, count(*) AS events
  FROM review_schedule_event
 GROUP BY schedule_id, changed_at
HAVING count(*) > 1;

-- 3-2 DISTINCT ON：予定ごとに最新の履歴1行。同着は id の大きいほうを最新とする
SELECT DISTINCT ON (schedule_id) schedule_id, id AS event_id, status, changed_at, note
  FROM review_schedule_event
 ORDER BY schedule_id, changed_at DESC, id DESC;

-- 3-3 row_number()：同じ結果を窓関数で
SELECT schedule_id, event_id, status, changed_at, note
  FROM (SELECT schedule_id, id AS event_id, status, changed_at, note,
               row_number() OVER (PARTITION BY schedule_id ORDER BY changed_at DESC, id DESC) AS rn
          FROM review_schedule_event) e
 WHERE rn = 1
 ORDER BY schedule_id;

-- 3-4 予定の一覧に最新の履歴を付ける（履歴のない 105 も残す）
SELECT s.id, s.status AS schedule_status, latest.status AS latest_event_status, latest.changed_at
  FROM review_schedule s
  LEFT JOIN (SELECT DISTINCT ON (schedule_id) schedule_id, status, changed_at
               FROM review_schedule_event
              ORDER BY schedule_id, changed_at DESC, id DESC) latest
         ON latest.schedule_id = s.id
 ORDER BY s.id;

-- 3-5 DISTINCT ON の式が ORDER BY の先頭と合わないとエラーになる
\set ON_ERROR_STOP off
SELECT DISTINCT ON (schedule_id) schedule_id, id, changed_at
  FROM review_schedule_event
 ORDER BY changed_at DESC, schedule_id;
\set ON_ERROR_STOP on
