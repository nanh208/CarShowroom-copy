# Bộ SQL Cơ Sở Dữ Liệu — ARES Toys (CarShowroom)

Thư mục này chứa bộ script SQL đầy đủ **76 bảng** (65 bảng chính + các bảng `@ElementCollection` đi kèm) được trích xuất trực tiếp từ schema Hibernate JPA và dữ liệu thực tế của dự án (bao gồm cả cụm tính năng mới `password_reset_token`, `price_history`, `garage_item`, `auction_proxy_bid` và cụm Nhân sự Chấm công & Tiền lương: `staff_attendance`, `staff_bonus_penalty`, `staff_payrolls`).

## Danh sách file SQL

| File | Mục đích | Hệ CSDL |
|---|---|---|
| `01_schema_h2.sql` | Tạo cấu trúc toàn bộ bảng, khóa chính, khóa ngoại, ràng buộc (không kèm dữ liệu) | H2 Database |
| `02_full_backup_h2.sql` | Tạo bảng + nạp đầy đủ dữ liệu mẫu & dữ liệu đang chạy | H2 Database |
| `03_schema_mysql8.sql` | Tạo database `modelshop`, 76 bảng InnoDB `utf8mb4` + khóa ngoại + chỉ mục hiệu năng | MySQL 8 / MariaDB |
| `04_seed_mysql8.sql` | Nạp toàn bộ dữ liệu khởi tạo & đơn hàng/sản phẩm mẫu vào MySQL 8 | MySQL 8 / MariaDB |
| `05_schema_mssql.sql` | Trích xuất cấu trúc toàn bộ bảng, cột `NVARCHAR`, khóa chính & khóa ngoại cho database `AresModelShop` | Microsoft SQL Server (MSSQL) |
| `06_seed_mssql.sql` | Nạp toàn bộ dữ liệu mẫu cho database `AresModelShop` trên SQL Server | Microsoft SQL Server (MSSQL) |
| `07_hr_attendance_payroll_mssql.sql` | Script migration độc lập (idempotent) bổ sung cột lương `users` và 3 bảng Chấm công · Thưởng/Phạt · Bảng lương | Microsoft SQL Server (MSSQL) |

### Cách 3: Phục hồi / Sao lưu MSSQL (`AresModelShop`)
1. Tạo schema trên MSSQL bằng `sqlcmd`:
   ```powershell
   sqlcmd -S localhost,1433 -U sa -P "<MSSQL_PASSWORD>" -C -i d:\backup\CarShowroom\database\05_schema_mssql.sql
   ```
2. Sao lưu nhanh database MSSQL đang chạy ra file `.bak` (được `.gitignore` bỏ qua):
   ```powershell
   powershell -ExecutionPolicy Bypass -File d:\backup\CarShowroom\scripts\Backup-Mssql.ps1
   ```

## Hướng dẫn Import nhanh

### Cách 1: Import vào MySQL 8 / MySQL Workbench / Laragon / XAMPP
1. Mở MySQL Workbench hoặc terminal MySQL:
   ```sql
   SOURCE d:/backup/CarShowroom/database/03_schema_mysql8.sql;
   SOURCE d:/backup/CarShowroom/database/04_seed_mysql8.sql;
   ```
2. Chạy backend với profile MySQL (`application-mysql.properties`):
   ```bash
   java -jar backend/target/model-car-shop-1.0.0.jar --spring.profiles.active=mysql
   ```

### Cách 2: Phục hồi / Khởi tạo CSDL H2
- Dùng H2 Console (`http://localhost:8080/h2-console`, JDBC URL `jdbc:h2:file:./data/modelshop`) hoặc `org.h2.tools.RunScript`:
  - Chỉ tạo bảng: chạy `01_schema_h2.sql`
  - Tạo bảng + toàn bộ dữ liệu: chạy `02_full_backup_h2.sql`
