-- 5 セッション B：A が更新してコミットする前に、同じ行を読む・更新する
SET search_path TO verify_1124;
SHOW transaction_isolation;
SELECT pg_sleep(1);  -- A の UPDATE が先に走るのを待つ
BEGIN;
-- 5-1 A が未コミットの間に SELECT：待たずに、コミット済みの値を読む
SELECT 'B ' || to_char(clock_timestamp(), 'HH24:MI:SS.MS') || ' SELECT' AS step;
SELECT id, status AS b_sees FROM review_schedule WHERE id = 104;
-- 5-2 同じ行を「SCHEDULED なら CANCELLED にする」UPDATE：A のコミットまで待つ。
--     待ったあと、更新後の行で WHERE を評価し直す
SELECT 'B ' || to_char(clock_timestamp(), 'HH24:MI:SS.MS') || ' UPDATE start' AS step;
UPDATE review_schedule SET status = 'CANCELLED' WHERE id = 104 AND status = 'SCHEDULED'
RETURNING id, status;
SELECT 'B ' || to_char(clock_timestamp(), 'HH24:MI:SS.MS') || ' UPDATE end' AS step;
-- 5-3 同じトランザクションの中でも、次の SELECT は A のコミット後の値を読む
SELECT id, status AS b_sees_after FROM review_schedule WHERE id = 104;
COMMIT;
