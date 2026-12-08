-- Khởi tạo 3 cơ sở dữ liệu độc lập cho 3 Microservices (Database per Service)
CREATE DATABASE IF NOT EXISTS auth_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS catalog_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS booking_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

GRANT ALL PRIVILEGES ON auth_db.* TO 'restaurant_user'@'%';
GRANT ALL PRIVILEGES ON catalog_db.* TO 'restaurant_user'@'%';
GRANT ALL PRIVILEGES ON booking_db.* TO 'restaurant_user'@'%';
FLUSH PRIVILEGES;
