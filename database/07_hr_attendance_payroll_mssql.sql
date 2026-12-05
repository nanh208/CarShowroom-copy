-- =============================================================================
-- ARES Toys (CarShowroom) — Migration SQL: Chấm công, Thưởng/Phạt & Bảng lương
-- Hệ CSDL đích: Microsoft SQL Server (AresModelShop) — Idempotent (chạy lại an toàn)
-- =============================================================================
USE [AresModelShop];
GO

-- 1. Bổ sung các cột cấu hình lương & ca mặc định vào bảng dbo.[users]
IF COL_LENGTH('dbo.users', 'base_salary') IS NULL
    ALTER TABLE dbo.[users] ADD [base_salary] BIGINT NULL DEFAULT 8000000;
IF COL_LENGTH('dbo.users', 'hourly_rate') IS NULL
    ALTER TABLE dbo.[users] ADD [hourly_rate] BIGINT NULL DEFAULT 45000;
IF COL_LENGTH('dbo.users', 'meal_allowance') IS NULL
    ALTER TABLE dbo.[users] ADD [meal_allowance] BIGINT NULL DEFAULT 750000;
IF COL_LENGTH('dbo.users', 'standard_work_days') IS NULL
    ALTER TABLE dbo.[users] ADD [standard_work_days] INT NULL DEFAULT 26;
IF COL_LENGTH('dbo.users', 'default_shift') IS NULL
    ALTER TABLE dbo.[users] ADD [default_shift] NVARCHAR(32) NULL DEFAULT N'FULL_DAY';
GO

-- 2. Bảng chấm công hằng ngày dbo.[staff_attendance]
IF OBJECT_ID('dbo.staff_attendance', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.[staff_attendance] (
        [id] BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT [PK_staff_attendance] PRIMARY KEY CLUSTERED,
        [staff_id] BIGINT NULL,
        [staff_name] NVARCHAR(255) NULL,
        [staff_code] NVARCHAR(255) NULL,
        [role] NVARCHAR(64) NULL,
        [work_date] DATE NULL,
        [shift_type] NVARCHAR(32) NULL,
        [work_mode] NVARCHAR(32) NULL,
        [check_in_at] DATETIME2(6) NULL,
        [check_out_at] DATETIME2(6) NULL,
        [worked_minutes] INT NULL DEFAULT 0,
        [overtime_minutes] INT NULL DEFAULT 0,
        [late_minutes] INT NULL DEFAULT 0,
        [early_leave_minutes] INT NULL DEFAULT 0,
        [work_units] FLOAT NULL DEFAULT 0,
        [status] NVARCHAR(32) NULL DEFAULT N'OPEN',
        [check_in_ip] NVARCHAR(128) NULL,
        [note] NVARCHAR(500) NULL,
        [checkout_note] NVARCHAR(500) NULL,
        [adjusted_by] NVARCHAR(255) NULL,
        [created_at] DATETIME2(6) NULL DEFAULT SYSUTCDATETIME()
    );
    CREATE INDEX [idx_staff_attendance_staff_date] ON dbo.[staff_attendance] ([staff_id], [work_date]);
END
GO

-- 3. Bảng điều chỉnh thưởng nóng / phụ cấp / kỷ luật dbo.[staff_bonus_penalty]
IF OBJECT_ID('dbo.staff_bonus_penalty', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.[staff_bonus_penalty] (
        [id] BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT [PK_staff_bonus_penalty] PRIMARY KEY CLUSTERED,
        [staff_id] BIGINT NULL,
        [staff_name] NVARCHAR(255) NULL,
        [period_month] NVARCHAR(16) NULL,
        [kind] NVARCHAR(32) NULL DEFAULT N'BONUS',
        [category] NVARCHAR(64) NULL DEFAULT N'SPOT_BONUS',
        [amount] BIGINT NOT NULL DEFAULT 0,
        [reason] NVARCHAR(1000) NULL,
        [created_by] NVARCHAR(255) NULL,
        [created_at] DATETIME2(6) NULL DEFAULT SYSUTCDATETIME()
    );
    CREATE INDEX [idx_staff_bp_staff_month] ON dbo.[staff_bonus_penalty] ([staff_id], [period_month]);
END
GO

-- 4. Bảng lương & quyết toán tháng dbo.[staff_payrolls]
IF OBJECT_ID('dbo.staff_payrolls', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.[staff_payrolls] (
        [id] BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT [PK_staff_payrolls] PRIMARY KEY CLUSTERED,
        [code] NVARCHAR(64) NULL,
        [period_month] NVARCHAR(16) NULL,
        [staff_id] BIGINT NULL,
        [staff_name] NVARCHAR(255) NULL,
        [staff_code] NVARCHAR(255) NULL,
        [department] NVARCHAR(255) NULL,
        [role] NVARCHAR(64) NULL,
        [standard_days] INT NOT NULL DEFAULT 26,
        [worked_days] FLOAT NOT NULL DEFAULT 0,
        [worked_hours] FLOAT NOT NULL DEFAULT 0,
        [overtime_hours] FLOAT NOT NULL DEFAULT 0,
        [late_count] INT NOT NULL DEFAULT 0,
        [late_minutes] INT NOT NULL DEFAULT 0,
        [monthly_sales] BIGINT NOT NULL DEFAULT 0,
        [sales_target] BIGINT NOT NULL DEFAULT 0,
        [base_salary_config] BIGINT NOT NULL DEFAULT 0,
        [prorated_base_salary] BIGINT NOT NULL DEFAULT 0,
        [overtime_pay] BIGINT NOT NULL DEFAULT 0,
        [allowance_amount] BIGINT NOT NULL DEFAULT 0,
        [attendance_bonus] BIGINT NOT NULL DEFAULT 0,
        [kpi_bonus] BIGINT NOT NULL DEFAULT 0,
        [commission_amount] BIGINT NOT NULL DEFAULT 0,
        [manual_bonus] BIGINT NOT NULL DEFAULT 0,
        [late_penalty] BIGINT NOT NULL DEFAULT 0,
        [manual_penalty] BIGINT NOT NULL DEFAULT 0,
        [debt_deduction] BIGINT NOT NULL DEFAULT 0,
        [net_salary] BIGINT NOT NULL DEFAULT 0,
        [status] NVARCHAR(32) NULL DEFAULT N'CONFIRMED',
        [payment_method] NVARCHAR(64) NULL,
        [paid_at] DATETIME2(6) NULL,
        [paid_by] NVARCHAR(255) NULL,
        [note] NVARCHAR(1000) NULL,
        [created_at] DATETIME2(6) NULL DEFAULT SYSUTCDATETIME()
    );
    CREATE UNIQUE INDEX [ux_staff_payrolls_code_notnull] ON dbo.[staff_payrolls] ([code]) WHERE ([code] IS NOT NULL);
    CREATE INDEX [idx_staff_payrolls_month] ON dbo.[staff_payrolls] ([period_month], [staff_id]);
END
GO
