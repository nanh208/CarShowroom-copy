-- Auto-generated MSSQL schema snapshot from AresModelShop (2026-11-28 01:16:43)
IF DB_ID(N'AresModelShop') IS NULL CREATE DATABASE [AresModelShop];
GO
USE [AresModelShop];
GO
IF OBJECT_ID(N'dbo.[abandoned_cart]', N'U') IS NULL CREATE TABLE dbo.[abandoned_cart] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [email] NVARCHAR(255) NULL,
  [items_json] NVARCHAR(MAX) NULL,
  [last_seen] DATETIME2 NULL,
  [name] NVARCHAR(255) NULL,
  [reminded_at] DATETIME2 NULL,
  [subtotal] BIGINT NOT NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[address]', N'U') IS NULL CREATE TABLE dbo.[address] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [city] NVARCHAR(255) NULL,
  [district] NVARCHAR(255) NULL,
  [is_default] BIT NOT NULL,
  [label] NVARCHAR(255) NULL,
  [line] NVARCHAR(255) NULL,
  [phone] NVARCHAR(255) NULL,
  [receiver_name] NVARCHAR(255) NULL,
  [ward] NVARCHAR(255) NULL,
  [user_id] BIGINT NOT NULL
);
IF OBJECT_ID(N'dbo.[app_setting]', N'U') IS NULL CREATE TABLE dbo.[app_setting] (
  [k] NVARCHAR(255) NOT NULL,
  [v] NVARCHAR(MAX) NULL
);
IF OBJECT_ID(N'dbo.[auction]', N'U') IS NULL CREATE TABLE dbo.[auction] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [bid_count] INT NOT NULL,
  [brand_name] NVARCHAR(255) NULL,
  [cancelled] BIT NOT NULL,
  [created_at] DATETIME2 NULL,
  [current_price] BIGINT NOT NULL,
  [description] NVARCHAR(3000) NULL,
  [end_time] DATETIME2 NULL,
  [finalized] BIT NOT NULL,
  [mileage] NVARCHAR(255) NULL,
  [min_increment] BIGINT NOT NULL,
  [order_code] NVARCHAR(255) NULL,
  [start_price] BIGINT NOT NULL,
  [start_time] DATETIME2 NULL,
  [title] NVARCHAR(255) NULL,
  [model_year] INT NULL,
  [winner_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[auction_images]', N'U') IS NULL CREATE TABLE dbo.[auction_images] (
  [auction_id] BIGINT NOT NULL,
  [images] NVARCHAR(255) NULL,
  [images_order] INT NOT NULL
);
IF OBJECT_ID(N'dbo.[auction_proxy_bid]', N'U') IS NULL CREATE TABLE dbo.[auction_proxy_bid] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [created_at] DATETIME2 NULL,
  [max_amount] BIGINT NOT NULL,
  [updated_at] DATETIME2 NULL,
  [auction_id] BIGINT NOT NULL,
  [user_id] BIGINT NOT NULL
);
IF OBJECT_ID(N'dbo.[auction_specs]', N'U') IS NULL CREATE TABLE dbo.[auction_specs] (
  [auction_id] BIGINT NOT NULL,
  [spec_value] NVARCHAR(255) NULL,
  [spec_key] NVARCHAR(255) NOT NULL
);
IF OBJECT_ID(N'dbo.[audit_log]', N'U') IS NULL CREATE TABLE dbo.[audit_log] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [actor] NVARCHAR(255) NULL,
  [created_at] DATETIME2 NULL,
  [method] NVARCHAR(255) NULL,
  [path] NVARCHAR(255) NULL,
  [role] NVARCHAR(255) NULL,
  [status] INT NULL,
  [summary] NVARCHAR(500) NULL
);
IF OBJECT_ID(N'dbo.[banner]', N'U') IS NULL CREATE TABLE dbo.[banner] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [active] BIT NOT NULL,
  [end_at] DATETIME2 NULL,
  [image] NVARCHAR(255) NULL,
  [kicker] NVARCHAR(255) NULL,
  [link] NVARCHAR(255) NULL,
  [position] NVARCHAR(255) NULL,
  [sort_order] INT NOT NULL,
  [start_at] DATETIME2 NULL,
  [subtitle] NVARCHAR(255) NULL,
  [title] NVARCHAR(255) NULL
);
IF OBJECT_ID(N'dbo.[bid]', N'U') IS NULL CREATE TABLE dbo.[bid] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [amount] BIGINT NOT NULL,
  [bidder_name] NVARCHAR(255) NULL,
  [created_at] DATETIME2 NULL,
  [auction_id] BIGINT NOT NULL,
  [user_id] BIGINT NOT NULL
);
IF OBJECT_ID(N'dbo.[bot_log]', N'U') IS NULL CREATE TABLE dbo.[bot_log] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [answer] NVARCHAR(4000) NULL,
  [created_at] DATETIME2 NULL,
  [feedback] INT NULL,
  [intent] NVARCHAR(255) NULL,
  [matched] BIT NULL,
  [model_used] NVARCHAR(80) NULL,
  [product_id] BIGINT NULL,
  [question] NVARCHAR(1000) NULL,
  [session] NVARCHAR(255) NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[brand]', N'U') IS NULL CREATE TABLE dbo.[brand] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [country] NVARCHAR(255) NULL,
  [description] NVARCHAR(1000) NULL,
  [logo_url] NVARCHAR(255) NULL,
  [name] NVARCHAR(255) NULL
);
IF OBJECT_ID(N'dbo.[bundle]', N'U') IS NULL CREATE TABLE dbo.[bundle] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [active] BIT NOT NULL,
  [bundle_price] BIGINT NOT NULL,
  [buy_qty] INT NOT NULL,
  [description] NVARCHAR(1000) NULL,
  [get_qty] INT NOT NULL,
  [kind] NVARCHAR(255) NULL,
  [sort_order] INT NOT NULL,
  [title] NVARCHAR(255) NULL
);
IF OBJECT_ID(N'dbo.[bundle_product_ids]', N'U') IS NULL CREATE TABLE dbo.[bundle_product_ids] (
  [bundle_id] BIGINT NOT NULL,
  [product_ids] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[category]', N'U') IS NULL CREATE TABLE dbo.[category] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [code] NVARCHAR(255) NULL,
  [grp] NVARCHAR(255) NULL,
  [image] NVARCHAR(255) NULL,
  [name] NVARCHAR(255) NULL,
  [sort_order] INT NOT NULL
);
IF OBJECT_ID(N'dbo.[chat_intent]', N'U') IS NULL CREATE TABLE dbo.[chat_intent] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [active] BIT NULL,
  [answer] NVARCHAR(3000) NULL,
  [hits] INT NULL,
  [keywords] NVARCHAR(1000) NULL,
  [name] NVARCHAR(255) NULL,
  [quick_replies] NVARCHAR(500) NULL,
  [sort_order] INT NULL,
  [updated_at] DATETIME2 NULL
);
IF OBJECT_ID(N'dbo.[chat_message]', N'U') IS NULL CREATE TABLE dbo.[chat_message] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [content] NVARCHAR(2000) NULL,
  [created_at] DATETIME2 NULL,
  [customer_name] NVARCHAR(255) NULL,
  [from_admin] BIT NOT NULL,
  [session_id] NVARCHAR(255) NULL
);
IF OBJECT_ID(N'dbo.[customer_order_timeline]', N'U') IS NULL CREATE TABLE dbo.[customer_order_timeline] (
  [customer_order_id] BIGINT NOT NULL,
  [timeline] DATETIME2 NULL,
  [timeline_key] NVARCHAR(255) NOT NULL
);
IF OBJECT_ID(N'dbo.[email_log]', N'U') IS NULL CREATE TABLE dbo.[email_log] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [body] NVARCHAR(MAX) NULL,
  [created_at] DATETIME2 NULL,
  [delivery_status] NVARCHAR(255) NULL,
  [kind] NVARCHAR(255) NULL,
  [sent_at] DATETIME2 NULL,
  [subject] NVARCHAR(255) NULL,
  [to_addr] NVARCHAR(255) NULL
);
IF OBJECT_ID(N'dbo.[flash_sale]', N'U') IS NULL CREATE TABLE dbo.[flash_sale] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [active] BIT NOT NULL,
  [end_time] DATETIME2 NULL,
  [product_id] BIGINT NULL,
  [product_name] NVARCHAR(255) NULL,
  [quota] INT NOT NULL,
  [sale_price] BIGINT NOT NULL,
  [sold] INT NOT NULL,
  [start_time] DATETIME2 NULL,
  [variant_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[garage_item]', N'U') IS NULL CREATE TABLE dbo.[garage_item] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [acquired_date] DATE NULL,
  [brand_name] NVARCHAR(255) NULL,
  [condition_grade] NVARCHAR(32) NULL,
  [created_at] DATETIME2 NULL,
  [edition_number] NVARCHAR(255) NULL,
  [estimated_value] BIGINT NOT NULL,
  [for_trade] BIT NOT NULL,
  [image_url] NVARCHAR(255) NULL,
  [notes] NVARCHAR(1000) NULL,
  [order_code] NVARCHAR(255) NULL,
  [product_id] BIGINT NULL,
  [purchase_price] BIGINT NOT NULL,
  [scale] NVARCHAR(255) NULL,
  [shelf_name] NVARCHAR(255) NULL,
  [title] NVARCHAR(255) NOT NULL,
  [user_id] BIGINT NOT NULL
);
IF OBJECT_ID(N'dbo.[gift_card]', N'U') IS NULL CREATE TABLE dbo.[gift_card] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [active] BIT NOT NULL,
  [balance] BIGINT NOT NULL,
  [buyer_user_id] BIGINT NULL,
  [code] NVARCHAR(255) NULL,
  [created_at] DATETIME2 NULL,
  [expires_at] DATETIME2 NULL,
  [initial] BIGINT NOT NULL,
  [message] NVARCHAR(255) NULL,
  [payment_ref] NVARCHAR(255) NULL,
  [recipient_email] NVARCHAR(255) NULL,
  [redeemed_by_user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[job_run]', N'U') IS NULL CREATE TABLE dbo.[job_run] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [job] NVARCHAR(255) NULL,
  [ms] BIGINT NULL,
  [ok] BIT NULL,
  [result] NVARCHAR(1000) NULL,
  [started_at] DATETIME2 NULL,
  [trigger] NVARCHAR(255) NULL
);
IF OBJECT_ID(N'dbo.[journal_articles]', N'U') IS NULL CREATE TABLE dbo.[journal_articles] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [author_name] NVARCHAR(120) NULL,
  [category] NVARCHAR(32) NULL,
  [content] NVARCHAR(MAX) NULL,
  [cover_image] NVARCHAR(500) NULL,
  [created_at] DATETIME2 NULL,
  [excerpt] NVARCHAR(1000) NULL,
  [featured] BIT NOT NULL,
  [issue_number] INT NULL,
  [likes_count] INT NOT NULL,
  [published] BIT NOT NULL,
  [published_at] DATETIME2 NULL,
  [slug] NVARCHAR(160) NOT NULL,
  [tagged_product_ids] NVARCHAR(500) NULL,
  [title] NVARCHAR(220) NOT NULL,
  [updated_at] DATETIME2 NULL,
  [video_url] NVARCHAR(500) NULL,
  [views_count] INT NOT NULL
);
IF OBJECT_ID(N'dbo.[journal_comments]', N'U') IS NULL CREATE TABLE dbo.[journal_comments] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [article_id] BIGINT NOT NULL,
  [author_name] NVARCHAR(120) NULL,
  [content] NVARCHAR(1500) NOT NULL,
  [created_at] DATETIME2 NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[lookbook]', N'U') IS NULL CREATE TABLE dbo.[lookbook] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [accent] NVARCHAR(255) NULL,
  [active] BIT NULL,
  [cover] NVARCHAR(255) NULL,
  [created_at] DATETIME2 NULL,
  [description] NVARCHAR(3000) NULL,
  [slug] NVARCHAR(255) NULL,
  [sort_order] INT NULL,
  [subtitle] NVARCHAR(255) NULL,
  [title] NVARCHAR(255) NULL
);
IF OBJECT_ID(N'dbo.[lookbook_product_ids]', N'U') IS NULL CREATE TABLE dbo.[lookbook_product_ids] (
  [lookbook_id] BIGINT NOT NULL,
  [product_ids] BIGINT NULL,
  [product_ids_order] INT NOT NULL
);
IF OBJECT_ID(N'dbo.[mission_claims]', N'U') IS NULL CREATE TABLE dbo.[mission_claims] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [badge_title] NVARCHAR(120) NULL,
  [claimed_at] DATETIME2 NULL,
  [mission_code] NVARCHAR(64) NOT NULL,
  [reward_points] INT NOT NULL,
  [user_id] BIGINT NOT NULL
);
IF OBJECT_ID(N'dbo.[notification]', N'U') IS NULL CREATE TABLE dbo.[notification] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [body] NVARCHAR(1000) NULL,
  [created_at] DATETIME2 NULL,
  [kind] NVARCHAR(255) NULL,
  [link] NVARCHAR(255) NULL,
  [read] BIT NOT NULL,
  [title] NVARCHAR(255) NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[order_item]', N'U') IS NULL CREATE TABLE dbo.[order_item] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [flash_sale] BIT NOT NULL,
  [image] NVARCHAR(255) NULL,
  [options] NVARCHAR(500) NULL,
  [product_id] BIGINT NULL,
  [product_name] NVARCHAR(255) NULL,
  [quantity] INT NOT NULL,
  [sku] NVARCHAR(255) NULL,
  [unit_price] BIGINT NOT NULL,
  [variant_id] BIGINT NULL,
  [variant_name] NVARCHAR(255) NULL,
  [warranty_months] INT NOT NULL,
  [order_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[order_note]', N'U') IS NULL CREATE TABLE dbo.[order_note] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [author] NVARCHAR(255) NULL,
  [created_at] DATETIME2 NULL,
  [order_id] BIGINT NULL,
  [text] NVARCHAR(2000) NULL
);
IF OBJECT_ID(N'dbo.[order_risk_reviews]', N'U') IS NULL CREATE TABLE dbo.[order_risk_reviews] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [decision] NVARCHAR(24) NULL,
  [order_code] NVARCHAR(40) NULL,
  [order_id] BIGINT NOT NULL,
  [reasons] NVARCHAR(1500) NULL,
  [review_note] NVARCHAR(1000) NULL,
  [reviewed_by] NVARCHAR(120) NULL,
  [risk_level] NVARCHAR(16) NULL,
  [risk_score] INT NOT NULL,
  [updated_at] DATETIME2 NULL
);
IF OBJECT_ID(N'dbo.[orders]', N'U') IS NULL CREATE TABLE dbo.[orders] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [bundle_discount] BIGINT NULL,
  [buyer_name] NVARCHAR(255) NULL,
  [cancel_reason] NVARCHAR(255) NULL,
  [carrier_name] NVARCHAR(255) NULL,
  [cash_change] BIGINT NULL,
  [cash_given] BIGINT NULL,
  [channel] NVARCHAR(255) NULL,
  [city] NVARCHAR(255) NULL,
  [code] NVARCHAR(255) NULL,
  [commission_amount] BIGINT NULL,
  [commission_rate] FLOAT NULL,
  [commission_status] NVARCHAR(255) NULL,
  [company_address] NVARCHAR(255) NULL,
  [company_email] NVARCHAR(255) NULL,
  [company_name] NVARCHAR(255) NULL,
  [company_tax_code] NVARCHAR(255) NULL,
  [created_at] DATETIME2 NULL,
  [credit_used] BIGINT NULL,
  [discount] BIGINT NOT NULL,
  [email] NVARCHAR(255) NULL,
  [eta_from] DATE NULL,
  [eta_to] DATE NULL,
  [gift_fee] BIGINT NULL,
  [gift_message] NVARCHAR(300) NULL,
  [gift_wrap] BIT NULL,
  [guest] BIT NULL,
  [has_hazardous] BIT NULL,
  [hazardous_fee] BIGINT NULL,
  [hazardous_note] NVARCHAR(500) NULL,
  [installment_months] INT NOT NULL,
  [manager_approved_by] NVARCHAR(255) NULL,
  [manager_discount_amount] BIGINT NULL,
  [manager_discount_reason] NVARCHAR(255) NULL,
  [monthly_installment] BIGINT NOT NULL,
  [note] NVARCHAR(1000) NULL,
  [paid_amount] BIGINT NOT NULL,
  [paid_at] DATETIME2 NULL,
  [payment_method] NVARCHAR(32) NULL,
  [payment_status] NVARCHAR(255) NULL,
  [phone] NVARCHAR(255) NULL,
  [points_discount] BIGINT NOT NULL,
  [points_earned] INT NOT NULL,
  [points_used] INT NOT NULL,
  [pos_payment_method] NVARCHAR(255) NULL,
  [promo_code] NVARCHAR(255) NULL,
  [refunded_amount] BIGINT NULL,
  [require_vat_invoice] BIT NULL,
  [shift_id] BIGINT NULL,
  [shipping_address] NVARCHAR(255) NULL,
  [shipping_distance_km] FLOAT NULL,
  [shipping_fee] BIGINT NOT NULL,
  [shipping_method] NVARCHAR(255) NULL,
  [staff_id] BIGINT NULL,
  [staff_name] NVARCHAR(255) NULL,
  [status] NVARCHAR(255) NULL,
  [subtotal] BIGINT NOT NULL,
  [total] BIGINT NOT NULL,
  [transaction_ref] NVARCHAR(255) NULL,
  [vat_amount] BIGINT NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[password_reset_token]', N'U') IS NULL CREATE TABLE dbo.[password_reset_token] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [code] NVARCHAR(12) NOT NULL,
  [created_at] DATETIME2 NULL,
  [email] NVARCHAR(255) NOT NULL,
  [expires_at] DATETIME2 NOT NULL,
  [used] BIT NOT NULL
);
IF OBJECT_ID(N'dbo.[payment_transactions]', N'U') IS NULL CREATE TABLE dbo.[payment_transactions] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [amount] BIGINT NOT NULL,
  [content] NVARCHAR(500) NULL,
  [created_at] DATETIME2 NULL,
  [external_id] NVARCHAR(120) NOT NULL,
  [order_code] NVARCHAR(255) NULL,
  [provider] NVARCHAR(20) NOT NULL,
  [raw_payload] NVARCHAR(MAX) NULL,
  [result] NVARCHAR(40) NULL
);
IF OBJECT_ID(N'dbo.[point_tx]', N'U') IS NULL CREATE TABLE dbo.[point_tx] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [created_at] DATETIME2 NULL,
  [delta] INT NOT NULL,
  [reason] NVARCHAR(255) NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[pos_shifts]', N'U') IS NULL CREATE TABLE dbo.[pos_shifts] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [bank_qr_sales] BIGINT NOT NULL,
  [card_sales] BIGINT NOT NULL,
  [cash_difference] BIGINT NULL,
  [cash_sales] BIGINT NOT NULL,
  [closing_cash] BIGINT NULL,
  [created_at] DATETIME2 NULL,
  [end_time] DATETIME2 NULL,
  [expected_cash] BIGINT NOT NULL,
  [item_count] INT NOT NULL,
  [notes] NVARCHAR(2000) NULL,
  [opening_cash] BIGINT NOT NULL,
  [order_count] INT NOT NULL,
  [other_sales] BIGINT NOT NULL,
  [shift_code] NVARCHAR(255) NOT NULL,
  [staff_email] NVARCHAR(255) NULL,
  [staff_id] BIGINT NULL,
  [staff_name] NVARCHAR(255) NULL,
  [start_time] DATETIME2 NULL,
  [status] NVARCHAR(255) NULL,
  [total_sales] BIGINT NOT NULL
);
IF OBJECT_ID(N'dbo.[pre_order]', N'U') IS NULL CREATE TABLE dbo.[pre_order] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [created_at] DATETIME2 NULL,
  [deposit] BIGINT NULL,
  [email] NVARCHAR(255) NULL,
  [name] NVARCHAR(255) NULL,
  [note] NVARCHAR(255) NULL,
  [notified_at] DATETIME2 NULL,
  [phone] NVARCHAR(255) NULL,
  [product_id] BIGINT NULL,
  [product_name] NVARCHAR(255) NULL,
  [qty] INT NULL,
  [status] NVARCHAR(255) NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[price_history]', N'U') IS NULL CREATE TABLE dbo.[price_history] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [old_price] BIGINT NULL,
  [price] BIGINT NOT NULL,
  [product_id] BIGINT NOT NULL,
  [recorded_at] DATETIME2 NULL,
  [source] NVARCHAR(32) NULL
);
IF OBJECT_ID(N'dbo.[product]', N'U') IS NULL CREATE TABLE dbo.[product] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [active] BIT NOT NULL,
  [age_min] INT NOT NULL,
  [base_color] NVARCHAR(255) NULL,
  [created_at] DATETIME2 NULL,
  [description] NVARCHAR(3000) NULL,
  [featured] BIT NOT NULL,
  [grp] NVARCHAR(255) NULL,
  [has_variants] BIT NOT NULL,
  [hazardous] BIT NULL,
  [hazardous_fee] BIGINT NULL,
  [is_new] BIT NOT NULL,
  [material] NVARCHAR(255) NULL,
  [name] NVARCHAR(255) NULL,
  [old_price] BIGINT NULL,
  [preorder] BIT NULL,
  [preorder_deposit] BIGINT NULL,
  [price] BIGINT NOT NULL,
  [rating] FLOAT NOT NULL,
  [release_date] DATE NULL,
  [review_count] INT NOT NULL,
  [scale] NVARCHAR(255) NULL,
  [sku] NVARCHAR(64) NULL,
  [sold] INT NOT NULL,
  [stock] INT NOT NULL,
  [type] NVARCHAR(255) NULL,
  [video_url] NVARCHAR(255) NULL,
  [view360] NVARCHAR(255) NULL,
  [warranty_months] INT NOT NULL,
  [brand_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[product_images]', N'U') IS NULL CREATE TABLE dbo.[product_images] (
  [product_id] BIGINT NOT NULL,
  [images] NVARCHAR(255) NULL,
  [images_order] INT NOT NULL
);
IF OBJECT_ID(N'dbo.[product_specs]', N'U') IS NULL CREATE TABLE dbo.[product_specs] (
  [product_id] BIGINT NOT NULL,
  [spec_value] NVARCHAR(255) NULL,
  [spec_key] NVARCHAR(255) NOT NULL
);
IF OBJECT_ID(N'dbo.[product_variant]', N'U') IS NULL CREATE TABLE dbo.[product_variant] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [active] BIT NOT NULL,
  [color] NVARCHAR(255) NULL,
  [image] NVARCHAR(255) NULL,
  [name] NVARCHAR(255) NULL,
  [old_price] BIGINT NULL,
  [price] BIGINT NOT NULL,
  [stock] INT NOT NULL,
  [product_id] BIGINT NOT NULL
);
IF OBJECT_ID(N'dbo.[product_view]', N'U') IS NULL CREATE TABLE dbo.[product_view] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [count] INT NULL,
  [product_id] BIGINT NULL,
  [user_id] BIGINT NULL,
  [viewed_at] DATETIME2 NULL
);
IF OBJECT_ID(N'dbo.[promotion]', N'U') IS NULL CREATE TABLE dbo.[promotion] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [active] BIT NOT NULL,
  [amount] BIGINT NOT NULL,
  [banner_color] NVARCHAR(255) NULL,
  [code] NVARCHAR(255) NULL,
  [description] NVARCHAR(1000) NULL,
  [discount_percent] INT NOT NULL,
  [end_date] DATE NULL,
  [is_public] BIT NOT NULL,
  [kind] NVARCHAR(255) NULL,
  [max_discount] BIGINT NOT NULL,
  [min_order] BIGINT NOT NULL,
  [start_date] DATE NULL,
  [title] NVARCHAR(255) NULL,
  [usage_limit] INT NOT NULL,
  [used_count] INT NOT NULL
);
IF OBJECT_ID(N'dbo.[purchase_order]', N'U') IS NULL CREATE TABLE dbo.[purchase_order] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [created_at] DATETIME2 NULL,
  [items_json] NVARCHAR(MAX) NULL,
  [note] NVARCHAR(255) NULL,
  [received_at] DATETIME2 NULL,
  [status] NVARCHAR(255) NULL,
  [supplier] NVARCHAR(255) NULL,
  [total_cost] BIGINT NOT NULL
);
IF OBJECT_ID(N'dbo.[question]', N'U') IS NULL CREATE TABLE dbo.[question] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [answer] NVARCHAR(2000) NULL,
  [answered_at] DATETIME2 NULL,
  [answered_by] NVARCHAR(255) NULL,
  [author_name] NVARCHAR(255) NULL,
  [created_at] DATETIME2 NULL,
  [product_id] BIGINT NULL,
  [product_name] NVARCHAR(255) NULL,
  [question] NVARCHAR(1000) NULL,
  [visible] BIT NOT NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[rc_custom_builds]', N'U') IS NULL CREATE TABLE dbo.[rc_custom_builds] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [author_name] NVARCHAR(120) NULL,
  [battery_product_id] BIGINT NULL,
  [bundle_discount] BIGINT NOT NULL,
  [chassis_product_id] BIGINT NULL,
  [compatibility_summary] NVARCHAR(1000) NULL,
  [created_at] DATETIME2 NULL,
  [estimated_top_speed_kmh] INT NOT NULL,
  [is_public] BIT NOT NULL,
  [likes_count] INT NOT NULL,
  [part_product_id] BIGINT NULL,
  [power_rating] NVARCHAR(40) NULL,
  [remote_product_id] BIGINT NULL,
  [share_code] NVARCHAR(32) NOT NULL,
  [title] NVARCHAR(180) NOT NULL,
  [total_price] BIGINT NOT NULL,
  [user_id] BIGINT NULL,
  [wheel_product_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[referral]', N'U') IS NULL CREATE TABLE dbo.[referral] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [code] NVARCHAR(255) NULL,
  [created_at] DATETIME2 NULL,
  [max_uses] INT NOT NULL,
  [owner_user_id] BIGINT NULL,
  [reward_points] INT NOT NULL,
  [uses] INT NOT NULL
);
IF OBJECT_ID(N'dbo.[return_request]', N'U') IS NULL CREATE TABLE dbo.[return_request] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [admin_note] NVARCHAR(1000) NULL,
  [created_at] DATETIME2 NULL,
  [customer_name] NVARCHAR(255) NULL,
  [kind] NVARCHAR(255) NULL,
  [order_code] NVARCHAR(255) NULL,
  [reason] NVARCHAR(1000) NULL,
  [refund_amount] BIGINT NOT NULL,
  [status] NVARCHAR(255) NULL,
  [updated_at] DATETIME2 NULL,
  [order_id] BIGINT NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[return_request_images]', N'U') IS NULL CREATE TABLE dbo.[return_request_images] (
  [return_request_id] BIGINT NOT NULL,
  [images] NVARCHAR(255) NULL,
  [images_order] INT NOT NULL
);
IF OBJECT_ID(N'dbo.[review]', N'U') IS NULL CREATE TABLE dbo.[review] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [approved] BIT NOT NULL,
  [author_name] NVARCHAR(255) NULL,
  [comment] NVARCHAR(2000) NULL,
  [created_at] DATETIME2 NULL,
  [helpful] INT NULL,
  [product_id] BIGINT NULL,
  [product_name] NVARCHAR(255) NULL,
  [rating] INT NOT NULL,
  [variant_name] NVARCHAR(255) NULL,
  [verified] BIT NOT NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[review_images]', N'U') IS NULL CREATE TABLE dbo.[review_images] (
  [review_id] BIGINT NOT NULL,
  [images] NVARCHAR(255) NULL,
  [images_order] INT NOT NULL
);
IF OBJECT_ID(N'dbo.[review_vote]', N'U') IS NULL CREATE TABLE dbo.[review_vote] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [helpful] BIT NOT NULL,
  [review_id] BIGINT NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[saved_cart]', N'U') IS NULL CREATE TABLE dbo.[saved_cart] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [items_json] NVARCHAR(MAX) NULL,
  [name] NVARCHAR(255) NULL,
  [updated_at] DATETIME2 NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[staff_commission_tx]', N'U') IS NULL CREATE TABLE dbo.[staff_commission_tx] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [amount] BIGINT NOT NULL,
  [created_at] DATETIME2 NULL,
  [created_by] NVARCHAR(255) NULL,
  [note] NVARCHAR(1000) NULL,
  [order_code] NVARCHAR(255) NULL,
  [order_id] BIGINT NULL,
  [rate] FLOAT NOT NULL,
  [staff_id] BIGINT NULL,
  [staff_name] NVARCHAR(255) NULL,
  [tx_type] NVARCHAR(255) NULL
);
IF OBJECT_ID(N'dbo.[staff_debts]', N'U') IS NULL CREATE TABLE dbo.[staff_debts] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [amount] BIGINT NOT NULL,
  [created_at] DATETIME2 NULL,
  [created_by] NVARCHAR(255) NULL,
  [debt_type] NVARCHAR(255) NULL,
  [due_date] DATE NULL,
  [paid_amount] BIGINT NOT NULL,
  [payment_history_json] NVARCHAR(4000) NULL,
  [reason] NVARCHAR(2000) NULL,
  [remaining_amount] BIGINT NOT NULL,
  [staff_email] NVARCHAR(255) NULL,
  [staff_id] BIGINT NULL,
  [staff_name] NVARCHAR(255) NULL,
  [status] NVARCHAR(255) NULL,
  [updated_at] DATETIME2 NULL
);
IF OBJECT_ID(N'dbo.[stock_movement]', N'U') IS NULL CREATE TABLE dbo.[stock_movement] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [after] INT NOT NULL,
  [by_user] NVARCHAR(255) NULL,
  [created_at] DATETIME2 NULL,
  [delta] INT NOT NULL,
  [product_id] BIGINT NULL,
  [product_name] NVARCHAR(255) NULL,
  [reason] NVARCHAR(255) NULL,
  [variant_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[stock_notify]', N'U') IS NULL CREATE TABLE dbo.[stock_notify] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [created_at] DATETIME2 NULL,
  [email] NVARCHAR(255) NULL,
  [product_id] BIGINT NULL,
  [sent] BIT NULL
);
IF OBJECT_ID(N'dbo.[subscriber]', N'U') IS NULL CREATE TABLE dbo.[subscriber] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [created_at] DATETIME2 NULL,
  [email] NVARCHAR(255) NULL
);
IF OBJECT_ID(N'dbo.[ticket]', N'U') IS NULL CREATE TABLE dbo.[ticket] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [category] NVARCHAR(255) NULL,
  [code] NVARCHAR(255) NULL,
  [created_at] DATETIME2 NULL,
  [order_code] NVARCHAR(255) NULL,
  [status] NVARCHAR(255) NULL,
  [subject] NVARCHAR(255) NULL,
  [updated_at] DATETIME2 NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[ticket_message]', N'U') IS NULL CREATE TABLE dbo.[ticket_message] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [author] NVARCHAR(255) NULL,
  [content] NVARCHAR(3000) NULL,
  [created_at] DATETIME2 NULL,
  [from_staff] BIT NOT NULL,
  [ticket_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[ticket_message_attachments]', N'U') IS NULL CREATE TABLE dbo.[ticket_message_attachments] (
  [ticket_message_id] BIGINT NOT NULL,
  [attachments] NVARCHAR(255) NULL
);
IF OBJECT_ID(N'dbo.[trade_listings]', N'U') IS NULL CREATE TABLE dbo.[trade_listings] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [admin_note] NVARCHAR(1000) NULL,
  [asking_price] BIGINT NOT NULL,
  [brand_name] NVARCHAR(100) NULL,
  [condition_grade] NVARCHAR(32) NULL,
  [created_at] DATETIME2 NULL,
  [description] NVARCHAR(2000) NULL,
  [desired_trade] NVARCHAR(500) NULL,
  [garage_item_id] BIGINT NULL,
  [image_url] NVARCHAR(500) NULL,
  [listing_type] NVARCHAR(24) NULL,
  [scale] NVARCHAR(32) NULL,
  [status] NVARCHAR(32) NULL,
  [title] NVARCHAR(200) NOT NULL,
  [updated_at] DATETIME2 NULL,
  [verified_grade] NVARCHAR(120) NULL,
  [seller_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[trade_offers]', N'U') IS NULL CREATE TABLE dbo.[trade_offers] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [cash_top_up] BIGINT NOT NULL,
  [created_at] DATETIME2 NULL,
  [listing_id] BIGINT NOT NULL,
  [message] NVARCHAR(1000) NULL,
  [offer_type] NVARCHAR(24) NULL,
  [offered_item_title] NVARCHAR(200) NULL,
  [status] NVARCHAR(24) NULL,
  [buyer_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[user_pref]', N'U') IS NULL CREATE TABLE dbo.[user_pref] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [k] NVARCHAR(255) NULL,
  [updated_at] DATETIME2 NULL,
  [user_id] BIGINT NULL,
  [v] NVARCHAR(4000) NULL
);
IF OBJECT_ID(N'dbo.[user_tags]', N'U') IS NULL CREATE TABLE dbo.[user_tags] (
  [user_id] BIGINT NOT NULL,
  [tags] NVARCHAR(255) NULL
);
IF OBJECT_ID(N'dbo.[users]', N'U') IS NULL CREATE TABLE dbo.[users] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [auto_assign_orders] BIT NULL,
  [avatar_url] NVARCHAR(255) NULL,
  [birthday] DATE NULL,
  [birthday_year_claimed] INT NULL,
  [checkin_streak] INT NULL,
  [commission_rate] FLOAT NULL,
  [created_at] DATETIME2 NULL,
  [department] NVARCHAR(255) NULL,
  [email] NVARCHAR(255) NOT NULL,
  [employment_status] NVARCHAR(255) NULL,
  [facebook_id] NVARCHAR(128) NULL,
  [full_name] NVARCHAR(255) NULL,
  [garage_bio] NVARCHAR(500) NULL,
  [garage_public] BIT NULL,
  [garage_slug] NVARCHAR(64) NULL,
  [garage_title] NVARCHAR(120) NULL,
  [google_id] NVARCHAR(128) NULL,
  [hire_date] DATE NULL,
  [last_checkin] DATE NULL,
  [last_spin] DATE NULL,
  [locked] BIT NOT NULL,
  [monthly_sales_target] BIGINT NULL,
  [password] NVARCHAR(255) NULL,
  [phone] NVARCHAR(255) NULL,
  [points] INT NOT NULL,
  [preferred_payment] NVARCHAR(255) NULL,
  [provider] NVARCHAR(255) NULL,
  [referred_by] BIGINT NULL,
  [role] NVARCHAR(255) NULL,
  [staff_code] NVARCHAR(255) NULL,
  [staff_note] NVARCHAR(2000) NULL,
  [store_credit] BIGINT NULL,
  [tier] NVARCHAR(255) NULL,
  [total_commission_paid] BIGINT NULL,
  [totp_enabled] BIT NULL,
  [totp_secret] NVARCHAR(255) NULL,
  [vip_card_number] NVARCHAR(255) NULL
);
IF OBJECT_ID(N'dbo.[warehouse_stock]', N'U') IS NULL CREATE TABLE dbo.[warehouse_stock] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [product_id] BIGINT NULL,
  [qty] INT NULL,
  [warehouse] NVARCHAR(255) NULL
);
IF OBJECT_ID(N'dbo.[watch_alert]', N'U') IS NULL CREATE TABLE dbo.[watch_alert] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [base_price] BIGINT NULL,
  [created_at] DATETIME2 NULL,
  [fired] BIT NULL,
  [kind] NVARCHAR(255) NULL,
  [product_id] BIGINT NULL,
  [user_id] BIGINT NULL
);
IF OBJECT_ID(N'dbo.[workshop_bookings]', N'U') IS NULL CREATE TABLE dbo.[workshop_bookings] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [code] NVARCHAR(32) NOT NULL,
  [created_at] DATETIME2 NULL,
  [customer_name] NVARCHAR(120) NOT NULL,
  [estimated_cost] BIGINT NOT NULL,
  [final_cost] BIGINT NOT NULL,
  [model_name] NVARCHAR(200) NOT NULL,
  [notes] NVARCHAR(1500) NULL,
  [phone] NVARCHAR(32) NOT NULL,
  [preferred_date] DATE NULL,
  [preferred_slot] NVARCHAR(40) NULL,
  [service_type] NVARCHAR(40) NULL,
  [status] NVARCHAR(32) NULL,
  [technician_note] NVARCHAR(1500) NULL,
  [updated_at] DATETIME2 NULL,
  [user_id] BIGINT NULL
);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK1hq0iesrqmdflbm9crjnn0x8c') ALTER TABLE dbo.[address] ADD CONSTRAINT [FK1hq0iesrqmdflbm9crjnn0x8c] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKgfuaj4k8ahukbba3yk1u6eibw') ALTER TABLE dbo.[auction] ADD CONSTRAINT [FKgfuaj4k8ahukbba3yk1u6eibw] FOREIGN KEY ([winner_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK6ky17nxrui4ab495q1m5tqxsx') ALTER TABLE dbo.[auction_images] ADD CONSTRAINT [FK6ky17nxrui4ab495q1m5tqxsx] FOREIGN KEY ([auction_id]) REFERENCES dbo.[auction] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK3q1bgfoixfxssne2gglph0kmp') ALTER TABLE dbo.[auction_proxy_bid] ADD CONSTRAINT [FK3q1bgfoixfxssne2gglph0kmp] FOREIGN KEY ([auction_id]) REFERENCES dbo.[auction] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKlw4nd2nm9a5bvyxsbkpc3noto') ALTER TABLE dbo.[auction_proxy_bid] ADD CONSTRAINT [FKlw4nd2nm9a5bvyxsbkpc3noto] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK8slabrgoc8h39gppo8y7h6xyk') ALTER TABLE dbo.[auction_specs] ADD CONSTRAINT [FK8slabrgoc8h39gppo8y7h6xyk] FOREIGN KEY ([auction_id]) REFERENCES dbo.[auction] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK8bionoaffltkwey0xqcwa5g2d') ALTER TABLE dbo.[bid] ADD CONSTRAINT [FK8bionoaffltkwey0xqcwa5g2d] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKoajtnu0rmwoxkq41s9tcorstm') ALTER TABLE dbo.[bid] ADD CONSTRAINT [FKoajtnu0rmwoxkq41s9tcorstm] FOREIGN KEY ([auction_id]) REFERENCES dbo.[auction] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKcx3nu8ytptfegc2jk99dm6qb3') ALTER TABLE dbo.[bundle_product_ids] ADD CONSTRAINT [FKcx3nu8ytptfegc2jk99dm6qb3] FOREIGN KEY ([bundle_id]) REFERENCES dbo.[bundle] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKngkxgbjsb4pabjp0vle9ml47y') ALTER TABLE dbo.[customer_order_timeline] ADD CONSTRAINT [FKngkxgbjsb4pabjp0vle9ml47y] FOREIGN KEY ([customer_order_id]) REFERENCES dbo.[orders] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK3j0se6ng1k3w6dlneu67n2l75') ALTER TABLE dbo.[garage_item] ADD CONSTRAINT [FK3j0se6ng1k3w6dlneu67n2l75] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK14iufnbxtjl88h4v2cnsvtchn') ALTER TABLE dbo.[lookbook_product_ids] ADD CONSTRAINT [FK14iufnbxtjl88h4v2cnsvtchn] FOREIGN KEY ([lookbook_id]) REFERENCES dbo.[lookbook] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK3ip71j5m7mv747scbwfteyb5v') ALTER TABLE dbo.[notification] ADD CONSTRAINT [FK3ip71j5m7mv747scbwfteyb5v] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKgudsl0va08p9mc381uwy0xpkt') ALTER TABLE dbo.[order_item] ADD CONSTRAINT [FKgudsl0va08p9mc381uwy0xpkt] FOREIGN KEY ([order_id]) REFERENCES dbo.[orders] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKitd0598xtxfyrro0df4ey8kdd') ALTER TABLE dbo.[orders] ADD CONSTRAINT [FKitd0598xtxfyrro0df4ey8kdd] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKn8wjj5i6qx2b8r7ra73yfaqq2') ALTER TABLE dbo.[point_tx] ADD CONSTRAINT [FKn8wjj5i6qx2b8r7ra73yfaqq2] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKh2s69uoa44voy2jsqov3oid7r') ALTER TABLE dbo.[product] ADD CONSTRAINT [FKh2s69uoa44voy2jsqov3oid7r] FOREIGN KEY ([brand_id]) REFERENCES dbo.[brand] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK5ixdq9vnjvwbjimq0lgkuvfol') ALTER TABLE dbo.[product_images] ADD CONSTRAINT [FK5ixdq9vnjvwbjimq0lgkuvfol] FOREIGN KEY ([product_id]) REFERENCES dbo.[product] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKhn8pvnl0rxn7rvwupgtdq5spb') ALTER TABLE dbo.[product_specs] ADD CONSTRAINT [FKhn8pvnl0rxn7rvwupgtdq5spb] FOREIGN KEY ([product_id]) REFERENCES dbo.[product] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKfo1t5mt5qekv9tgkpcsqx0o1c') ALTER TABLE dbo.[product_variant] ADD CONSTRAINT [FKfo1t5mt5qekv9tgkpcsqx0o1c] FOREIGN KEY ([product_id]) REFERENCES dbo.[product] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKdc941vrxe60n8md8mbglg1e1g') ALTER TABLE dbo.[question] ADD CONSTRAINT [FKdc941vrxe60n8md8mbglg1e1g] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKkau5rogn8pi1pp4ayrqr3kk47') ALTER TABLE dbo.[return_request] ADD CONSTRAINT [FKkau5rogn8pi1pp4ayrqr3kk47] FOREIGN KEY ([order_id]) REFERENCES dbo.[orders] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKl9muk8556wxfehmikmf5d23t2') ALTER TABLE dbo.[return_request] ADD CONSTRAINT [FKl9muk8556wxfehmikmf5d23t2] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK4qntmgfj3cgadpvlcxqp4ondq') ALTER TABLE dbo.[return_request_images] ADD CONSTRAINT [FK4qntmgfj3cgadpvlcxqp4ondq] FOREIGN KEY ([return_request_id]) REFERENCES dbo.[return_request] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK4u2f8vw6idhct8jq63ckiwdgv') ALTER TABLE dbo.[review] ADD CONSTRAINT [FK4u2f8vw6idhct8jq63ckiwdgv] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKqvxl955vkv2o3d9ou4u64dw88') ALTER TABLE dbo.[review_images] ADD CONSTRAINT [FKqvxl955vkv2o3d9ou4u64dw88] FOREIGN KEY ([review_id]) REFERENCES dbo.[review] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKgn7f8646lh27rfc1lxuv3v9j7') ALTER TABLE dbo.[ticket] ADD CONSTRAINT [FKgn7f8646lh27rfc1lxuv3v9j7] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK758poap9ryg56kycin54r4rwe') ALTER TABLE dbo.[ticket_message] ADD CONSTRAINT [FK758poap9ryg56kycin54r4rwe] FOREIGN KEY ([ticket_id]) REFERENCES dbo.[ticket] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKgaqg5p98boyp9upu6vdvlb69n') ALTER TABLE dbo.[ticket_message_attachments] ADD CONSTRAINT [FKgaqg5p98boyp9upu6vdvlb69n] FOREIGN KEY ([ticket_message_id]) REFERENCES dbo.[ticket_message] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK3lvhgaqr4aavqx2fs2cfufpo0') ALTER TABLE dbo.[trade_listings] ADD CONSTRAINT [FK3lvhgaqr4aavqx2fs2cfufpo0] FOREIGN KEY ([seller_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FKnjo41ykvis6i2rgelyl10jbh3') ALTER TABLE dbo.[trade_offers] ADD CONSTRAINT [FKnjo41ykvis6i2rgelyl10jbh3] FOREIGN KEY ([buyer_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK85e9n2kw94vyjax5o767ad0my') ALTER TABLE dbo.[user_tags] ADD CONSTRAINT [FK85e9n2kw94vyjax5o767ad0my] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK6gg1oduonaqp4ih8t4tew4gge') ALTER TABLE dbo.[watch_alert] ADD CONSTRAINT [FK6gg1oduonaqp4ih8t4tew4gge] FOREIGN KEY ([user_id]) REFERENCES dbo.[users] ([id]);
