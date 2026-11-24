SET search_path TO verify_1124;

-- 2-1 状態別の件数
SELECT status, count(*) AS schedules
  FROM review_schedule
 GROUP BY status
 ORDER BY status;

-- 2-2 審査員ごとの件数：count(*) は結合で作られた行を数える。count(s.id) は NULL を数えない
SELECT r.name, count(*) AS count_star, count(s.id) AS count_id
  FROM reviewer r
  LEFT JOIN review_schedule s ON s.reviewer_id = r.id
 GROUP BY r.id, r.name
 ORDER BY r.id;

-- 2-3 FILTER：状態ごとの件数を1行に横に並べる
SELECT r.name,
       count(s.id) FILTER (WHERE s.status = 'SCHEDULED') AS scheduled,
       count(s.id) FILTER (WHERE s.status = 'DONE')      AS done,
       count(s.id) FILTER (WHERE s.status = 'CANCELLED') AS cancelled
  FROM reviewer r
  LEFT JOIN review_schedule s ON s.reviewer_id = r.id
 GROUP BY r.id, r.name
 ORDER BY r.id;

-- 2-4 HAVING：集計した結果で絞る（2件以上の審査員）
SELECT r.name, count(s.id) AS schedules
  FROM reviewer r
  LEFT JOIN review_schedule s ON s.reviewer_id = r.id
 GROUP BY r.id, r.name
HAVING count(s.id) >= 2
 ORDER BY r.id;

-- 2-5 対象が0行のときの count と sum：count は 0、sum は NULL
SELECT count(*) AS count_star, count(id) AS count_id, sum(id) AS sum_id, coalesce(sum(id), 0) AS sum_or_zero
  FROM review_schedule
 WHERE status = 'NO_SUCH_STATUS';

-- 2-6 GROUP BY では、0件のグループの行は作られない
SELECT status, count(*)
  FROM review_schedule
 WHERE status IN ('SCHEDULED', 'NO_SUCH_STATUS')
 GROUP BY status;
