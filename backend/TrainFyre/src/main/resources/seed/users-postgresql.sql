-- TrainFyre: DEVELOPMENT ONLY. Fictitious accounts with public credentials.
-- alice@trainfyre.test / TrainFyre-dev-Alice-2026!
-- bob@trainfyre.test   / TrainFyre-dev-Bob-2026!
-- admin@trainfyre.test / admin123456789
-- Requires the empty schema that Liquibase creates.
-- Argon2id v=19, m=16384 KiB, t=2, p=1; salt=16 bytes, hash=32 bytes.
-- For Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8(), without the {argon2} prefix.
-- The three accounts have a confirmed email. It creates no subscriptions. version=0 for the persisted entities.

INSERT INTO users (id, version, email, password, registered_at, email_confirmed)
VALUES
    ('11111111-1111-4111-8111-111111111111', 0, 'alice@trainfyre.test', '$argon2id$v=19$m=16384,t=2,p=1$j0OP+2ktYB9WN3USUzXAJQ$6WR96wyMp9uC6/W12yxEDtRbVqrGBbu62jr+opm/VNg', TIMESTAMP WITH TIME ZONE '2026-01-01 00:00:00+00', TRUE),
    ('22222222-2222-4222-8222-222222222222', 0, 'bob@trainfyre.test', '$argon2id$v=19$m=16384,t=2,p=1$uaXOBSR/ZdP82f0ua7JQ3w$7lK+sN6TjmUlsjRUo42ixm17CxSBBslw8K8vGgJiUxM', TIMESTAMP WITH TIME ZONE '2026-01-01 00:00:00+00', TRUE),
    ('33333333-3333-4333-8333-333333333333', 0, 'admin@trainfyre.test', '$argon2id$v=19$m=16384,t=2,p=1$M6ExeSJmN8ubGXwuuqx6uQ$RfStv852BI6Rh6s2lnqJRLwkPUCvKdJ7XLo1kkn5FJ8', TIMESTAMP WITH TIME ZONE '2026-01-01 00:00:00+00', TRUE);

INSERT INTO user_roles (user_id, role_name)
VALUES
    ('11111111-1111-4111-8111-111111111111', 'USER'),
    ('22222222-2222-4222-8222-222222222222', 'USER'),
    ('33333333-3333-4333-8333-333333333333', 'ADMIN');
