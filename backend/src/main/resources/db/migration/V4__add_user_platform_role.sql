-- Platform-wide role (e.g. PLATFORM_ADMIN). NULL for regular users.
ALTER TABLE users ADD COLUMN platform_role VARCHAR(50) NULL;
