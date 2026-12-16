-- ============================================================================
-- EduVN — Dữ liệu mẫu thực tế (Chạy idempotent với INSERT IGNORE)
-- Mật khẩu mặc định của tất cả tài khoản demo: 123456
-- ============================================================================

SET NAMES utf8mb4;

-- 1. Roles
INSERT IGNORE INTO role (name, description) VALUES
('ADMIN', 'Quản trị viên hệ thống'),
('TEACHER', 'Giảng viên đào tạo'),
('STUDENT', 'Học viên');

-- 2. Users (BCrypt hash cho mật khẩu: 123456)
INSERT IGNORE INTO users (id, user_name, email, password_hash, status, created_at, updated_at) VALUES
('u-admin-001',   'admin_eduvn',  'admin@eduvn.vn',       '$2a$10$Q0uOBt0D/ntLnvc.YOUhdeUjOWmzdVkXy4KfYtLxh4VWOy6wSWiXW', 'ACTIVE', NOW() - INTERVAL 180 DAY, NOW()),
('u-teacher-001', 'minh_backend', 'minh.nguyen@eduvn.vn', '$2a$10$Q0uOBt0D/ntLnvc.YOUhdeUjOWmzdVkXy4KfYtLxh4VWOy6wSWiXW', 'ACTIVE', NOW() - INTERVAL 150 DAY, NOW()),
('u-teacher-002', 'linh_frontend','linh.tran@eduvn.vn',   '$2a$10$Q0uOBt0D/ntLnvc.YOUhdeUjOWmzdVkXy4KfYtLxh4VWOy6wSWiXW', 'ACTIVE', NOW() - INTERVAL 140 DAY, NOW()),
('u-teacher-003', 'hung_devops',  'hung.le@eduvn.vn',     '$2a$10$Q0uOBt0D/ntLnvc.YOUhdeUjOWmzdVkXy4KfYtLxh4VWOy6wSWiXW', 'ACTIVE', NOW() - INTERVAL 130 DAY, NOW()),
('u-teacher-004', 'anh_data',     'anh.pham@eduvn.vn',    '$2a$10$Q0uOBt0D/ntLnvc.YOUhdeUjOWmzdVkXy4KfYtLxh4VWOy6wSWiXW', 'ACTIVE', NOW() - INTERVAL 120 DAY, NOW()),
('u-student-002', 'thuha_dev',    'student2@eduvn.vn',    '$2a$10$Q0uOBt0D/ntLnvc.YOUhdeUjOWmzdVkXy4KfYtLxh4VWOy6wSWiXW', 'ACTIVE', NOW() - INTERVAL 60 DAY,  NOW());

INSERT IGNORE INTO users_roles (user_id, roles_name) VALUES
('u-admin-001',   'ADMIN'),
('u-teacher-001', 'TEACHER'),
('u-teacher-002', 'TEACHER'),
('u-teacher-003', 'TEACHER'),
('u-teacher-004', 'TEACHER'),
('u-student-002', 'STUDENT');

-- 3. Profiles
INSERT IGNORE INTO profiles (profile_id, user_id, first_name, last_name, full_name, gender, phone, address, city, country, locale, avatar, bio, created_at, updated_at) VALUES
('p-admin-001',   'u-admin-001',   'Quản Trị',  'Phạm',   'Phạm Quản Trị',  'MALE',   '0909000001', 'Quận 1, TP. Hồ Chí Minh', 'TP. Hồ Chí Minh', 'Vietnam', 'vi',
 'https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?auto=format&fit=crop&w=300&q=80',
 'Quản trị viên nền tảng giáo dục trực tuyến EduVN.', NOW() - INTERVAL 180 DAY, NOW()),

('p-teacher-001', 'u-teacher-001', 'Đức Minh',  'Nguyễn', 'Nguyễn Đức Minh','MALE',   '0909000101', 'Quận 3, TP. Hồ Chí Minh', 'TP. Hồ Chí Minh', 'Vietnam', 'vi',
 'https://images.unsplash.com/photo-1560250097-0b93528c311a?auto=format&fit=crop&w=300&q=80',
 'Principal Backend Engineer với 10 năm kinh nghiệm xây dựng hệ thống Java Spring Boot, Redis và Microservices chịu tải cao.', NOW() - INTERVAL 150 DAY, NOW()),

('p-teacher-002', 'u-teacher-002', 'Thảo Linh', 'Trần',   'Trần Thảo Linh', 'FEMALE', '0909000102', 'Cầu Giấy, Hà Nội',        'Hà Nội',          'Vietnam', 'vi',
 'https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?auto=format&fit=crop&w=300&q=80',
 'Senior Frontend Architect chuyên sâu về React, TypeScript, Design Systems và tối ưu trải nghiệm người dùng.', NOW() - INTERVAL 140 DAY, NOW()),

('p-teacher-003', 'u-teacher-003', 'Quốc Hùng', 'Lê',     'Lê Quốc Hùng',   'MALE',   '0909000103', 'Hải Châu, Đà Nẵng',       'Đà Nẵng',         'Vietnam', 'vi',
 'https://images.unsplash.com/photo-1519085360753-af0119f7cbe7?auto=format&fit=crop&w=300&q=80',
 'AWS Certified Solutions Architect & DevOps Lead. Chuyên triển khai Docker, Kubernetes và CI/CD cho doanh nghiệp.', NOW() - INTERVAL 130 DAY, NOW()),

('p-teacher-004', 'u-teacher-004', 'Lan Anh',   'Phạm',   'Phạm Lan Anh',   'FEMALE', '0909000104', 'Quận 7, TP. Hồ Chí Minh', 'TP. Hồ Chí Minh', 'Vietnam', 'vi',
 'https://images.unsplash.com/photo-1580489944761-15a19d654956?auto=format&fit=crop&w=300&q=80',
 'Lead Database & Mobile Engineer với hơn 8 năm kinh nghiệm thiết kế MySQL hiệu năng cao và ứng dụng Flutter.', NOW() - INTERVAL 120 DAY, NOW()),

('p-student-002', 'u-student-002', 'Thu Hà',    'Lê',     'Lê Thu Hà',      'FEMALE', '0909000202', 'Bình Thạnh, TP. Hồ Chí Minh', 'TP. Hồ Chí Minh', 'Vietnam', 'vi',
 'https://images.unsplash.com/photo-1438761681033-6461ffad8d80?auto=format&fit=crop&w=300&q=80',
 'Sinh viên năm cuối ngành Kỹ thuật Phần mềm, đam mê lập trình Web Fullstack.', NOW() - INTERVAL 60 DAY, NOW());

-- Cập nhật đẹp tên tiếng Việt cho student@eduvn.vn vừa đăng ký
UPDATE profiles SET first_name = 'Minh Khôi', last_name = 'Nguyễn', full_name = 'Nguyễn Minh Khôi',
  avatar = 'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?auto=format&fit=crop&w=300&q=80',
  bio = 'Học viên lập trình Web & Cloud tại EduVN.'
WHERE user_id = (SELECT id FROM users WHERE email = 'student@eduvn.vn' LIMIT 1);

-- 4. Categories (khớp chuẩn icon map FE)
INSERT IGNORE INTO categories (id, name, description, created_at, updated_at) VALUES
('cat-backend',  'Backend',  'Xây dựng API, kiến trúc hệ thống, bảo mật và xử lý dữ liệu phía máy chủ.', NOW(), NOW()),
('cat-frontend', 'Frontend', 'Thiết kế giao diện hiện đại với HTML, CSS, JavaScript, React và TypeScript.', NOW(), NOW()),
('cat-devops',   'DevOps',   'Docker, Kubernetes, CI/CD và triển khai ứng dụng thực tế lên AWS Cloud.', NOW(), NOW()),
('cat-database', 'Database', 'Thiết kế lược đồ, tối ưu truy vấn SQL, đánh index và hệ quản trị MySQL/Redis.', NOW(), NOW()),
('cat-mobile',   'Mobile',   'Phát triển ứng dụng di động đa nền tảng Android & iOS với Flutter.', NOW(), NOW());

-- 5. Courses (8 khóa học chất lượng — 6 trả phí + 2 miễn phí)
INSERT IGNORE INTO courses (id, user_id, title, description, thumbnail_url, price, status, average_rating, total_reviews, total_enrollments, created_at, updated_at) VALUES
('course-spring-boot', 'u-teacher-001',
 'Java Spring Boot 3 & Microservices Thực chiến từ A–Z',
 'Làm chủ Spring Boot 3, Spring Security OAuth2/JWT, JPA Hibernate, Redis Caching và thiết kế RESTful API chuẩn doanh nghiệp qua dự án thực tế.',
 'https://images.unsplash.com/photo-1555066931-4365d14bab8c?auto=format&fit=crop&w=800&q=80',
 899000.00, 'PUBLISHED', 4.90, 2, 342, NOW() - INTERVAL 45 DAY, NOW()),

('course-react-ts', 'u-teacher-002',
 'React & TypeScript Chuyên sâu: Xây dựng Ứng dụng Production',
 'Học cách tổ chức kiến trúc Frontend bài bản với React 19, TypeScript, quản lý state, tối ưu hiệu năng render và xây dựng Design System.',
 'https://images.unsplash.com/photo-1633356122544-f134324a6cee?auto=format&fit=crop&w=800&q=80',
 799000.00, 'PUBLISHED', 4.85, 1, 285, NOW() - INTERVAL 40 DAY, NOW()),

('course-docker-aws', 'u-teacher-003',
 'Docker, Kubernetes & Deploy Hệ thống lên AWS Cloud',
 'Đóng gói ứng dụng với Dockerfile, Docker Compose, cấu hình Nginx Reverse Proxy, HTTPS và triển khai thực tế lên AWS EC2, RDS và ElastiCache.',
 'https://images.unsplash.com/photo-1667372393119-3d4c48d07fc9?auto=format&fit=crop&w=800&q=80',
 990000.00, 'PUBLISHED', 4.90, 1, 214, NOW() - INTERVAL 35 DAY, NOW()),

('course-mysql-perf', 'u-teacher-004',
 'Thiết kế Cơ sở dữ liệu MySQL & Tối ưu Hiệu năng Truy vấn',
 'Nắm vững chuẩn hóa dữ liệu, đánh B-Tree Index, phân tích EXPLAIN Plan, Transaction Isolation và xử lý khóa ngoại cho hệ thống nhiều người dùng.',
 'https://images.unsplash.com/photo-1544383835-bda2bc66a55d?auto=format&fit=crop&w=800&q=80',
 590000.00, 'PUBLISHED', 4.80, 1, 196, NOW() - INTERVAL 30 DAY, NOW()),

('course-flutter-app', 'u-teacher-004',
 'Lập trình Flutter Đa nền tảng: Xây dựng App E-Commerce',
 'Từ Widget cơ bản đến State Management, tích hợp REST API, thanh toán QR và phát hành ứng dụng hoàn chỉnh trên cả Android lẫn iOS.',
 'https://images.unsplash.com/photo-1512941937669-90a1b58e7e9c?auto=format&fit=crop&w=800&q=80',
 749000.00, 'PUBLISHED', 4.75, 1, 168, NOW() - INTERVAL 25 DAY, NOW()),

('course-html-css-free', 'u-teacher-002',
 'HTML, CSS & JavaScript Nền tảng cho Người mới bắt đầu',
 'Khóa học miễn phí giúp bạn xây dựng giao diện web responsive chuẩn hiện đại với Flexbox, CSS Grid và JavaScript ES6+ từ con số 0.',
 'https://images.unsplash.com/photo-1461749280684-dccba630e2f6?auto=format&fit=crop&w=800&q=80',
 0.00, 'PUBLISHED', 4.90, 1, 512, NOW() - INTERVAL 20 DAY, NOW()),

('course-redis-async', 'u-teacher-001',
 'Redis Caching & Xử lý Bất đồng bộ trong Hệ thống Lớn',
 'Ứng dụng Redis Cache, Rate Limiting, Distributed Lock và Spring @Async Event để giảm tải Database và tăng tốc phản hồi API gấp 10 lần.',
 'https://images.unsplash.com/photo-1558494949-ef010cbdcc31?auto=format&fit=crop&w=800&q=80',
 650000.00, 'PUBLISHED', 4.80, 1, 143, NOW() - INTERVAL 15 DAY, NOW()),

('course-git-pro-free', 'u-teacher-003',
 'Nhập môn Git, GitHub & Quy trình Làm việc nhóm Chuẩn Doanh nghiệp',
 'Thành thạo Git Branching, Conventional Commits, Pull Request Review và xử lý conflict mượt mà như kỹ sư phần mềm chuyên nghiệp.',
 'https://images.unsplash.com/photo-1618401471353-b98afee0b2eb?auto=format&fit=crop&w=800&q=80',
 0.00, 'PUBLISHED', 4.85, 1, 420, NOW() - INTERVAL 10 DAY, NOW());

INSERT IGNORE INTO course_categories (course_id, category_id) VALUES
('course-spring-boot',  'cat-backend'),
('course-react-ts',     'cat-frontend'),
('course-docker-aws',   'cat-devops'),
('course-mysql-perf',   'cat-database'),
('course-flutter-app',  'cat-mobile'),
('course-html-css-free','cat-frontend'),
('course-redis-async',  'cat-backend'),
('course-redis-async',  'cat-database'),
('course-git-pro-free', 'cat-devops');

-- 6. Sections & Lessons (đầy đủ để xem chi tiết giáo trình & học thử trên phòng học)
INSERT IGNORE INTO sections (id, course_id, title, order_index) VALUES
('sec-sb-1', 'course-spring-boot', 'Chương 1: Kiến trúc Spring Boot 3 & Thiết lập dự án', 0),
('sec-sb-2', 'course-spring-boot', 'Chương 2: Bảo mật JWT, Refresh Token & Phân quyền', 1),
('sec-fe-1', 'course-html-css-free', 'Chương 1: Nền tảng HTML5 & CSS Flexbox/Grid', 0),
('sec-fe-2', 'course-html-css-free', 'Chương 2: JavaScript ES6+ & Tương tác DOM', 1),
('sec-aw-1', 'course-docker-aws', 'Chương 1: Đóng gói ứng dụng với Dockerfile & Docker Compose', 0);

INSERT IGNORE INTO lessons (id, section_id, title, content_type, content_url, duration_in_seconds, order_index) VALUES
('les-sb-1', 'sec-sb-1', 'Bài 1: Tổng quan kiến trúc dự án E-Learning thực tế', 'VIDEO', 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4', 720, 0),
('les-sb-2', 'sec-sb-1', 'Bài 2: Cấu hình Spring Data JPA, MySQL & MapStruct', 'VIDEO', 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4', 960, 1),
('les-sb-3', 'sec-sb-2', 'Bài 3: Thiết kế luồng Access Token + Refresh Token Rotation', 'VIDEO', 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4', 1080, 0),
('les-sb-4', 'sec-sb-2', 'Bài 4: Chống Reuse Attack & Thu hồi phiên đăng nhập', 'VIDEO', 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4', 840, 1),
('les-fe-1', 'sec-fe-1', 'Bài 1: Xây dựng bố cục chuẩn với CSS Grid & Flexbox', 'VIDEO', 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4', 650, 0),
('les-fe-2', 'sec-fe-1', 'Bài 2: Thiết kế Responsive cho Desktop, Tablet và Mobile', 'VIDEO', 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4', 780, 1),
('les-fe-3', 'sec-fe-2', 'Bài 3: Fetch API & Xử lý Async/Await chuẩn', 'VIDEO', 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4', 900, 0),
('les-aw-1', 'sec-aw-1', 'Bài 1: Viết Multi-stage Dockerfile tối ưu cho Spring Boot', 'VIDEO', 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4', 810, 0);

-- 7. Enrollments & Reviews mẫu
INSERT IGNORE INTO enrollment (id, user_id, course_id, enrollment_date) VALUES
('enr-demo-001', 'u-student-002', 'course-spring-boot', NOW() - INTERVAL 14 DAY),
('enr-demo-002', 'u-student-002', 'course-html-css-free', NOW() - INTERVAL 10 DAY);

INSERT IGNORE INTO review (id, user_id, course_id, rating, comment, created_at) VALUES
('rev-demo-001', 'u-student-002', 'course-spring-boot', 5, 'Khóa học cực kỳ thực tế, phần bảo mật JWT và xử lý giao dịch giải thích rất dễ hiểu!', NOW() - INTERVAL 5 DAY),
('rev-demo-002', 'u-student-002', 'course-html-css-free', 5, 'Lộ trình rõ ràng cho người mới, ví dụ giao diện rất đẹp và áp dụng được ngay.', NOW() - INTERVAL 3 DAY);

-- Ghi danh sẵn 1 khóa học miễn phí cho student@eduvn.vn để vào phòng học test ngay
INSERT IGNORE INTO enrollment (id, user_id, course_id, enrollment_date)
SELECT 'enr-demo-003', id, 'course-html-css-free', NOW() - INTERVAL 2 DAY
FROM users WHERE email = 'student@eduvn.vn' LIMIT 1;

-- 8. Đồng bộ chính xác total_enrollments, total_reviews, average_rating trên bảng courses từ dữ liệu thật
UPDATE courses c
SET
  c.total_enrollments = (SELECT COUNT(*) FROM enrollment e WHERE e.course_id = c.id),
  c.total_reviews     = (SELECT COUNT(*) FROM review r WHERE r.course_id = c.id),
  c.average_rating    = COALESCE((SELECT ROUND(AVG(r.rating), 2) FROM review r WHERE r.course_id = c.id), 0.00);
