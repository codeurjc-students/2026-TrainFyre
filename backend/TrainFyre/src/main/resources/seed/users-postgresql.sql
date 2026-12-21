-- TrainFyre: SOLO DESARROLLO. Cuentas ficticias con credenciales publicas.
-- alice@trainfyre.test / TrainFyre-dev-Alice-2026!
-- bob@trainfyre.test   / TrainFyre-dev-Bob-2026!
-- admin@trainfyre.test / admin123456789
-- Requiere esquema vacio generado por Hibernate (ddl-auto=create-drop).
-- Argon2id v=19, m=16384 KiB, t=2, p=1; salt=16 bytes, hash=32 bytes.
-- Para Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8(), sin prefijo {argon2}.
-- No crea suscripciones. version=0 para las entidades persistidas.

INSERT INTO users (id, version, email, password)
VALUES
    ('11111111-1111-4111-8111-111111111111', 0, 'alice@trainfyre.test', '$argon2id$v=19$m=16384,t=2,p=1$j0OP+2ktYB9WN3USUzXAJQ$6WR96wyMp9uC6/W12yxEDtRbVqrGBbu62jr+opm/VNg'),
    ('22222222-2222-4222-8222-222222222222', 0, 'bob@trainfyre.test', '$argon2id$v=19$m=16384,t=2,p=1$uaXOBSR/ZdP82f0ua7JQ3w$7lK+sN6TjmUlsjRUo42ixm17CxSBBslw8K8vGgJiUxM'),
    ('33333333-3333-4333-8333-333333333333', 0, 'admin@trainfyre.test', '$argon2id$v=19$m=16384,t=2,p=1$M6ExeSJmN8ubGXwuuqx6uQ$RfStv852BI6Rh6s2lnqJRLwkPUCvKdJ7XLo1kkn5FJ8');

INSERT INTO user_roles (user_id, role_name)
VALUES
    ('11111111-1111-4111-8111-111111111111', 'USER'),
    ('22222222-2222-4222-8222-222222222222', 'USER'),
    ('33333333-3333-4333-8333-333333333333', 'ADMIN');
