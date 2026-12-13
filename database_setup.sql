IF DB_ID(N'vidu1') IS NULL
    CREATE DATABASE vidu1;
GO

USE vidu1;
GO

IF OBJECT_ID(N'dbo.roles', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.roles (
        id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_roles PRIMARY KEY,
        name VARCHAR(30) NOT NULL CONSTRAINT UQ_roles_name UNIQUE
    );
END;
GO

IF OBJECT_ID(N'dbo.users', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.users (
        id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_users PRIMARY KEY,
        email VARCHAR(120) NOT NULL CONSTRAINT UQ_users_email UNIQUE,
        [password] VARCHAR(150) NOT NULL,
        full_name NVARCHAR(120) NOT NULL,
        enabled BIT NOT NULL CONSTRAINT DF_users_enabled DEFAULT (0),
        created_at DATETIME2 NOT NULL CONSTRAINT DF_users_created_at DEFAULT (GETDATE()),
        role_id BIGINT NOT NULL,
        CONSTRAINT FK_users_roles FOREIGN KEY (role_id) REFERENCES dbo.roles(id)
    );
END;
GO

IF NOT EXISTS (SELECT 1 FROM dbo.roles WHERE name = 'USER')
    INSERT INTO dbo.roles (name) VALUES ('USER');

IF NOT EXISTS (SELECT 1 FROM dbo.roles WHERE name = 'ADMIN')
    INSERT INTO dbo.roles (name) VALUES ('ADMIN');
GO

IF NOT EXISTS (SELECT 1 FROM dbo.users WHERE email = '24110042@student.hcmute.edu.vn')
BEGIN
    INSERT INTO dbo.users (email, [password], full_name, enabled, role_id)
    SELECT
        '24110042@student.hcmute.edu.vn',
        '$2a$10$oIuA0vWV4gI060t0dXwvBehNPnbM3EMh5scGBlvavZMtfhP32qXh2',
        N'System Administrator',
        1,
        id
    FROM dbo.roles
    WHERE name = 'ADMIN';
END;
GO

IF DB_ID(N'vidu2') IS NULL
    CREATE DATABASE vidu2;
GO

USE vidu2;
GO

IF OBJECT_ID(N'dbo.roles', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.roles (
        id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_roles PRIMARY KEY,
        name VARCHAR(50) NOT NULL CONSTRAINT UQ_roles_name UNIQUE
    );
END;
GO

IF OBJECT_ID(N'dbo.users', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.users (
        id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_users PRIMARY KEY,
        username NVARCHAR(100) NOT NULL CONSTRAINT UQ_users_username UNIQUE,
        email VARCHAR(150) NOT NULL CONSTRAINT UQ_users_email UNIQUE,
        [password] VARCHAR(255) NOT NULL,
        full_name NVARCHAR(255) NULL,
        images VARCHAR(500) NULL,
        enabled BIT NOT NULL CONSTRAINT DF_users_enabled DEFAULT (0),
        role_id BIGINT NOT NULL,
        CONSTRAINT FK_users_roles FOREIGN KEY (role_id) REFERENCES dbo.roles(id)
    );
END;
GO

IF EXISTS (
    SELECT 1
    FROM sys.columns
    WHERE object_id = OBJECT_ID(N'dbo.users')
      AND name = N'username'
      AND (system_type_id <> TYPE_ID(N'nvarchar') OR max_length <> 200)
)
BEGIN
    DECLARE @usernameConstraint sysname;
    DECLARE @usernameIndex sysname;
    DECLARE @migrationSql nvarchar(max);

    WHILE EXISTS (
        SELECT 1
        FROM sys.key_constraints kc
        JOIN sys.index_columns ic
          ON ic.object_id = kc.parent_object_id AND ic.index_id = kc.unique_index_id
        JOIN sys.columns c
          ON c.object_id = ic.object_id AND c.column_id = ic.column_id
        WHERE kc.parent_object_id = OBJECT_ID(N'dbo.users')
          AND kc.type = 'UQ'
          AND c.name = N'username'
    )
    BEGIN
        SELECT TOP (1) @usernameConstraint = kc.name
        FROM sys.key_constraints kc
        JOIN sys.index_columns ic
          ON ic.object_id = kc.parent_object_id AND ic.index_id = kc.unique_index_id
        JOIN sys.columns c
          ON c.object_id = ic.object_id AND c.column_id = ic.column_id
        WHERE kc.parent_object_id = OBJECT_ID(N'dbo.users')
          AND kc.type = 'UQ'
          AND c.name = N'username';
        SET @migrationSql = N'ALTER TABLE dbo.users DROP CONSTRAINT ' + QUOTENAME(@usernameConstraint);
        EXEC sys.sp_executesql @migrationSql;
    END;

    WHILE EXISTS (
        SELECT 1
        FROM sys.indexes i
        JOIN sys.index_columns ic
          ON ic.object_id = i.object_id AND ic.index_id = i.index_id AND ic.key_ordinal > 0
        JOIN sys.columns c
          ON c.object_id = ic.object_id AND c.column_id = ic.column_id
        WHERE i.object_id = OBJECT_ID(N'dbo.users')
          AND i.is_unique = 1
          AND i.is_primary_key = 0
          AND i.is_unique_constraint = 0
          AND c.name = N'username'
    )
    BEGIN
        SELECT TOP (1) @usernameIndex = i.name
        FROM sys.indexes i
        JOIN sys.index_columns ic
          ON ic.object_id = i.object_id AND ic.index_id = i.index_id AND ic.key_ordinal > 0
        JOIN sys.columns c
          ON c.object_id = ic.object_id AND c.column_id = ic.column_id
        WHERE i.object_id = OBJECT_ID(N'dbo.users')
          AND i.is_unique = 1
          AND i.is_primary_key = 0
          AND i.is_unique_constraint = 0
          AND c.name = N'username';
        SET @migrationSql = N'DROP INDEX ' + QUOTENAME(@usernameIndex) + N' ON dbo.users';
        EXEC sys.sp_executesql @migrationSql;
    END;

    IF EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'dbo.users') AND name = N'idx_users_username')
        DROP INDEX idx_users_username ON dbo.users;

    ALTER TABLE dbo.users ALTER COLUMN username NVARCHAR(100) NOT NULL;
    ALTER TABLE dbo.users ADD CONSTRAINT UQ_users_username UNIQUE (username);
END;
GO

IF EXISTS (
    SELECT 1
    FROM sys.columns
    WHERE object_id = OBJECT_ID(N'dbo.users')
      AND name = N'full_name'
      AND max_length < 510
)
    ALTER TABLE dbo.users ALTER COLUMN full_name NVARCHAR(255) NULL;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'idx_users_username' AND object_id = OBJECT_ID(N'dbo.users'))
    CREATE INDEX idx_users_username ON dbo.users(username);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'idx_users_email' AND object_id = OBJECT_ID(N'dbo.users'))
    CREATE INDEX idx_users_email ON dbo.users(email);
GO

IF OBJECT_ID(N'dbo.products', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.products (
        id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_products PRIMARY KEY,
        name NVARCHAR(500) NOT NULL,
        description NVARCHAR(500) NULL,
        price DECIMAL(18,2) NOT NULL,
        image_url VARCHAR(1000) NULL,
        user_id BIGINT NOT NULL,
        created_at DATETIME2 NOT NULL CONSTRAINT DF_products_created_at DEFAULT (GETDATE()),
        CONSTRAINT FK_products_users FOREIGN KEY (user_id) REFERENCES dbo.users(id)
    );
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'idx_products_name' AND object_id = OBJECT_ID(N'dbo.products'))
    CREATE INDEX idx_products_name ON dbo.products(name);
GO

IF OBJECT_ID(N'dbo.otp_tokens', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.otp_tokens (
        id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_otp_tokens PRIMARY KEY,
        email VARCHAR(150) NOT NULL,
        otp_hash VARCHAR(100) NOT NULL,
        [type] VARCHAR(30) NOT NULL,
        expires_at DATETIME2 NOT NULL,
        attempts INT NOT NULL CONSTRAINT DF_otp_tokens_attempts DEFAULT (0),
        used BIT NOT NULL CONSTRAINT DF_otp_tokens_used DEFAULT (0),
        created_at DATETIME2 NOT NULL CONSTRAINT DF_otp_tokens_created_at DEFAULT (GETDATE())
    );
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'idx_otp_email_type' AND object_id = OBJECT_ID(N'dbo.otp_tokens'))
    CREATE INDEX idx_otp_email_type ON dbo.otp_tokens(email, [type]);
GO

IF NOT EXISTS (SELECT 1 FROM dbo.roles WHERE name = 'ROLE_USER')
    INSERT INTO dbo.roles (name) VALUES ('ROLE_USER');

IF NOT EXISTS (SELECT 1 FROM dbo.roles WHERE name = 'ROLE_ADMIN')
    INSERT INTO dbo.roles (name) VALUES ('ROLE_ADMIN');
GO

IF NOT EXISTS (SELECT 1 FROM dbo.users WHERE username = 'admin' OR email = '24110042@student.hcmute.edu.vn')
BEGIN
    INSERT INTO dbo.users (username, email, [password], full_name, images, enabled, role_id)
    SELECT
        'admin',
        '24110042@student.hcmute.edu.vn',
        '$2a$10$oIuA0vWV4gI060t0dXwvBehNPnbM3EMh5scGBlvavZMtfhP32qXh2',
        N'Administrator',
        NULL,
        1,
        id
    FROM dbo.roles
    WHERE name = 'ROLE_ADMIN';
END;
GO

IF NOT EXISTS (SELECT 1 FROM dbo.users WHERE username = 'user01' OR email = 'user01@gmail.com')
BEGIN
    INSERT INTO dbo.users (username, email, [password], full_name, images, enabled, role_id)
    SELECT
        'user01',
        'user01@gmail.com',
        '$2a$10$ATtQmm4ARK/GuJnfVweWduzJMOK.zDXlB0VUyLwQQKrVPWYSrjQOO',
        N'Nguyễn Văn A',
        NULL,
        1,
        id
    FROM dbo.roles
    WHERE name = 'ROLE_USER';
END;
GO

UPDATE dbo.users
SET images = NULL
WHERE username IN ('admin', 'user01')
  AND images = '/images/user.png';
GO

UPDATE product
SET user_id = admin.id
FROM dbo.products AS product
JOIN dbo.users AS sample_user ON sample_user.id = product.user_id
JOIN dbo.users AS admin ON admin.username = 'admin'
JOIN dbo.roles AS admin_role ON admin_role.id = admin.role_id
WHERE sample_user.username = 'user01'
  AND admin_role.name = 'ROLE_ADMIN';
GO

