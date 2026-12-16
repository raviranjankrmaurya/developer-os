-- ============================================================================
-- V17 — Attach the legacy single-owner rows to the owner account
--
-- Before multi-user existed, every content row belonged to "the site". The
-- ownership column was added later and left NULL for those rows, which is why a
-- signed-in owner sees an empty dashboard: the data is there, but it is not
-- attached to anybody.
--
-- Rule: a row with user_id IS NULL is legacy content, so it belongs to the
-- original owner — the earliest-created account. Rows that already have an owner
-- are never touched, so this is safe to run on a database that is already
-- multi-user, and safe to run before anyone has registered (it then does nothing
-- and can be re-run after registration).
-- ============================================================================

DO $$
DECLARE
    owner_id UUID;
    user_count INTEGER;
    target TEXT;
    targets TEXT[] := ARRAY[
        'profiles',
        'projects',
        'experiences',
        'education',
        'skills',
        'achievements',
        'certifications',
        'articles',
        'research',
        'lab_experiments',
        'contribution_stories'
    ];
BEGIN
    SELECT count(*) INTO user_count FROM users WHERE deleted_at IS NULL;

    IF user_count = 0 THEN
        RAISE NOTICE 'No user account exists yet; legacy rows stay unowned. Re-run after the owner registers.';
        RETURN;
    END IF;

    SELECT id INTO owner_id
    FROM users
    WHERE deleted_at IS NULL
    ORDER BY created_at ASC, id ASC
    LIMIT 1;

    IF user_count > 1 THEN
        RAISE NOTICE 'Attaching legacy rows to the earliest account (%), out of % accounts. Verify this is the original owner.',
            owner_id, user_count;
    END IF;

    FOREACH target IN ARRAY targets LOOP
        EXECUTE format('UPDATE %I SET user_id = $1 WHERE user_id IS NULL', target) USING owner_id;
    END LOOP;

    RAISE NOTICE 'Legacy content attached to owner %', owner_id;
END $$;
