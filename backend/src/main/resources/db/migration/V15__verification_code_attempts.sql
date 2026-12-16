-- ============================================================================
-- V15 — Attempt counter for e-mail verification codes
--
-- The verification secret is now a six-digit code, so it can be typed instead of
-- clicked. Six digits is a million guesses: the token must not survive a few wrong
-- ones. verifyEmailByCode burns the token after five.
-- ============================================================================

ALTER TABLE email_verification_tokens
    ADD COLUMN IF NOT EXISTS attempts INTEGER NOT NULL DEFAULT 0;
