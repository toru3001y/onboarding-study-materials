SET search_path TO verify_1124;

-- 1-1 INNER JOIN：審査員が未割り当ての 105 は出ない
SELECT s.id, s.status, r.name
  FROM review_schedule s
  JOIN reviewer r ON r.id = s.reviewer_id
 ORDER BY s.id;

-- 1-2 LEFT JOIN：105 も出て、name は NULL
SELECT s.id, s.status, r.name
  FROM review_schedule s
  LEFT JOIN reviewer r ON r.id = s.reviewer_id
 ORDER BY s.id;

-- 1-3 審査員ごとの「予定」の審査。条件を ON に書く：予定のない Tanaka も残る
SELECT r.name, s.id, s.status
  FROM reviewer r
  LEFT JOIN review_schedule s ON s.reviewer_id = r.id AND s.status = 'SCHEDULED'
 ORDER BY r.id, s.id;

-- 1-4 同じ条件を WHERE に書く：結合のあとで絞るので、s.status が NULL の Tanaka が消える
SELECT r.name, s.id, s.status
  FROM reviewer r
  LEFT JOIN review_schedule s ON s.reviewer_id = r.id
 WHERE s.status = 'SCHEDULED'
 ORDER BY r.id, s.id;
