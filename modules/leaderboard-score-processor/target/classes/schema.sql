-- ============================================================================
-- Leaderboard Platform — PostgreSQL Schema
-- ============================================================================
-- Uses HASH partitioning on leaderboard_score to isolate data per application
-- (Spotify, HackerRank, Gaming, etc.) without manual partition management.
-- ============================================================================

-- --------------------------------------------------------------------------
-- leaderboard_definition — small table, no partitioning needed
-- --------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS leaderboard_definition (
    id             BIGSERIAL PRIMARY KEY,
    leaderboard_id VARCHAR(100) NOT NULL UNIQUE,
    name           VARCHAR(255) NOT NULL,
    entity_type    VARCHAR(100) NOT NULL,
    ranking_type   VARCHAR(20)  NOT NULL,
    update_mode    VARCHAR(20)  NOT NULL,
    reset_policy   VARCHAR(20)  NOT NULL,
    status         VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at     TIMESTAMP    NOT NULL,
    updated_at     TIMESTAMP    NOT NULL
);

-- --------------------------------------------------------------------------
-- leaderboard_score — HASH partitioned by leaderboard_id
-- --------------------------------------------------------------------------
-- Why HASH partitioning:
--   1. New leaderboards are created dynamically via API — no manual
--      partition creation needed.
--   2. PostgreSQL computes hashtext(leaderboard_id) % 8 and routes each
--      row to the correct partition automatically.
--   3. Queries with WHERE leaderboard_id = 'spotify-global' are pruned
--      to a single partition — no full table scan.
--   4. Default 8 partitions. Increase to 16/32 as data grows.
-- --------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS leaderboard_score (
    leaderboard_id VARCHAR(100) NOT NULL,
    entity_id      VARCHAR(100) NOT NULL,
    score          BIGINT       NOT NULL,
    updated_at     TIMESTAMP    NOT NULL,
    PRIMARY KEY (leaderboard_id, entity_id)
) PARTITION BY HASH (leaderboard_id);

-- 8 partitions (modulus 8, remainder 0-7)
CREATE TABLE IF NOT EXISTS leaderboard_score_p0 PARTITION OF leaderboard_score
    FOR VALUES WITH (modulus 8, remainder 0);
CREATE TABLE IF NOT EXISTS leaderboard_score_p1 PARTITION OF leaderboard_score
    FOR VALUES WITH (modulus 8, remainder 1);
CREATE TABLE IF NOT EXISTS leaderboard_score_p2 PARTITION OF leaderboard_score
    FOR VALUES WITH (modulus 8, remainder 2);
CREATE TABLE IF NOT EXISTS leaderboard_score_p3 PARTITION OF leaderboard_score
    FOR VALUES WITH (modulus 8, remainder 3);
CREATE TABLE IF NOT EXISTS leaderboard_score_p4 PARTITION OF leaderboard_score
    FOR VALUES WITH (modulus 8, remainder 4);
CREATE TABLE IF NOT EXISTS leaderboard_score_p5 PARTITION OF leaderboard_score
    FOR VALUES WITH (modulus 8, remainder 5);
CREATE TABLE IF NOT EXISTS leaderboard_score_p6 PARTITION OF leaderboard_score
    FOR VALUES WITH (modulus 8, remainder 6);
CREATE TABLE IF NOT EXISTS leaderboard_score_p7 PARTITION OF leaderboard_score
    FOR VALUES WITH (modulus 8, remainder 7);

-- --------------------------------------------------------------------------
-- Indexes
-- --------------------------------------------------------------------------

-- leaderboard_definition indexes
CREATE INDEX IF NOT EXISTS idx_leaderboard_definition_leaderboard_id
    ON leaderboard_definition (leaderboard_id);
CREATE INDEX IF NOT EXISTS idx_leaderboard_definition_status
    ON leaderboard_definition (status);

-- leaderboard_score indexes (per partition)
-- The composite PK (leaderboard_id, entity_id) already creates a unique
-- index on each partition. The following indexes are for query performance:

-- Fast ranked lookups: "give me top scores for a specific leaderboard"
CREATE INDEX IF NOT EXISTS idx_score_leaderboard_score
    ON leaderboard_score (leaderboard_id, score DESC);

-- Time-range queries: "scores updated in the last hour for a leaderboard"
CREATE INDEX IF NOT EXISTS idx_score_updated_at
    ON leaderboard_score (leaderboard_id, updated_at DESC);

-- Fast entity lookup across all leaderboards (admin/debug queries)
CREATE INDEX IF NOT EXISTS idx_score_entity_id
    ON leaderboard_score (entity_id);