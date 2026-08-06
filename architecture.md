# HỆ THỐNG QUẢN LÝ CÔNG VIỆC

## Thiết kế kiến trúc

**Kiến trúc:** Modular Monolith  
**Backend:** Java Spring Boot  
**Frontend:** React + Vite  
**Cơ sở dữ liệu:** MySQL  
**Lưu trữ tệp:** MinIO  
**Email:** Mailtrap  
**Realtime:** Spring WebSocket + STOMP  
**Tích hợp ngoài:** Slack Incoming Webhook  

---

# 1. Mục tiêu

Tài liệu mô tả kiến trúc kỹ thuật chuẩn của hệ thống, gồm:

- Kiến trúc tổng thể.
- Cấu trúc Backend theo package-by-feature.
- Cấu trúc Frontend theo feature.
- Thiết kế cơ sở dữ liệu.
- Authentication và authorization.
- Task state machine.
- API và error response.
- Attachment.
- Email.
- Realtime.
- Notification.
- Slack.
- Chiến lược kiểm thử.

---

# 2. Quyết định kiến trúc

| ID     | Quyết định                                  | Nội dung                                                                                       |
| ------ | ------------------------------------------- | ---------------------------------------------------------------------------------------------- |
| ADR-01 | Modular Monolith                            | Toàn bộ chức năng chạy trong một ứng dụng Spring Boot nhưng được tách thành các module độc lập |
| ADR-02 | Package-by-feature                          | Mỗi chức năng có `api`, `application`, `domain` và `infrastructure` rõ ràng                    |
| ADR-03 | Authorization ở service layer               | Controller không tự kiểm tra quyền; mọi quyền truy cập được kiểm tra trước khi thực hiện nghiệp vụ |
| ADR-04 | `project_members` là nguồn phân quyền chính | Owner, Editor và Viewer được xác định từ membership                                            |
| ADR-05 | REST xử lý dữ liệu                          | WebSocket chỉ phát sự kiện sau khi transaction thành công                                      |
| ADR-06 | Refresh token qua HttpOnly cookie           | Access token lưu trong memory, refresh token lưu hash trong database                           |
| ADR-07 | External adapter                            | MinIO, Mailtrap và Slack được truy cập qua interface                                           |
| ADR-08 | Event sau commit                            | Lỗi email, WebSocket hoặc Slack không rollback nghiệp vụ                                       |
| ADR-09 | HTTP 404 và 403                             | User không thuộc Project nhận 404; member thiếu quyền nhận 403                                 |
| ADR-10 | Trạng thái Task chuẩn                       | `TODO`, `IN_PROGRESS`, `DONE`                                                                  |
| ADR-11 | DTO boundary                                | REST API chỉ nhận Request DTO và trả Response DTO, không expose JPA Entity                     |
| ADR-12 | Permission service tập trung                | Project và Task authorization phải đi qua `member.application.service.ProjectPermissionService` |

---

# 3. Cấu trúc repository

| Thư mục              | Nội dung                                                  |
| -------------------- | --------------------------------------------------------- |
| `backend`            | Spring Boot Backend                                       |
| `frontend`           | React Frontend                                            |
| `docs`               | Project Plan, Architecture Design, sơ đồ và tài liệu demo |
| `docker-compose.yml` | MySQL và MinIO                                            |
| `.env.example`       | Biến môi trường mẫu                                       |
| `README.md`          | Hướng dẫn chạy dự án                                      |

Các thư mục `backend/target` và `frontend/node_modules` không được commit.

---

# 4. Kiến trúc tổng thể

## 4.1 Component Diagram

```plantuml
@startuml
title Component Diagram - Task Management System

left to right direction
skinparam componentStyle uml2
skinparam shadowing false

actor "Owner / Editor / Viewer" as User

component "React SPA" as Frontend
component "Spring Boot\nModular Monolith" as Backend
database "MySQL" as MySQL
component "MinIO" as MinIO
component "Mailtrap" as Mailtrap
component "Slack" as Slack

User --> Frontend : Sử dụng hệ thống
Frontend --> Backend : REST /api/v1
Frontend --> Backend : STOMP WebSocket
Backend --> MySQL : JPA / JDBC
Backend --> MinIO : S3-compatible API
Backend --> Mailtrap : SMTP
Backend --> Slack : Incoming Webhook

@enduml
```

## 4.2 Trách nhiệm thành phần

| Thành phần  | Trách nhiệm                                                              |
| ----------- | ------------------------------------------------------------------------ |
| React SPA   | Giao diện, routing, form, state, REST client và STOMP client             |
| Spring Boot | Authentication, authorization, business rule, transaction và integration |
| MySQL       | Dữ liệu nghiệp vụ, membership, token hash và notification                |
| MinIO       | Lưu nội dung Attachment                                                  |
| Mailtrap    | Nhận email trong môi trường test                                         |
| Slack       | Nhận outbound webhook                                                    |

---

# 5. Cấu trúc Backend

## 5.1 Package gốc

| Package               | Nội dung                                                                  |
| --------------------- | ------------------------------------------------------------------------- |
| `common`              | Exception, response, security, validation và application event dùng chung |
| `auth`                | Register, Login, Refresh, Logout                                          |
| `user`                | Thông tin User                                                            |
| `project`             | Project CRUD                                                              |
| `member`              | Project member và role                                                    |
| `task`                | Task CRUD, state machine, assignee và watcher                             |
| `comment`             | Comment CRUD                                                              |
| `attachment`          | Metadata và MinIO adapter                                                 |
| `notification`        | Notification trong ứng dụng                                               |
| `realtime`            | WebSocket, STOMP và subscription authorization                            |
| `integration.email`   | Mailtrap adapter                                                          |
| `integration.webhook` | Slack webhook adapter                                                     |

## 5.2 Cấu trúc chuẩn trong mỗi module

| Tầng           | Package                     | Nội dung                               |
| -------------- | --------------------------- | -------------------------------------- |
| API            | `api.controller`            | REST Controller                        |
| API            | `api.dto`                   | Request và Response DTO                |
| Application    | `application.service`       | Use case, transaction và authorization |
| Application    | `application.mapper`        | Chuyển Entity sang DTO                 |
| Domain         | `domain.entity`             | JPA Entity                             |
| Domain         | `domain.enums`              | Enum của module                        |
| Domain         | `domain.rule`               | Business rule                          |
| Infrastructure | `infrastructure.repository` | Spring Data JPA Repository             |
| Infrastructure | `infrastructure.adapter`    | MinIO, Mail hoặc Webhook adapter       |

## 5.3 Ví dụ cấu trúc bắt buộc

```text
auth/
  api/
    controller/
    dto/
  application/
    mapper/
    service/
  domain/
    entity/
  infrastructure/
    repository/

project/
  api/
    controller/
    dto/
  application/
    mapper/
    service/
  domain/
    entity/
  infrastructure/
    repository/

member/
  application/
    mapper/
    service/
  domain/
    entity/
    enums/
  infrastructure/
    repository/
```

## 5.4 Package Diagram Backend

```plantuml
@startuml
title Package Diagram - Backend Modular Monolith

skinparam packageStyle rectangle
skinparam shadowing false

package "edu.ptit.taskmanagement" {
  package "common" {
    package "exception"
    package "response"
    package "security"
    package "validation"
    package "event"
  }

  package "auth" {
    package "api"
    package "application"
    package "domain"
    package "infrastructure"
  }

  package "user"
  package "project"
  package "member"
  package "task"
  package "comment"
  package "attachment"
  package "notification"
  package "realtime"

  package "integration" {
    package "email"
    package "webhook"
  }
}

auth ..> common
user ..> common
project ..> common
member ..> project
task ..> project
task ..> member
comment ..> task
attachment ..> task
notification ..> task
realtime ..> notification
realtime ..> member
integration ..> common

@enduml
```

## 5.5 Luồng xử lý Backend

```plantuml
@startuml
title Component Diagram - Backend Request Flow

left to right direction
skinparam componentStyle uml2
skinparam shadowing false

component "Controller" as Controller
component "Application Service" as Service
component "Permission Service" as Permission
component "Mapper" as Mapper
component "Domain Rule" as Rule
interface "Repository Port" as Repository
component "JPA Repository Adapter" as JpaRepository
database "MySQL" as MySQL

Controller --> Service : Request DTO
Service --> Permission : Kiểm tra quyền
Service --> Rule : Kiểm tra nghiệp vụ
Service --> Repository : Đọc / ghi dữ liệu
Service --> Mapper : Map Entity -> Response DTO
JpaRepository ..|> Repository
JpaRepository --> MySQL : JPA / SQL

@enduml
```

## 5.6 Quy tắc Backend

- Controller không gọi trực tiếp Repository.
- Controller chỉ gọi Application Service.
- Service quản lý transaction.
- Authorization được kiểm tra tại Application Service.
- Project và Task authorization phải đi qua `member.application.service.ProjectPermissionService`.
- Generic Update Task không được thay đổi status.
- Status chỉ thay đổi qua Task state machine service.
- API trả DTO, không trả trực tiếp Entity.
- Entity chỉ tồn tại ở `domain`, không được trả thẳng qua controller.
- Mapper nằm ở `application.mapper` và chịu trách nhiệm chuyển Entity sang Response DTO.
- Module giao tiếp qua Service hoặc interface rõ ràng.
- Exception dùng chung được xử lý bởi `GlobalExceptionHandler`.

## 5.7 Quy ước triển khai bắt buộc

1. Mỗi feature mới phải tạo đủ ít nhất `api`, `application`, `domain`, `infrastructure`.
2. Nếu feature có endpoint REST, phải có `api.dto` và `application.mapper`.
3. Controller không được inject repository.
4. Repository không được trả trực tiếp ra HTTP response.
5. Mọi action liên quan `Project`, `Task`, `Comment`, `Attachment` phải đi qua permission service của module `member`.
6. Nếu user không thuộc project thì trả `404`; nếu là member nhưng thiếu role thì trả `403`.

---

# 6. Cấu trúc Frontend

## 6.1 Package gốc

| Thư mục         | Nội dung                                       |
| --------------- | ---------------------------------------------- |
| `app`           | App, provider và layout                        |
| `api`           | Axios client và interceptor dùng chung         |
| `auth`          | Login, Register, AuthContext và ProtectedRoute |
| `projects`      | Project pages, component và API                |
| `tasks`         | Task pages, component và API                   |
| `comments`      | Comment component và API                       |
| `members`       | Member management                              |
| `attachments`   | Upload, download và danh sách tệp              |
| `notifications` | Notification bell và unread state              |
| `realtime`      | STOMP client và subscription                   |
| `shared`        | Component, hook và utility dùng chung          |
| `routes`        | Route configuration                            |

## 6.2 Cấu trúc trong mỗi feature

| Thư mục      | Nội dung                         |
| ------------ | -------------------------------- |
| `api`        | Hàm gọi API của feature          |
| `components` | Component chỉ dùng trong feature |
| `pages`      | Trang của feature                |
| `hooks`      | Custom hook                      |
| `context`    | Context riêng nếu cần            |
| `utils`      | Hàm hỗ trợ của feature           |

## 6.3 Package Diagram Frontend

```plantuml
@startuml
title Package Diagram - React Frontend

skinparam packageStyle rectangle
skinparam shadowing false

package "src" {
  package "app"
  package "api"
  package "auth"
  package "projects"
  package "tasks"
  package "comments"
  package "members"
  package "attachments"
  package "notifications"
  package "realtime"
  package "shared"
  package "routes"
}

app ..> routes
app ..> auth
auth ..> api
projects ..> api
tasks ..> api
comments ..> api
members ..> api
attachments ..> api
notifications ..> api
realtime ..> auth
realtime ..> notifications

projects ..> shared
tasks ..> shared
comments ..> shared
members ..> shared
attachments ..> shared

@enduml
```

## 6.4 Quản lý state

| Dữ liệu                      | Nơi quản lý                    |
| ---------------------------- | ------------------------------ |
| Access token và current user | `AuthContext`                  |
| Refresh token                | HttpOnly cookie                |
| Project và Task data         | State hoặc hook của feature    |
| Search, filter và pagination | URL query và feature state     |
| STOMP connection             | Realtime provider              |
| Unread notification          | Notification context hoặc hook |

---

# 7. Thiết kế cơ sở dữ liệu

## 7.1 Quy tắc dữ liệu

- ERD bên dưới là mô hình đích sau Phase 3. Mỗi Phase phải tạo schema bằng migration, không tạo sẵn bảng chưa dùng.
- Flyway là nguồn duy nhất thay đổi schema; `V1__create_phase_1_schema.sql` tạo sáu bảng Phase 1 và Hibernate chạy với `ddl-auto=validate`.
- Database local từng được Hibernate tạo bằng `ddl-auto=update` phải được tạo lại một lần trước khi áp dụng V1; không baseline một schema chưa được kiểm soát.
- Đây là physical ERD theo Crow's Foot: mỗi quan hệ N–N được tách thành hai quan hệ 1–N qua bảng nối, không dùng UML association class.
- Phase 1 gồm `users`, `refresh_tokens`, `projects`, `project_members`, `tasks`, `comments`.
- Phase 2 bổ sung `task_watchers`, `attachments` và `tasks.assignee_id`.
- Phase 3 bổ sung `notification_events` và `notification_recipients`.
- Khi tạo Project, hệ thống tạo luôn một `project_members` record với role `OWNER`.
- Mọi kiểm tra quyền Project dựa vào `project_members`.
- `projects.created_by` chỉ là dữ liệu audit, không phải nguồn xác định Owner hiện tại.
- `tasks(project_id, assignee_id)` tham chiếu `project_members(project_id, user_id)`, nên assignee luôn là member của đúng Project.
- Watcher, người viết Comment và người upload Attachment phải là member của Project tại thời điểm thao tác; service kiểm tra vì quan hệ này đi qua Task.
- Comment có tối đa hai cấp: comment gốc có `parent_comment_id = NULL`, reply tham chiếu trực tiếp comment gốc; backend từ chối reply của một reply.
- Xóa Comment là soft delete qua `deleted_at`; nội dung bị ẩn nhưng reply và cấu trúc hội thoại được giữ lại.
- Một Project luôn phải còn ít nhất một Owner.
- Một Task có tối đa 5 Attachment.
- Mỗi Attachment tối đa 10 MB.
- Refresh token chỉ lưu hash.
- Khi rotate hoặc revoke refresh token, repository khóa bản ghi token bằng `PESSIMISTIC_WRITE`; không dùng cột `version` cho refresh token.
- Email được trim, chuyển lowercase trước khi lưu và có unique constraint.
- Các giá trị thời gian được lưu theo UTC bằng `DATETIME(6)`.
- `projects.description` và `tasks.description` lưu Markdown nguyên bản trong cột `TEXT`; frontend render bằng parser an toàn, không render raw HTML hoặc ảnh nhúng.
- `role`, `status`, `priority` và `notification type` là các miền giá trị có `CHECK` constraint.
- Mỗi `notification_events` tham chiếu đúng một target trong `project_id`, `task_id`, `comment_id`; không lặp lại quan hệ cha có thể suy ra bằng JOIN.
- Các bảng nối thuần túy dùng khóa chính ghép, không tạo cột `id` không mang ý nghĩa nghiệp vụ.

## 7.2 ERD

```plantuml
@startuml
title Entity Relationship Diagram - Task Management System

hide methods
hide stereotypes
hide circle
skinparam linetype ortho
skinparam shadowing false
skinparam nodesep 45
skinparam ranksep 70
skinparam classAttributeIconSize 0
skinparam classBackgroundColor white
skinparam classBorderColor #555555
skinparam ArrowColor #555555
skinparam defaultFontName Arial

entity USERS {
  * id : BIGINT <<PK>>
  --
  * email : VARCHAR(255) <<UK>>
  * password_hash : VARCHAR(255)
  * created_at : DATETIME(6)
  * updated_at : DATETIME(6)
}

entity REFRESH_TOKENS {
  * id : BIGINT <<PK>>
  --
  * user_id : BIGINT <<FK>>
  * token_hash : VARCHAR(255) <<UK>>
  * expires_at : DATETIME(6)
  revoked_at : DATETIME(6)
  replaced_by_token_id : BIGINT <<FK>>
  revoked_reason : VARCHAR(100)
  * created_at : DATETIME(6)
}

entity PROJECTS {
  * id : BIGINT <<PK>>
  --
  * created_by : BIGINT <<FK>>
  * name : VARCHAR(255)
  description : TEXT
  * created_at : DATETIME(6)
  * updated_at : DATETIME(6)
}

entity PROJECT_MEMBERS {
  * project_id : BIGINT <<PK, FK>>
  * user_id : BIGINT <<PK, FK>>
  --
  * role : VARCHAR(20)
  * created_at : DATETIME(6)
}

entity TASKS {
  * id : BIGINT <<PK>>
  --
  * project_id : BIGINT <<FK>>
  assignee_id : BIGINT <<FK>>
  * title : VARCHAR(255)
  description : TEXT
  * status : VARCHAR(20)
  * priority : VARCHAR(20)
  * version : BIGINT
  * created_at : DATETIME(6)
  * updated_at : DATETIME(6)
}

entity COMMENTS {
  * id : BIGINT <<PK>>
  --
  * task_id : BIGINT <<FK>>
  * author_id : BIGINT <<FK>>
  parent_comment_id : BIGINT <<FK>>
  * content : TEXT
  deleted_at : DATETIME(6)
  * created_at : DATETIME(6)
  * updated_at : DATETIME(6)
}

entity TASK_WATCHERS {
  * task_id : BIGINT <<PK, FK>>
  * user_id : BIGINT <<PK, FK>>
  --
  * created_at : DATETIME(6)
}

entity ATTACHMENTS {
  * id : BIGINT <<PK>>
  --
  * task_id : BIGINT <<FK>>
  * uploaded_by : BIGINT <<FK>>
  * object_key : VARCHAR(500) <<UK>>
  * original_filename : VARCHAR(255)
  * content_type : VARCHAR(100)
  * size_bytes : BIGINT
  * created_at : DATETIME(6)
}

entity NOTIFICATION_EVENTS {
  * id : BIGINT <<PK>>
  --
  actor_id : BIGINT <<FK>>
  project_id : BIGINT <<FK>>
  task_id : BIGINT <<FK>>
  comment_id : BIGINT <<FK>>
  * type : VARCHAR(50)
  * payload : JSON
  * created_at : DATETIME(6)
}

entity NOTIFICATION_RECIPIENTS {
  * event_id : BIGINT <<PK, FK>>
  * user_id : BIGINT <<PK, FK>>
  --
  read_at : DATETIME(6)
}

USERS ||--o{ REFRESH_TOKENS
USERS ||--o{ PROJECTS
USERS ||--o{ PROJECT_MEMBERS
PROJECTS ||--o{ PROJECT_MEMBERS
PROJECTS ||--o{ TASKS
PROJECT_MEMBERS |o--o{ TASKS
TASKS ||--o{ COMMENTS
USERS ||--o{ COMMENTS
COMMENTS "parent 0..1" -- "0..* replies" COMMENTS : replies
TASKS ||--o{ TASK_WATCHERS
USERS ||--o{ TASK_WATCHERS
TASKS ||--o{ ATTACHMENTS
USERS ||--o{ ATTACHMENTS
USERS |o--o{ NOTIFICATION_EVENTS
PROJECTS |o--o{ NOTIFICATION_EVENTS
TASKS |o--o{ NOTIFICATION_EVENTS
COMMENTS |o--o{ NOTIFICATION_EVENTS
NOTIFICATION_EVENTS ||--|{ NOTIFICATION_RECIPIENTS
USERS ||--o{ NOTIFICATION_RECIPIENTS

' Lưới bố cục kiểu physical ERD: bảng nghiệp vụ ở hàng trên,
' bảng nối/phụ thuộc ở hàng dưới. Các đường hidden chỉ điều khiển vị trí.
USERS -[hidden]right- PROJECTS
PROJECTS -[hidden]right- TASKS
TASKS -[hidden]right- COMMENTS
COMMENTS -[hidden]right- ATTACHMENTS

USERS -[hidden]down- REFRESH_TOKENS
PROJECTS -[hidden]down- PROJECT_MEMBERS
TASKS -[hidden]down- TASK_WATCHERS
COMMENTS -[hidden]down- NOTIFICATION_EVENTS
ATTACHMENTS -[hidden]down- NOTIFICATION_RECIPIENTS

REFRESH_TOKENS -[hidden]right- PROJECT_MEMBERS
PROJECT_MEMBERS -[hidden]right- TASK_WATCHERS
TASK_WATCHERS -[hidden]right- NOTIFICATION_EVENTS
NOTIFICATION_EVENTS -[hidden]right- NOTIFICATION_RECIPIENTS

@enduml
```

## 7.3 Index

| Bảng                       | Khóa/Index                                 | Mục đích |
| -------------------------- | ------------------------------------------ | -------- |
| `users`                    | `UNIQUE(email)`                            | Email chuẩn hóa không trùng |
| `refresh_tokens`           | `UNIQUE(token_hash)`                       | Tra token bằng hash |
| `refresh_tokens`           | `(user_id, revoked_at)`                    | Thu hồi các phiên đang hoạt động |
| `refresh_tokens`           | `(expires_at)`                             | Dọn token hết hạn |
| `projects`                 | `(created_by, created_at, id)`             | Audit project theo người tạo |
| `project_members`          | `PRIMARY KEY(project_id, user_id)`         | Một user chỉ có một role trong Project |
| `project_members`          | `(user_id, project_id)`                    | Danh sách Project của user |
| `project_members`          | `(project_id, role)`                       | Kiểm tra Owner/Editor/Viewer |
| `tasks`                    | `(project_id, assignee_id)` foreign key    | Assignee thuộc đúng Project |
| `tasks`                    | `(project_id, status, priority)`           | Lọc Task |
| `tasks`                    | `(project_id, created_at, id)`             | Phân trang Task ổn định |
| `comments`                 | `(task_id, parent_comment_id, created_at, id)` | Đọc comment gốc và reply theo Task |
| `task_watchers`            | `PRIMARY KEY(task_id, user_id)`            | Không trùng watcher |
| `task_watchers`            | `(user_id, task_id)`                       | Các Task user đang theo dõi |
| `attachments`              | `UNIQUE(object_key)`                       | Mỗi object trong storage là duy nhất |
| `attachments`              | `(task_id, created_at, id)`                | Danh sách tệp của Task |
| `notification_recipients`  | `PRIMARY KEY(event_id, user_id)`           | Một event chỉ gửi một lần cho mỗi user |
| `notification_recipients`  | `(user_id, read_at, event_id)`             | Notification bell và unread state |

## 7.4 Khóa ngoại và quy tắc xóa

| Khóa ngoại | Khi bản ghi cha bị xóa |
| ---------- | ---------------------- |
| `refresh_tokens.user_id -> users.id` | `CASCADE` |
| `refresh_tokens.replaced_by_token_id -> refresh_tokens.id` | `SET NULL` |
| `projects.created_by -> users.id` | `RESTRICT`; phải chuyển/xóa Project trước khi xóa User |
| `project_members.project_id -> projects.id` | `CASCADE` |
| `project_members.user_id -> users.id` | `RESTRICT`; phải rời/chuyển quyền trước khi xóa User |
| `tasks.project_id -> projects.id` | `CASCADE` |
| `tasks.(project_id, assignee_id) -> project_members.(project_id, user_id)` | `RESTRICT`; bỏ gán trước khi xóa member |
| `comments.task_id -> tasks.id` | `CASCADE` |
| `comments.author_id -> users.id` | `RESTRICT` để giữ lịch sử tác giả |
| `comments.parent_comment_id -> comments.id` | `RESTRICT`; API soft delete comment để giữ các reply |
| `task_watchers.task_id -> tasks.id` | `CASCADE` |
| `task_watchers.user_id -> users.id` | `CASCADE` |
| `attachments.task_id -> tasks.id` | `CASCADE`; service phải xóa object trong S3/MinIO |
| `attachments.uploaded_by -> users.id` | `RESTRICT` để giữ audit |
| `notification_events.actor_id -> users.id` | `SET NULL` |
| Các FK đối tượng của `notification_events` | `SET NULL` để giữ lịch sử notification |
| `notification_recipients.event_id -> notification_events.id` | `CASCADE` |
| `notification_recipients.user_id -> users.id` | `CASCADE` |

## 7.5 Mức chuẩn hóa

- **1NF:** mỗi cột chứa một giá trị nguyên tử; danh sách member, watcher và recipient được tách thành bảng quan hệ.
- **2NF:** thuộc tính của bảng nối phụ thuộc vào toàn bộ khóa ghép, ví dụ `project_members.role` phụ thuộc vào `(project_id, user_id)`.
- **3NF:** thông tin User, Project, Task, Comment và Attachment chỉ được lưu tại bảng sở hữu dữ liệu đó; bảng khác chỉ tham chiếu bằng khóa ngoại.
- `comments.parent_comment_id` là self-reference; backend bảo đảm parent thuộc cùng Task và chỉ cho phép tối đa hai cấp.
- `notification_events` có `CHECK` bảo đảm đúng một trong `project_id`, `task_id`, `comment_id` khác `NULL`; quan hệ cha được suy ra bằng JOIN để không lưu dữ liệu bắc cầu.
- `notification_events.payload` chỉ chứa dữ liệu bổ sung để render; các định danh cần truy vấn hoặc ràng buộc được tách thành cột/FK.
- Giới hạn “Project luôn có ít nhất một Owner”, “tối đa 5 Attachment/Task” và quyền thao tác là quy tắc liên hàng, được service thực thi trong transaction.

---

# 8. Authentication

## 8.1 Token policy

| Token         | Thời hạn | Client             | Server               |
| ------------- | --------:| ------------------ | -------------------- |
| Access token  | 15 phút  | AuthContext memory | Stateless JWT        |
| Refresh token | 7 ngày   | HttpOnly cookie    | Lưu hash trong MySQL |

## 8.2 Login Sequence Diagram

```plantuml
@startuml
title Sequence Diagram - Login

actor User
boundary "LoginPage" as LoginPage
control "AuthController" as AuthController
control "AuthService" as AuthService
entity "UserRepository" as UserRepository
entity "RefreshTokenRepository" as TokenRepository
database "MySQL" as MySQL

User -> LoginPage : Nhập email và password
LoginPage -> AuthController : POST /api/v1/auth/login
AuthController -> AuthService : login(email, password)
AuthService -> UserRepository : findByEmail(email)
UserRepository -> MySQL : SELECT user
MySQL --> UserRepository : User / null
UserRepository --> AuthService : User / null

alt Sai thông tin đăng nhập
  AuthService --> AuthController : AuthenticationException
  AuthController --> LoginPage : HTTP 401 + ErrorResponse
else Đăng nhập hợp lệ
  AuthService -> AuthService : Kiểm tra BCrypt
  AuthService -> AuthService : Sinh access token
  AuthService -> AuthService : Sinh và hash refresh token
  AuthService -> TokenRepository : save(refreshTokenHash)
  TokenRepository -> MySQL : INSERT refresh token
  MySQL --> TokenRepository : Success
  TokenRepository --> AuthService : RefreshToken
  AuthService --> AuthController : Token pair
  AuthController --> LoginPage : HTTP 200 + access token\nSet-Cookie refresh token
end

@enduml
```

## 8.3 Refresh-token Rotation Sequence Diagram

```plantuml
@startuml
title Sequence Diagram - Refresh Token Rotation

boundary "Axios Interceptor" as Axios
control "AuthController" as AuthController
control "AuthService" as AuthService
entity "RefreshTokenRepository" as Repository
database "MySQL" as MySQL

Axios -> AuthController : POST /api/v1/auth/refresh\nHttpOnly cookie
AuthController -> AuthService : refresh(rawToken)
AuthService -> AuthService : Hash raw token
AuthService -> Repository : findByTokenHash(hash)
Repository -> MySQL : SELECT refresh token FOR UPDATE
MySQL --> Repository : Token / null
Repository --> AuthService : Token / null

alt Token hợp lệ và active
  AuthService -> Repository : Revoke token cũ
  Repository -> MySQL : UPDATE token cũ
  AuthService -> AuthService : Sinh token pair mới
  AuthService -> Repository : Save token mới
  Repository -> MySQL : INSERT token mới
  AuthService --> AuthController : Token pair mới
  AuthController --> Axios : HTTP 200 + access token mới\nSet-Cookie token mới

else Token đã rotate bị dùng lại
  AuthService -> Repository : revokeAllActiveByUser(userId)
  Repository -> MySQL : UPDATE tất cả token active
  AuthService --> AuthController : TokenReuseDetectedException
  AuthController --> Axios : HTTP 401

else Token hết hạn hoặc không hợp lệ
  AuthService --> AuthController : InvalidRefreshTokenException
  AuthController --> Axios : HTTP 401
end

@enduml
```

Rotation và revoke chạy trong transaction sở hữu bởi `RefreshTokenService`. Các nhánh phát hiện token hết hạn hoặc bị reuse vẫn commit trạng thái revoke trước khi trả HTTP 401; nếu rollback, token bị lộ có thể tiếp tục tồn tại như một phiên active.

## 8.4 Logout

1. Client gọi `POST /api/v1/auth/logout`.
2. Backend đọc refresh-token cookie.
3. Backend revoke token hiện tại.
4. Backend xóa cookie.
5. Backend trả HTTP 204.

---

# 9. Authorization

## 9.1 Permission matrix

| Hành động                           | Owner | Editor | Viewer |
| ----------------------------------- | -----:| ------:| ------:|
| Xem Project, Task và Comment        | Có    | Có     | Có     |
| Sửa Project                         | Có    | Không  | Không  |
| Xóa Project                         | Có    | Không  | Không  |
| Quản lý member                      | Có    | Không  | Không  |
| Tạo, sửa và xóa Task                | Có    | Có     | Không  |
| Đổi trạng thái Task                 | Có    | Có     | Không  |
| Assign Task                         | Có    | Có     | Không  |
| Watch và unwatch Task               | Có    | Có     | Có     |
| Add Comment                         | Có    | Có     | Không  |
| Sửa hoặc xóa Comment của mình       | Có    | Có     | Không  |
| Xóa Comment vi phạm của member khác | Có    | Không  | Không  |
| Upload hoặc xóa Attachment          | Có    | Có     | Không  |

## 9.2 Quy tắc quyền

- User không thuộc Project nhận HTTP 404.
- Member thiếu role nhận HTTP 403.
- Frontend ẩn action không hợp lệ.
- Backend luôn kiểm tra lại quyền tại Service.

---

# 10. Task state machine

```plantuml
@startuml
title State Machine Diagram - Task Status

state TODO
state IN_PROGRESS
state DONE

[*] --> TODO : Create Task
TODO --> IN_PROGRESS : Start
IN_PROGRESS --> TODO : Revert
IN_PROGRESS --> DONE : Complete
DONE --> IN_PROGRESS : Reopen

note right of TODO
TODO -> DONE không hợp lệ
HTTP 422
end note

note right of DONE
DONE -> TODO không hợp lệ
HTTP 422
end note

@enduml
```

Status chỉ thay đổi qua endpoint riêng:

`PATCH /api/v1/tasks/{taskId}/status`

---

# 11. API

## 11.1 Quy tắc chung

- Prefix: `/api/v1`.
- JSON dùng camelCase.
- Request DTO dùng Jakarta Validation.
- API trả DTO, không trả Entity.
- Create trả HTTP 201.
- Delete trả HTTP 204.
- `maxResults` tối đa 100.
- User ID được lấy từ SecurityContext.

## 11.2 Auth

| Method | Endpoint                | Quyền          |
| ------ | ----------------------- | -------------- |
| POST   | `/api/v1/auth/register` | Public         |
| POST   | `/api/v1/auth/login`    | Public         |
| POST   | `/api/v1/auth/refresh`  | Refresh cookie |
| POST   | `/api/v1/auth/logout`   | Refresh cookie |

## 11.3 Project và member

| Method | Endpoint                                        | Quyền         |
| ------ | ----------------------------------------------- | ------------- |
| POST   | `/api/v1/projects`                              | Authenticated |
| GET    | `/api/v1/projects`                              | Current user  |
| GET    | `/api/v1/projects/{projectId}`                  | Member        |
| PATCH  | `/api/v1/projects/{projectId}`                  | Owner         |
| DELETE | `/api/v1/projects/{projectId}`                  | Owner         |
| GET    | `/api/v1/projects/{projectId}/members`          | Member        |
| POST   | `/api/v1/projects/{projectId}/members`          | Owner         |
| PATCH  | `/api/v1/projects/{projectId}/members/{userId}/role` | Owner    |
| DELETE | `/api/v1/projects/{projectId}/members/{userId}` | Owner         |

- Thêm member bằng email đã đăng ký; không tạo invitation record riêng.
- Thao tác đổi role/xóa member khóa Project trong transaction và từ chối nếu làm mất Owner cuối cùng.

## 11.4 Task

| Method | Endpoint                             | Quyền        |
| ------ | ------------------------------------ | ------------ |
| POST   | `/api/v1/projects/{projectId}/tasks` | Owner/Editor |
| GET    | `/api/v1/projects/{projectId}/tasks` | Member       |
| GET    | `/api/v1/tasks/{taskId}`             | Member       |
| PATCH  | `/api/v1/tasks/{taskId}`             | Owner/Editor |
| PATCH  | `/api/v1/tasks/{taskId}/status`      | Owner/Editor |
| PATCH  | `/api/v1/tasks/{taskId}/assignee`    | Owner/Editor |
| POST   | `/api/v1/tasks/{taskId}/watch`       | Member       |
| DELETE | `/api/v1/tasks/{taskId}/watch`       | Member       |
| DELETE | `/api/v1/tasks/{taskId}`             | Owner/Editor |

Query:

- `keyword`: tìm không phân biệt hoa thường trong title và description, tối đa 200 ký tự.
- `status`: `TODO`, `IN_PROGRESS` hoặc `DONE`.
- `priority`: `LOW`, `MEDIUM` hoặc `HIGH`.
- `page`: chỉ số trang bắt đầu từ `0`, mặc định `0`.
- `size`: số phần tử mỗi trang, mặc định `10`, tối đa `50`.

Response:

```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 57,
  "totalPages": 6,
  "first": true,
  "last": false
}
```

Thứ tự mặc định: `createdAt DESC, id DESC`.

## 11.5 Comment

| Method | Endpoint                          | Quyền             |
| ------ | --------------------------------- | ----------------- |
| GET    | `/api/v1/tasks/{taskId}/comments` | Member            |
| POST   | `/api/v1/tasks/{taskId}/comments` | Owner/Editor      |
| POST   | `/api/v1/comments/{commentId}/replies` | Owner/Editor |
| PATCH  | `/api/v1/comments/{commentId}`    | Author            |
| DELETE | `/api/v1/comments/{commentId}`    | Author hoặc Owner |

- Endpoint tạo reply chỉ chấp nhận `commentId` của comment gốc thuộc cùng Task; reply của một reply trả `422`.
- API đọc Comment trả comment gốc kèm danh sách reply, không trả cấu trúc đệ quy sâu hơn hai cấp.

## 11.6 Attachment

| Method | Endpoint                             | Quyền        |
| ------ | ------------------------------------ | ------------ |
| POST   | `/api/v1/tasks/{taskId}/attachments` | Owner/Editor |
| GET    | `/api/v1/tasks/{taskId}/attachments` | Member       |
| GET    | `/api/v1/attachments/{id}/download`  | Member       |
| DELETE | `/api/v1/attachments/{id}`           | Owner/Editor |

- `POST` nhận multipart field `file`; tối đa 10 MB và 5 attachment trên mỗi Task.
- Chỉ nhận JPG/JPEG, PNG, PDF và DOCX; metadata nằm trong MySQL, nội dung nằm trong bucket MinIO.
- Xóa Task hoặc Project phải xóa object trong MinIO trước khi xóa metadata để không tạo orphan object.

## 11.7 Notification

| Method | Endpoint                          | Quyền              |
| ------ | --------------------------------- | ------------------ |
| GET    | `/api/v1/notifications`           | Current user       |
| PATCH  | `/api/v1/notifications/{id}/read` | Notification owner |
| PATCH  | `/api/v1/notifications/read-all`  | Current user       |

## 11.8 OpenAPI

- OpenAPI JSON: `/v3/api-docs`.
- Swagger UI: `/swagger-ui.html`.
- Các endpoint Project, Task và Comment khai báo security scheme `bearerAuth` dạng JWT bearer.

---

# 12. Error response

```json
{
  "timestamp": "2026-07-30T10:15:30Z",
  "status": 422,
  "code": "INVALID_TASK_TRANSITION",
  "message": "Cannot move task from TODO to DONE",
  "path": "/api/v1/tasks/123/status",
  "details": {
    "allowedTransitions": ["IN_PROGRESS"]
  }
}
```

Mọi lỗi REST, kể cả lỗi từ security filter và rate-limit filter, phải dùng cùng cấu trúc `ErrorResponse` này.

| HTTP | Ý nghĩa                                           |
| ----:| ------------------------------------------------- |
| 200  | Read hoặc Update thành công                       |
| 201  | Create thành công                                 |
| 204  | Delete thành công                                 |
| 400  | Request không hợp lệ                              |
| 401  | Chưa đăng nhập hoặc token không hợp lệ            |
| 403  | Member thiếu quyền                                |
| 404  | Không có tài nguyên hoặc user không thuộc Project |
| 409  | Duplicate hoặc optimistic lock conflict           |
| 422  | Task transition không hợp lệ                      |
| 429  | Vượt rate limit                                   |
| 500  | Lỗi không mong đợi                                |

---

# 13. Rate limit

- Giới hạn 100 request/phút.
- Request đã đăng nhập dùng user ID làm key.
- Register và Login dùng client IP.
- Vượt giới hạn trả HTTP 429.
- Response 429 có code `RATE_LIMIT_EXCEEDED` và header `Retry-After: 60`.
- Token bucket chạy trong memory cho một Backend instance.

---

# 14. Attachment

## 14.1 Upload Sequence Diagram

```plantuml
@startuml
title Sequence Diagram - Upload Attachment

actor User
boundary "AttachmentPage" as Page
control "AttachmentController" as Controller
control "AttachmentService" as Service
control "ProjectPermissionService" as Permission
entity "AttachmentRepository" as Repository
control "ObjectStorageService" as Storage
collections "MinIO" as MinIO
database "MySQL" as MySQL

User -> Page : Chọn và upload tệp
Page -> Controller : POST multipart
Controller -> Service : upload(taskId, file, userId)
Service -> Permission : requireAtLeastEditor(projectId, userId)
Permission --> Service : Allowed / Denied
Service -> Repository : countByTaskId(taskId)
Repository -> MySQL : SELECT COUNT(*)
MySQL --> Repository : Count
Repository --> Service : Count
Service -> Service : Validate type, MIME,\nsize và số lượng

alt Validation thất bại
  Service --> Controller : ValidationException
  Controller --> Page : HTTP 400 / 413
else Hợp lệ
  Service -> Storage : upload(objectKey, file)
  Storage -> MinIO : PUT object
  MinIO --> Storage : Success
  Storage --> Service : StoredObject
  Service -> Repository : save(metadata)
  Repository -> MySQL : INSERT attachment

  alt Lưu metadata thất bại
    MySQL --> Repository : Error
    Repository --> Service : Exception
    Service -> Storage : delete(objectKey)
    Storage -> MinIO : DELETE object
    Service --> Controller : Exception
    Controller --> Page : HTTP 500
  else Thành công
    MySQL --> Repository : Success
    Repository --> Service : Attachment
    Service --> Controller : AttachmentResponse
    Controller --> Page : HTTP 201
  end
end

@enduml
```

---

# 15. Event sau commit

## 15.1 Activity Diagram

```plantuml
@startuml
title Activity Diagram - Event sau Commit

start
:Controller nhận REST request;
:Service kiểm tra quyền;
:Kiểm tra business rule;
:Cập nhật Task hoặc Comment;
:Lưu dữ liệu vào MySQL;

if (Commit thành công?) then (Có)
  :Phát Application Event;

  fork
    :Broadcast WebSocket;
  fork again
    :Tạo Notification;
  fork again
    :Gửi Email;
  fork again
    :Gửi Slack Webhook;
  end fork

  :Ghi log kết quả;
else (Không)
  :Rollback transaction;
  :Không phát event;
endif

stop
@enduml
```

- Email lỗi không rollback Task hoặc Comment.
- Slack lỗi không rollback Task hoặc Comment.
- WebSocket lỗi không rollback Task hoặc Comment.
- Secret và webhook URL không được ghi vào log.

---

# 16. Email

| Event            | Người nhận          |
| ---------------- | ------------------- |
| Task được assign | Assignee            |
| Task đổi status  | Assignee và watcher |
| Có Comment mới   | Assignee và watcher |

- Không gửi email cho actor.
- Loại trùng recipient.
- Chỉ gửi cho user vẫn thuộc Project.
- Listener chạy sau commit.

- Listener email chạy bất đồng bộ trên bounded executor; lỗi của một recipient được log và không chặn recipient khác.
- SMTP dùng `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`; link trong email dùng `FRONTEND_URL`.

---

# 17. Realtime

## 17.1 Destination

| Destination                            | Nội dung                     |
| -------------------------------------- | ---------------------------- |
| `/ws`                                  | STOMP endpoint               |
| `/topic/projects/{projectId}/tasks`    | Task event theo Project      |
| `/topic/projects/{projectId}/comments` | Comment event theo Project   |
| `/user/queue/notifications`            | Notification riêng theo User |

## 17.2 Realtime Sequence Diagram

```plantuml
@startuml
title Sequence Diagram - Realtime Task Status

actor "User A" as UserA
boundary "React Client A" as ClientA
control "TaskController" as Controller
control "TaskService" as Service
database "MySQL" as MySQL
control "Realtime Listener" as Listener
control "STOMP Broker" as Broker
boundary "React Client B" as ClientB
actor "User B" as UserB

UserA -> ClientA : Đổi trạng thái Task
ClientA -> Controller : PATCH /tasks/{id}/status
Controller -> Service : changeStatus(...)
Service -> Service : Kiểm tra quyền và state machine
Service -> MySQL : UPDATE task
MySQL --> Service : Success
Service --> Controller : TaskResponse
Controller --> ClientA : HTTP 200
Service -> Listener : TaskStatusChangedEvent\nafter commit
Listener -> Broker : SEND project topic
Broker -> ClientB : TaskStatusChanged payload
ClientB -> UserB : Cập nhật không reload

@enduml
```

## 17.3 WebSocket authorization

- React gửi Bearer token trong STOMP CONNECT header.
- Backend kiểm tra JWT khi CONNECT.
- Backend lấy `projectId` từ SUBSCRIBE destination.
- Backend kiểm tra user có thuộc Project hay không.
- User không có quyền bị từ chối subscribe.

---

# 18. Notification

1. Application Event được phát sau commit.
2. Notification Service xác định recipient.
3. Notification được lưu vào MySQL.
4. Event được push qua `/user/queue/notifications`.
5. React cập nhật unread count.
6. User có thể mark read hoặc read all.

---

# 19. Slack

- Webhook URL lấy từ environment variable.
- Không hard-code hoặc ghi log webhook URL.
- Trigger khi Task chuyển sang `DONE`.
- Trigger khi có Comment mới.
- Có connection timeout và read timeout.
- Lỗi Slack không rollback transaction chính.

---

# 20. Kiểm thử

## 20.1 Unit test

- Refresh-token rotation.
- Refresh-token reuse detection.
- Task state machine.
- ProjectPermissionService.
- Quy tắc Owner cuối cùng.
- Attachment validation.

## 20.2 Integration test

- Register, Login, Refresh và Logout.
- Project isolation.
- Owner, Editor và Viewer.
- Task authorization.
- Comment authorization.
- Assignee phải thuộc Project.
- Attachment upload và download.
- Rate limit.
- WebSocket CONNECT và SUBSCRIBE authorization.

## 20.3 Frontend test

- Login và Register validation.
- ProtectedRoute.
- Axios refresh interceptor.
- Role-based action.
- Search, filter và pagination.
- Notification unread count.

---

# 
