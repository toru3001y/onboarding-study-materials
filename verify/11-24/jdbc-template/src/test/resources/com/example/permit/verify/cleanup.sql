-- テストのトランザクションを使わないテストクラス（ServiceRollbackTest・PropagationTest）で、前後に流す。
-- TRUNCATE ではなく DELETE にしている。TRUNCATE はテーブルに ACCESS EXCLUSIVE ロックを取り、
-- そのテーブルへのほかの操作をすべて止めるため（PostgreSQL 14 の TRUNCATE の Notes）
DELETE FROM review_operation_log;
DELETE FROM review_schedule_event;
DELETE FROM review_schedule;
