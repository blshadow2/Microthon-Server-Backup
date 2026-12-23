-- 처리 단계 기록. contest_id의 FK는 contest 테이블이 생긴 뒤 추가
CREATE TABLE process_step (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    process_type    VARCHAR(30)  NOT NULL,
    contest_id      BIGINT       NOT NULL,
    round           VARCHAR(30)  NULL,
    step_no         INT          NOT NULL,
    status          VARCHAR(30)  NOT NULL,
    scheduled_at    DATETIME     NOT NULL,
    attempt_count   INT          NOT NULL DEFAULT 0,
    last_attempt_at DATETIME     NULL,
    error_message   VARCHAR(500) NULL,
    PRIMARY KEY (id),
    -- round가 NULL이어도 중복을 막음
    UNIQUE KEY uk_process_step_process_type_contest_id_round_step_no
        (process_type, contest_id, (COALESCE(round, 'NONE')), step_no),
    KEY idx_process_step_contest_id (contest_id),
    KEY idx_process_step_status_scheduled_at (status, scheduled_at)
);
