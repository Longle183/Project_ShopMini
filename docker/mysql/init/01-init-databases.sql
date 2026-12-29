CREATE DATABASE IF NOT EXISTS shop_auth_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS shop_catalog_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS shop_order_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS shop_payment_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS shop_notification_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'shopmini_user'@'%' IDENTIFIED BY 'shopmini_pass';

GRANT ALL PRIVILEGES ON shop_auth_db.* TO 'shopmini_user'@'%';
GRANT ALL PRIVILEGES ON shop_catalog_db.* TO 'shopmini_user'@'%';
GRANT ALL PRIVILEGES ON shop_order_db.* TO 'shopmini_user'@'%';
GRANT ALL PRIVILEGES ON shop_payment_db.* TO 'shopmini_user'@'%';
GRANT ALL PRIVILEGES ON shop_notification_db.* TO 'shopmini_user'@'%';

FLUSH PRIVILEGES;
