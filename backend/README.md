# Task Management Backend

Backend Spring Boot cho hệ thống Task Management. Tài liệu này mô tả cấu trúc source, cấu hình chạy local, database và phần Authentication hiện có.

## Trạng Thái Hiện Tại

Backend hiện đã có phần nền cho **Auth Phase 1**:

- Đăng ký tài khoản.
- Đăng nhập.
- Cấp access token JWT.
- Lưu refresh token dạng hash trong database.
- Refresh token để trong HttpOnly cookie.
- Refresh token rotation.
- Phát hiện refresh token cũ bị dùng lại.
- Logout và revoke refresh token.
- Cấu hình security để các API khác sau này bắt buộc có access token.

Các entity cho Phase 1 đã có sẵn: user, refresh token, project, task, comment. API CRUD cho project/task/comment chưa được triển khai trong phần hiện tại.

## Tech Stack

- Java 17
- Spring Boot 4.1
- Spring Web MVC
- Spring Security
- Spring Data JPA
- MySQL
- Lombok

## Chạy Backend

Yêu cầu trước khi chạy:

- MySQL server đang bật.
- User MySQL có quyền tạo database/table.

Chạy app:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Chạy test:

```powershell
cd backend
.\mvnw.cmd test
```

Backend chạy ở:

```text
http://localhost:8080
```

## Cấu Hình Database

File cấu hình nằm ở:

[application.properties](src/main/resources/application.properties)

Backend có thể đọc thêm file `.env` ở thư mục `backend`:

[.env.example](.env.example)

Tạo file `.env` từ `.env.example` và điền thông tin local:

```properties
MYSQL_HOST=localhost
MYSQL_PORT=3306
MYSQL_DATABASE=task_management
MYSQL_USERNAME=root
MYSQL_PASSWORD=your_mysql_password
JWT_SECRET=change-this-to-a-long-random-local-secret
```

`.env` là file local và không commit lên Git.

Đoạn cấu hình datasource:

```properties
spring.datasource.url=jdbc:mysql://${MYSQL_HOST:localhost}:${MYSQL_PORT:3306}/${MYSQL_DATABASE:task_management}?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh
spring.datasource.username=${MYSQL_USERNAME:your_username}
spring.datasource.password=${MYSQL_PASSWORD:your_password}
```

Các biến cấu hình:

```text
MYSQL_HOST
MYSQL_PORT
MYSQL_DATABASE
MYSQL_USERNAME
MYSQL_PASSWORD
JWT_SECRET
```

`JWT_SECRET` có giá trị mặc định cho môi trường local. Môi trường production cần dùng secret riêng qua biến môi trường.

## Cấu Trúc Source

```text
src/main/java/edu/ptit/taskmanagement
├── controller      # Nhận request HTTP
├── dto             # Request/response object
├── entity          # Mapping database
├── exception       # Format lỗi trả về client
├── repository      # Truy vấn database
├── security        # JWT, filter, security config, rate limit
└── service         # Business logic
```

Các file chính:

- [AuthController.java](src/main/java/edu/ptit/taskmanagement/controller/AuthController.java)
- [AuthService.java](src/main/java/edu/ptit/taskmanagement/service/AuthService.java)
- [RefreshTokenService.java](src/main/java/edu/ptit/taskmanagement/service/RefreshTokenService.java)
- [SecurityConfig.java](src/main/java/edu/ptit/taskmanagement/security/SecurityConfig.java)
- [JwtAuthenticationFilter.java](src/main/java/edu/ptit/taskmanagement/security/JwtAuthenticationFilter.java)
- [JwtService.java](src/main/java/edu/ptit/taskmanagement/security/JwtService.java)

## Database Hiện Tại

Phase 1 dùng các bảng chính:

- `users`: tài khoản đăng nhập.
- `refresh_tokens`: refresh token hash, trạng thái revoke/rotate.
- `projects`: project thuộc user.
- `tasks`: task thuộc project.
- `comments`: comment thuộc task.

Sơ đồ quan hệ:

```mermaid
erDiagram
    users ||--o{ refresh_tokens : owns
    users ||--o{ projects : owns
    users ||--o{ comments : writes
    projects ||--o{ tasks : contains
    tasks ||--o{ comments : has
    refresh_tokens ||--o| refresh_tokens : replaces
```

Entity liên quan:

- [User.java](src/main/java/edu/ptit/taskmanagement/entity/User.java)
- [RefreshToken.java](src/main/java/edu/ptit/taskmanagement/entity/RefreshToken.java)
- [Project.java](src/main/java/edu/ptit/taskmanagement/entity/Project.java)
- [Task.java](src/main/java/edu/ptit/taskmanagement/entity/Task.java)
- [Comment.java](src/main/java/edu/ptit/taskmanagement/entity/Comment.java)

## Cơ Chế Auth

Auth dùng 2 loại token:

**Access token**

- Là JWT.
- Sống 15 phút.
- Trả về trong response body.
- Frontend dùng access token để gọi API nghiệp vụ.
- Khi gọi API protected sẽ gửi:

```http
Authorization: Bearer <access_token>
```

**Refresh token**

- Sống 7 ngày.
- Backend gửi bằng HttpOnly cookie.
- Frontend không đọc được trực tiếp bằng JavaScript.
- Database chỉ lưu hash của refresh token.
- Dùng để xin access token mới.
- Mỗi lần refresh thành công sẽ tạo refresh token mới và revoke token cũ.

Flow login/register:

```text
Client gửi email/password
-> Backend validate
-> Password được hash bằng BCrypt
-> Backend tạo access token JWT
-> Backend tạo refresh token random
-> DB lưu hash(refresh token)
-> Body trả access token
-> Header Set-Cookie trả refresh token
```

Flow refresh:

```text
Client gọi /auth/refresh
-> Browser tự gửi refreshToken cookie
-> Backend hash token đó rồi tìm trong DB
-> Nếu token hợp lệ thì revoke token cũ
-> Tạo token mới
-> Trả access token mới
-> Set cookie refresh token mới
```

Flow logout:

```text
Client gọi /auth/logout
-> Browser gửi refreshToken cookie
-> Backend revoke refresh token hiện tại
-> Backend clear cookie
```

Reuse detection:

```text
Nếu một refresh token đã revoked mà lại được dùng tiếp
-> xem như có khả năng token bị lộ
-> revoke toàn bộ refresh token còn active của user
-> user phải login lại
```

## Auth API

Base URL:

```text
http://localhost:8080/api/v1/auth
```

### Register

```http
POST /register
Content-Type: application/json
```

```json
{
  "email": "test@example.com",
  "password": "password123"
}
```

Trả về `201 Created`, body có access token, header có refresh token cookie.

### Login

```http
POST /login
Content-Type: application/json
```

```json
{
  "email": "test@example.com",
  "password": "password123"
}
```

Trả về `200 OK`, body có access token, header có refresh token cookie.

### Refresh

```http
POST /refresh
```

Không cần body. Postman/browser phải giữ cookie `refreshToken` từ login/register.

### Logout

```http
POST /logout
```

Không cần body. Backend revoke refresh token và clear cookie.

## Test Nhanh Bằng Postman

1. Gọi `POST /api/v1/auth/register`.
2. Xem body có `accessToken`.
3. Xem tab Cookies có `refreshToken`.
4. Gọi `POST /api/v1/auth/refresh`.
5. Kiểm tra access token mới và cookie mới.
6. Gọi `POST /api/v1/auth/logout`.
7. Kiểm tra cookie bị clear.

Nếu `/refresh` hoặc `/logout` trả `Refresh token cookie is missing`, thường là do Postman chưa lưu cookie hoặc request không gửi cookie.

## Security

- App dùng stateless JWT, không dùng session login mặc định của Spring.
- Auth endpoints public: register, login, refresh, logout.
- Các endpoint khác sẽ cần access token.
- `JwtAuthenticationFilter` đọc `Authorization: Bearer ...`.
- `CurrentUser` sẽ dùng ở service layer sau này để check owner/project/task.
- Rate limit đang để `100 requests/minute`.
