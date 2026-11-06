INSERT INTO users (
    email,
    password_hash,
    first_name,
    last_name,
    phone,
    enabled
)
VALUES (
    'admin@veltrizkart.com',
    '$2a$10$n5xiH7MuvSVcVG1KybMUAOIeSVWVPuFfzIoM9rzs1MDiDCqOXOfBa',
    'VeltrizKart',
    'Admin',
    NULL,
    TRUE
);

INSERT INTO user_roles (user_id, role_id)
SELECT
    u.id,
    r.id
FROM users u
CROSS JOIN roles r
WHERE u.email = 'admin@veltrizkart.com'
  AND r.name = 'ADMIN';