INSERT INTO roles (name) VALUES ('SUPER_ADMIN') ON CONFLICT (name) DO NOTHING;

-- Promote superadmin@veltrizkart.com to SUPER_ADMIN if exists
DO $$ 
DECLARE 
    v_user_id BIGINT;
    v_super_admin_role_id BIGINT;
BEGIN
    SELECT id INTO v_user_id FROM users WHERE email = 'superadmin@veltrizkart.com';
    SELECT id INTO v_super_admin_role_id FROM roles WHERE name = 'SUPER_ADMIN';

    IF v_user_id IS NOT NULL AND v_super_admin_role_id IS NOT NULL THEN
        -- Add SUPER_ADMIN without removing ADMIN so it retains standard admin access
        INSERT INTO user_roles (user_id, role_id) VALUES (v_user_id, v_super_admin_role_id) ON CONFLICT DO NOTHING;
    END IF;
END $$;
