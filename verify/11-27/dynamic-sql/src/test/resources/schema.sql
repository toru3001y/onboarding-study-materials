-- コンテキストの起動時に流す（TestConfig の DataSourceInitializer）。スキーマ verify_1127 を作り直す。
-- ほかのスキーマ（verify_1124、verify_1124_jdbc、public）には触らない。
DROP SCHEMA IF EXISTS verify_1127 CASCADE;
CREATE SCHEMA verify_1127;

CREATE TABLE verify_1127.review_schedule (
    id          integer   PRIMARY KEY,
    reviewer    text      NOT NULL,
    review_date date      NOT NULL,
    status      text      NOT NULL,
    created_at  timestamp NOT NULL     -- 登録日時（日付の範囲を timestamp の列で絞るときの例に使う）
);
