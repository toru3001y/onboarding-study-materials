-- コンテキストの起動時に流す（TestConfig の DataSourceInitializer）。スキーマ verify_1124_jdbc を作り直す。
-- 午前の verify_1124（資料を読むためのデータ）と、public には触らない。
DROP SCHEMA IF EXISTS verify_1124_jdbc CASCADE;
CREATE SCHEMA verify_1124_jdbc;

CREATE TABLE verify_1124_jdbc.review_schedule (
    id          integer PRIMARY KEY,
    reviewer    text    NOT NULL,
    review_date date    NOT NULL,
    status      text    NOT NULL
);

CREATE TABLE verify_1124_jdbc.review_schedule_event (
    id          serial      PRIMARY KEY,
    schedule_id integer     NOT NULL REFERENCES verify_1124_jdbc.review_schedule (id),
    status      text        NOT NULL,
    note        varchar(20)            -- 20文字を超えると INSERT が失敗する（途中で失敗させるのに使う）
);

-- 操作の記録。REQUIRES_NEW の別のトランザクションから書くので、外部キーにしない
-- （外部キーにすると、まだコミットされていない review_schedule の行を、別の接続から参照することになる）
CREATE TABLE verify_1124_jdbc.review_operation_log (
    id          serial  PRIMARY KEY,
    schedule_id integer NOT NULL,
    operation   text    NOT NULL
);
