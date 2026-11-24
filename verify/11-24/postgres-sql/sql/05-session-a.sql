-- 5 セッション A：104 を更新し、コミットせずに 4 秒待ってからコミットする
SET search_path TO verify_1124;
SHOW transaction_isolation;
BEGIN;
SELECT 'A ' || to_char(clock_timestamp(), 'HH24:MI:SS.MS') || ' UPDATE 104 -> DONE (not committed)' AS step;
UPDATE review_schedule SET status = 'DONE' WHERE id = 104;
SELECT status AS a_sees_own_update FROM review_schedule WHERE id = 104;
SELECT pg_sleep(4);
SELECT 'A ' || to_char(clock_timestamp(), 'HH24:MI:SS.MS') || ' COMMIT' AS step;
COMMIT;
