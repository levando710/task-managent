# HỆ THỐNG QUẢN LÝ CÔNG VIỆC

## Kế hoạch dự án, mốc triển khai, kế hoạch demo và phân rã công việc

**Người thực hiện:** Đô Lê  
**Thời gian dự án:** 06/07/2026 – 20/08/2026  
**Lịch làm việc:** Thứ Hai – Thứ Năm  
**Hạn cuối:** 20/08/2026  
**Backend:** Java Spring Boot  
**Frontend:** React + Vite  
**Cơ sở dữ liệu:** MySQL  
**Lưu trữ tệp:** MinIO  
**Email thử nghiệm:** Mailtrap  
**Realtime:** Spring WebSocket + STOMP  
**Tích hợp ngoài:** Slack Incoming Webhook  


---

# 1. Mục tiêu tài liệu

Tài liệu này dùng để:

- Bao phủ phần đã hoàn thành trong tuần 06–09/07.
- Lập kế hoạch từ 13/07 đến 20/08.
- Chia công việc theo từng User Story có Backend, Frontend, tích hợp và kiểm thử.
- Xác định nội dung demo vào mỗi thứ Năm.
  
  

# 2. Nguyên tắc triển khai

## 2.1 Làm theo vertical slice

Một User Story chỉ được xem là hoàn thành khi có thể chạy và demo trên trình duyệt.

Một User Story gồm:

- **Backend**
- **Frontend**
- **Tích hợp Backend–Frontend**
- **Validation và phân quyền**
- **Kiểm thử**
- **Demo trên trình duyệt**

Ví dụ:

**User Story: Người dùng tạo Project**

- **BE:** Tạo DTO và service tạo Project.
- **BE:** Tạo API `POST /api/v1/projects`.
- **FE:** Tạo form Project.
- **FE:** Kết nối form với API.
- **TEST:** Kiểm tra validation và quyền sở hữu.
- **DEMO:** Tạo Project từ trình duyệt.

Backend Authentication đã hoàn thành trong tuần trước được nhập vào Azure Boards dưới dạng công việc lịch sử và chuyển sang **Done**.

## 2.2 Quy tắc demo hàng tuần

Cuối mỗi thứ Năm cần có:

- Ít nhất một luồng chạy đầy đủ trên trình duyệt.
- Một trường hợp thành công.
- Ít nhất một trường hợp lỗi, validation hoặc phân quyền.
- Dữ liệu demo ổn định.
- Work Item được cập nhật.
- Code đã push lên branch cá nhân.
- Không còn lỗi Critical hoặc High trong phạm vi demo.

## 2.3 Quy tắc thiết kế

- Không dành riêng nhiều ngày chỉ để thiết kế.
- Thiết kế vẫn phải được viết và review.
- Khi làm đến chức năng nào thì cập nhật thiết kế của chức năng đó.
- Thay đổi lớn về schema, API hoặc phân quyền phải được mentor review.

---

# 3. Phạm vi dự án

## 3.1 Giai đoạn 1 — Chức năng cốt lõi

- Register, Login, Refresh, Logout.
- JWT access token.
- Refresh token qua HttpOnly cookie.
- Refresh-token rotation và reuse detection.
- Project CRUD.
- Task CRUD.
- Task state machine.
- Comment CRUD.
- Tìm kiếm Task theo tiêu đề.
- Lọc theo trạng thái và độ ưu tiên.
- Phân trang bằng `startAt`, `maxResults`, `total`, `isLast`, `items`.
- Rate limit 100 request/phút/user.
- ProtectedRoute và tự động refresh token ở React.

## 3.2 Giai đoạn 2 — Cộng tác

- Owner, Editor, Viewer.
- Thêm, xóa thành viên và đổi role.
- Project luôn phải còn ít nhất một Owner.
- Task assignee.
- Task watchers.
- Attachment lưu trong MinIO.
- Tối đa 10 MB/tệp.
- Tối đa 5 tệp/Task.
- Hỗ trợ jpg, png, pdf, docx.
- Gửi email qua Mailtrap.

## 3.3 Giai đoạn 3 — Realtime và tích hợp

- Realtime khi Task đổi trạng thái.
- Realtime khi có Comment mới.
- Notification trong ứng dụng.
- Xác thực WebSocket.
- Kiểm tra quyền subscribe theo Project.
- Tầng outbound webhook dùng chung.
- Slack thông báo khi Task Done hoặc có Comment mới.

## 3.4 Ngoài phạm vi

- Chỉnh sửa đồng thời kiểu Google Docs.
- Mobile push notification.
- Multi-tenant.
- Billing và subscription.
- Microservices.
- Hạ tầng message broker phân tán.

---

# 4. Trạng thái hiện tại

## 4.1 Đã hoàn thành trong tuần 06–09/07

Backend Authentication đã hoàn thành:

- Register, Login, Refresh và Logout API.
- BCrypt password hashing.
- JWT access token sống 15 phút.
- Refresh token sống 7 ngày qua HttpOnly cookie.
- Chỉ lưu hash refresh token trong database.
- Refresh-token rotation và revoke token cũ.
- Reuse detection và revoke toàn bộ token active của user.
- Stateless Spring Security và `JwtAuthenticationFilter`.
- CORS cho React.
- `ErrorResponse` và `GlobalExceptionHandler`.
- Validation error, business error, database conflict 409 và database error 500.
- Rate-limit configuration 100 request/phút.
- Entity nền tảng: Project, Task, Comment.

## 4.2 Chưa hoàn thành

- Auth frontend và tích hợp Auth Backend–Frontend.
- Project CRUD nghiệp vụ.
- Task CRUD và state machine.
- Comment CRUD.
- Giai đoạn 2.
- Giai đoạn 3.

---

# 5. Mốc triển khai

| Mốc                                   | Thời gian | Kết quả chính                                                        | Demo              |
| ------------------------------------- | --------- | -------------------------------------------------------------------- | ----------------- |
| M-1 — Backend Authentication          | 06–09/07  | Hoàn thành nền tảng Auth Backend                                     | Công việc lịch sử |
| M0 — Auth Fullstack + Project cơ bản  | 13–16/07  | Auth React, refresh tự động, tạo và xem danh sách Project            | 16/07             |
| M1 — Project CRUD + Task cơ bản       | 20–23/07  | Project CRUD, tạo/list/detail Task                                   | 23/07             |
| M2 — Task workflow + Search + Comment | 27–30/07  | Task CRUD, state machine, search/filter/pagination, add/list Comment | 30/07             |
| M3 — Hoàn tất Phase 1 + Member Role   | 03–06/08  | Comment CRUD, hardening, Owner/Editor/Viewer                         | 06/08             |
| M4 — Phase 2                          | 10–13/08  | Assignee, watcher, attachment, email                                 | 13/08             |
| M5 — Phase 3 + Hoàn thiện             | 17–20/08  | Realtime, notification, Slack, regression, tài liệu                  | 20/08             |

---

# 6. Công việc đã hoàn thành tuần 06–09/07

## 6.1 Thứ Hai, 06/07/2026

### Task lớn

| Task lớn                    | Phạm vi                                                 | Kết quả cuối ngày      |
| --------------------------- | ------------------------------------------------------- | ---------------------- |
| Xây dựng chức năng Register | User persistence, validation, email duy nhất và BCrypt  | Register API hoạt động |
| Xây dựng chức năng Login    | Kiểm tra thông tin đăng nhập và xử lý lỗi sai thông tin | Login API hoạt động    |

### Task nhỏ

| ID          | Task nhỏ                                      | Loại | Trạng thái |
| ----------- | --------------------------------------------- | ---- | ---------- |
| AUTH-BE-001 | Tạo hoặc cập nhật `User` entity và repository | BE   | Done       |
| AUTH-BE-002 | Tạo request và validation cho Register        | BE   | Done       |
| AUTH-BE-003 | Kiểm tra email duy nhất                       | BE   | Done       |
| AUTH-BE-004 | Hash password bằng BCrypt                     | BE   | Done       |
| AUTH-BE-005 | Implement Register API                        | BE   | Done       |
| AUTH-BE-006 | Kiểm tra email và password khi Login          | BE   | Done       |
| AUTH-BE-007 | Trả lỗi đăng nhập chung, không lộ chi tiết    | BE   | Done       |
| AUTH-BE-008 | Implement Login API                           | BE   | Done       |

## 6.2 Thứ Ba, 07/07/2026

### Task lớn

| Task lớn                  | Phạm vi                                                     | Kết quả cuối ngày               |
| ------------------------- | ----------------------------------------------------------- | ------------------------------- |
| Xây dựng JWT access token | Sinh token, claim và thời hạn token                         | Access token sống 15 phút       |
| Cấu hình Spring Security  | Stateless Security, JWT filter và endpoint public/protected | Protected API yêu cầu JWT       |
| Cấu hình CORS             | Cho phép React gọi Backend trong môi trường local           | React origin được phép truy cập |

### Task nhỏ

| ID          | Task nhỏ                              | Loại | Trạng thái |
| ----------- | ------------------------------------- | ---- | ---------- |
| AUTH-BE-009 | Sinh JWT access token                 | BE   | Done       |
| AUTH-BE-010 | Thêm claim `sub`, `iat`, `exp`        | BE   | Done       |
| AUTH-BE-011 | Cấu hình access token sống 15 phút    | BE   | Done       |
| AUTH-BE-012 | Implement `JwtAuthenticationFilter`   | BE   | Done       |
| AUTH-BE-013 | Cấu hình stateless Spring Security    | BE   | Done       |
| AUTH-BE-014 | Cấu hình endpoint public và protected | BE   | Done       |
| AUTH-BE-015 | Cấu hình CORS cho React               | BE   | Done       |

## 6.3 Thứ Tư, 08/07/2026

### Task lớn

| Task lớn               | Phạm vi                                            | Kết quả cuối ngày                        |
| ---------------------- | -------------------------------------------------- | ---------------------------------------- |
| Xây dựng refresh token | Entity, repository, token ngẫu nhiên và token hash | Database chỉ lưu hash token              |
| Xây dựng Refresh API   | HttpOnly cookie, thời hạn 7 ngày và rotation       | Refresh tạo token mới và revoke token cũ |

### Task nhỏ

| ID          | Task nhỏ                                | Loại | Trạng thái |
| ----------- | --------------------------------------- | ---- | ---------- |
| AUTH-BE-016 | Tạo `RefreshToken` entity và repository | BE   | Done       |
| AUTH-BE-017 | Sinh refresh token ngẫu nhiên           | BE   | Done       |
| AUTH-BE-018 | Hash refresh token trước khi lưu        | BE   | Done       |
| AUTH-BE-019 | Cấu hình refresh token sống 7 ngày      | BE   | Done       |
| AUTH-BE-020 | Gửi refresh token qua HttpOnly cookie   | BE   | Done       |
| AUTH-BE-021 | Implement Refresh API                   | BE   | Done       |
| AUTH-BE-022 | Revoke token cũ sau refresh             | BE   | Done       |
| AUTH-BE-023 | Liên kết token cũ với token thay thế    | BE   | Done       |

## 6.4 Thứ Năm, 09/07/2026

### Task lớn

| Task lớn             | Phạm vi                                      | Kết quả cuối ngày                     |
| -------------------- | -------------------------------------------- | ------------------------------------- |
| Bảo vệ refresh token | Reuse detection và revoke toàn bộ session    | Phát hiện token đã rotate bị dùng lại |
| Xây dựng Logout      | Revoke token hiện tại và xóa cookie          | Logout API hoạt động                  |
| Chuẩn hóa xử lý lỗi  | Validation, business error và database error | API dùng chung `ErrorResponse`        |
| Cấu hình rate limit  | Giới hạn 100 request/phút                    | Có cấu hình giới hạn request          |

### Task nhỏ

| ID          | Task nhỏ                                                 | Loại     | Trạng thái |
| ----------- | -------------------------------------------------------- | -------- | ---------- |
| AUTH-BE-024 | Phát hiện reuse token đã revoke                          | BE       | Done       |
| AUTH-BE-025 | Revoke toàn bộ token active của user khi phát hiện reuse | BE       | Done       |
| AUTH-BE-026 | Implement Logout API                                     | BE       | Done       |
| AUTH-BE-027 | Revoke refresh token hiện tại                            | BE       | Done       |
| AUTH-BE-028 | Xóa refresh-token cookie                                 | BE       | Done       |
| AUTH-BE-029 | Tạo `ErrorResponse` dùng chung                           | BE       | Done       |
| AUTH-BE-030 | Xử lý validation error                                   | BE       | Done       |
| AUTH-BE-031 | Xử lý business error                                     | BE       | Done       |
| AUTH-BE-032 | Xử lý database conflict thành HTTP 409                   | BE       | Done       |
| AUTH-BE-033 | Xử lý database error chung thành HTTP 500                | BE       | Done       |
| AUTH-BE-034 | Cấu hình rate limit 100 request/phút                     | BE       | Done       |
| AUTH-BE-035 | Hoàn thiện bằng chứng và tổng hợp Auth Backend           | Tài liệu | Done       |

---

# 7. Kế hoạch tuần 13–16/07

## 7.1 Mục tiêu tuần

| Task lớn                 | Kết quả cần đạt                                         |
| ------------------------ | ------------------------------------------------------- |
| Authentication Fullstack | Register, Login, Refresh và Logout chạy từ React        |
| Quản lý phiên đăng nhập  | Có `AuthContext`, Axios interceptor và `ProtectedRoute` |
| Tạo Project              | Tạo Project từ trình duyệt                              |
| Xem danh sách Project    | User chỉ thấy Project mà mình là thành viên             |
| Demo tuần                | Demo hoàn chỉnh vào ngày 16/07                          |

## 7.2 Thứ Hai, 13/07/2026

### Task lớn

| Task lớn                       | Phạm vi                                   | Kết quả cuối ngày                    |
| ------------------------------ | ----------------------------------------- | ------------------------------------ |
| Chốt hợp đồng Auth             | Request, response, lỗi và CORS            | Frontend có thể gọi Auth API ổn định |
| Hoàn thành Register trên React | Form, validation và kết nối API           | Register chạy từ trình duyệt         |
| Hoàn thành Login trên React    | Form, validation, kết nối API và redirect | Login chạy từ trình duyệt            |

### Task nhỏ

| ID          | Task nhỏ                                | Loại           | Estimate | Trạng thái |
| ----------- | --------------------------------------- | -------------- | --------:| ---------- |
| AUTH-FS-001 | Chốt request/response Register và Login | BE/Integration | 0.5h     | Planned    |
| AUTH-FS-002 | Chốt `ErrorResponse` dùng cho React     | BE/Integration | 0.5h     | Planned    |
| AUTH-FS-003 | Kiểm tra CORS credentials và header     | BE             | 0.5h     | Planned    |
| AUTH-FS-004 | Tạo Auth API module                     | FE             | 1h       | Planned    |
| AUTH-FS-005 | Tạo Register page và validation         | FE             | 1.5h     | Planned    |
| AUTH-FS-006 | Kết nối Register API và hiển thị lỗi    | FE/Integration | 1h       | Planned    |
| AUTH-FS-007 | Tạo Login page và validation            | FE             | 1.5h     | Planned    |
| AUTH-FS-008 | Kết nối Login API và redirect           | FE/Integration | 1h       | Planned    |
|             | **Tổng estimate**                       |                | **7.5h** |            |

## 7.3 Thứ Ba, 14/07/2026

### Task lớn

| Task lớn                     | Phạm vi                                           | Kết quả cuối ngày                           |
| ---------------------------- | ------------------------------------------------- | ------------------------------------------- |
| Quản lý trạng thái đăng nhập | `AuthContext`, access token trong memory và Axios | Client giữ được phiên đăng nhập             |
| Bảo vệ route                 | Khôi phục phiên và `ProtectedRoute`               | Chỉ user đăng nhập được vào trang protected |
| Logout                       | Gọi API, xóa state và redirect                    | Logout hoàn chỉnh                           |
| Kiểm thử Auth cơ bản         | Register và Login thành công/thất bại             | Có kết quả kiểm thử trình duyệt             |

### Task nhỏ

| ID          | Task nhỏ                                 | Loại            | Estimate | Trạng thái |
| ----------- | ---------------------------------------- | --------------- | --------:| ---------- |
| AUTH-FS-009 | Kiểm thử Register/Login trên trình duyệt | Test            | 1h       | Planned    |
| AUTH-FS-010 | Tạo `AuthContext`                        | FE              | 1h       | Planned    |
| AUTH-FS-011 | Giữ access token trong memory            | FE              | 0.5h     | Planned    |
| AUTH-FS-012 | Cấu hình Axios `withCredentials`         | FE              | 0.5h     | Planned    |
| AUTH-FS-013 | Gắn Bearer token vào request protected   | FE              | 0.5h     | Planned    |
| AUTH-FS-016 | Phục hồi phiên khi mở ứng dụng           | FE/Integration  | 1h       | Planned    |
| AUTH-FS-017 | Tạo `ProtectedRoute`                     | FE              | 1h       | Planned    |
| AUTH-FS-018 | Implement Logout                         | FE/Intesgration | 1h       | Planned    |
| AUTH-FS-019 | Kiểm thử refresh thất bại và logout      | Test            | 1h       | Planned    |
|             | **Tổng estimate**                        |                 | **7.5h** |            |

## 7.4 Thứ Tư, 15/07/2026

### Task lớn

| Task lớn                           | Phạm vi                                    | Kết quả cuối ngày                    |
| ---------------------------------- | ------------------------------------------ | ------------------------------------ |
| Tự động refresh access token       | Single-flight interceptor và retry request | Request được gọi lại sau khi refresh |
| Xây dựng Create Project Backend    | Entity, membership, DTO, service và API    | Create Project API hoạt động         |
| Chuẩn bị Project API phía Frontend | Module gọi API Project                     | Sẵn sàng kết nối form                |

### Task nhỏ

| ID          | Task nhỏ                                         | Loại  | Estimate | Trạng thái |
| ----------- | ------------------------------------------------ | ----- | --------:| ---------- |
| AUTH-FS-014 | Implement refresh interceptor theo single-flight | FE    | 2h       | Planned    |
| AUTH-FS-015 | Retry request ban đầu một lần                    | FE    | 0.5h     | Planned    |
| PRJ-FS-001  | Chuẩn hóa Project entity hiện có                 | BE    | 0.5h     | Planned    |
| PRJ-FS-002  | Tạo nền tảng `project_members` và `ProjectRole`  | BE/DB | 1.5h     | Planned    |
| PRJ-FS-003  | Tạo DTO Project                                  | BE    | 0.5h     | Planned    |
| PRJ-FS-004  | Implement service tạo Project                    | BE    | 1h       | Planned    |
| PRJ-FS-005  | Thêm creator làm Owner trong cùng transaction    | BE    | 0.5h     | Planned    |
| PRJ-FS-006  | Implement `POST /api/v1/projects`                | BE    | 0.5h     | Planned    |
| PRJ-FS-008  | Tạo Project API module                           | FE    | 0.5h     | Planned    |
|             | **Tổng estimate**                                |       | **7.5h** |            |

## 7.5 Thứ Năm, 16/07/2026

### Task lớn

| Task lớn                            | Phạm vi                                        | Kết quả cuối ngày                         |
| ----------------------------------- | ---------------------------------------------- | ----------------------------------------- |
| Hoàn thành Create Project Fullstack | Test Backend, form React và tích hợp           | Tạo Project từ trình duyệt                |
| Hoàn thành List My Projects         | Service, API, giao diện và trạng thái hiển thị | Project vừa tạo xuất hiện trong danh sách |
| Kiểm thử tách dữ liệu               | Hai tài khoản độc lập                          | User khác không thấy Project              |
| Demo tuần                           | Auth và Project cơ bản                         | Demo đạt tiêu chí tuần                    |

### Task nhỏ

| ID         | Task nhỏ                                            | Loại           | Estimate | Trạng thái |
| ---------- | --------------------------------------------------- | -------------- | --------:| ---------- |
| PRJ-FS-007 | Test validation và quyền Owner                      | BE/Test        | 0.75h    | Planned    |
| PRJ-FS-009 | Tạo form Project                                    | FE             | 1h       | Planned    |
| PRJ-FS-010 | Kết nối form với Create Project API và hiển thị lỗi | FE/Integration | 1h       | Planned    |
| PRJ-FS-011 | Implement service lấy Project của user hiện tại     | BE             | 1h       | Planned    |
| PRJ-FS-012 | Implement `GET /api/v1/projects`                    | BE             | 0.5h     | Planned    |
| PRJ-FS-013 | Test tách dữ liệu giữa hai user                     | BE/Test        | 0.75h    | Planned    |
| PRJ-FS-014 | Tạo Project List page                               | FE             | 1h       | Planned    |
| PRJ-FS-015 | Hiển thị loading, empty và error                    | FE             | 1h       | Planned    |
| PRJ-FS-016 | Refresh danh sách sau khi tạo Project               | FE/Integration | 0.5h     | Planned    |
|            | **Tổng estimate**                                   |                | **7.5h** |            |

### Demo 16/07/2026

| Bước | Nội dung demo              | Kết quả mong đợi                  |
| ----:| -------------------------- | --------------------------------- |
| 1    | Register từ React          | Tạo được user                     |
| 2    | Nhập password không hợp lệ | Frontend hoặc Backend từ chối     |
| 3    | Register bằng email trùng  | Hiển thị lỗi                      |
| 4    | Login từ React             | Truy cập được trang protected     |
| 5    | Access token hết hạn       | Axios tự gọi Refresh và retry     |
| 6    | Tạo Project                | Project được tạo thành công       |
| 7    | Xem danh sách Project      | Hiển thị Project vừa tạo          |
| 8    | Login bằng user khác       | Không thấy Project của user trước |
| 9    | Logout                     | Bị chuyển về Login                |

---

# 8. Kế hoạch tuần 20–23/07

## 8.1 Mục tiêu tuần

| Task lớn              | Kết quả cần đạt                             |
| --------------------- | ------------------------------------------- |
| Project Detail        | Xem thông tin Project                       |
| Update/Delete Project | Owner sửa và xóa Project                    |
| Create Task           | Tạo Task trong Project                      |
| List/Detail Task      | Xem danh sách và chi tiết Task              |
| Demo tuần             | Demo Project CRUD và Task cơ bản ngày 23/07 |

## 8.2 Thứ Hai, 20/07/2026

### Task lớn

| Task lớn       | Phạm vi                               | Kết quả cuối ngày               |
| -------------- | ------------------------------------- | ------------------------------- |
| Project Detail | Service, API, phân quyền và giao diện | Xem được chi tiết Project       |
| Update Project | Owner-only Backend và form React      | Sửa được Project từ trình duyệt |

### Task nhỏ

| ID         | Task nhỏ                                | Loại           | Estimate  | Trạng thái |
| ---------- | --------------------------------------- | -------------- | ---------:| ---------- |
| PRJ-FS-017 | Implement Project Detail service và API | BE             | 1.5h      | Planned    |
| PRJ-FS-018 | Test member và non-member               | BE/Test        | 0.75h     | Planned    |
| PRJ-FS-019 | Tạo Project Detail page                 | FE             | 1.5h      | Planned    |
| PRJ-FS-020 | Implement Owner-only Update Project     | BE             | 1.5h      | Planned    |
| PRJ-FS-021 | Tạo Edit Project form và kết nối API    | FE/Integration | 2h        | Planned    |
|            | **Tổng estimate**                       |                | **7.25h** |            |

## 8.3 Thứ Ba, 21/07/2026

### Task lớn

| Task lớn                     | Phạm vi                                      | Kết quả cuối ngày         |
| ---------------------------- | -------------------------------------------- | ------------------------- |
| Delete Project               | Owner-only, cascade, confirm dialog          | Xóa được Project an toàn  |
| Xây dựng Create Task Backend | Entity, enum, DTO, service, API và quyền ghi | Create Task API hoạt động |

### Task nhỏ

| ID         | Task nhỏ                             | Loại           | Estimate | Trạng thái |
| ---------- | ------------------------------------ | -------------- | --------:| ---------- |
| PRJ-FS-022 | Implement Owner-only Delete Project  | BE             | 1.5h     | Planned    |
| PRJ-FS-023 | Test cascade và permission           | BE/Test        | 0.75h    | Planned    |
| PRJ-FS-024 | Tạo hộp thoại xác nhận Delete        | FE/Integration | 1h       | Planned    |
| TSK-FS-001 | Chuẩn hóa Task entity, enum và DTO   | BE             | 1.5h     | Planned    |
| TSK-FS-002 | Implement Create Task service và API | BE             | 1.5h     | Planned    |
| TSK-FS-003 | Test validation và quyền ghi         | BE/Test        | 0.75h    | Planned    |
|            | **Tổng estimate**                    |                | **7h**   |            |

## 8.4 Thứ Tư, 22/07/2026

### Task lớn

| Task lớn                 | Phạm vi                              | Kết quả cuối ngày                 |
| ------------------------ | ------------------------------------ | --------------------------------- |
| Create Task Fullstack    | Form React, priority và tích hợp API | Tạo được Task từ trình duyệt      |
| List/Detail Task Backend | Query, API và kiểm tra tách dữ liệu  | Có API danh sách và chi tiết Task |

### Task nhỏ

| ID         | Task nhỏ                               | Loại           | Estimate  | Trạng thái |
| ---------- | -------------------------------------- | -------------- | ---------:| ---------- |
| TSK-FS-004 | Tạo Task form và kết nối API           | FE/Integration | 2h        | Planned    |
| TSK-FS-005 | Implement List Task và Task Detail API | BE             | 1.5h      | Planned    |
| TSK-FS-006 | Test Task isolation                    | BE/Test        | 0.75h     | Planned    |
|            | **Tổng estimate**                      |                | **4.25h** |            |

## 8.5 Thứ Năm, 23/07/2026

### Task lớn

| Task lớn                  | Phạm vi                                             | Kết quả cuối ngày                   |
| ------------------------- | --------------------------------------------------- | ----------------------------------- |
| List/Detail Task Frontend | Task List, Task Detail, loading, empty và error     | Xem được danh sách và chi tiết Task |
| Kiểm thử tích hợp         | Project CRUD, Task create/list/detail và phân quyền | Luồng tuần hoạt động ổn định        |
| Demo tuần                 | Project CRUD và Task cơ bản                         | Demo đạt tiêu chí tuần              |

### Task nhỏ

| ID          | Task nhỏ                                            | Loại        | Estimate | Trạng thái |
| ----------- | --------------------------------------------------- | ----------- | --------:| ---------- |
| TSK-FS-007  | Tạo Task List và Task Detail page                   | FE          | 2.5h     | Planned    |
| W2-INT-001  | Kiểm thử Project CRUD và Task flow trên trình duyệt | Integration | 1h       | Planned    |
| W2-DEMO-001 | Chuẩn bị dữ liệu và chạy thử demo                   | Demo        | 0.5h     | Planned    |
|             | **Tổng estimate**                                   |             | **4h**   |            |

### Demo 23/07/2026

| Bước | Nội dung demo                   | Kết quả mong đợi               |
| ----:| ------------------------------- | ------------------------------ |
| 1    | Mở Project Detail               | Hiển thị đúng Project          |
| 2    | Sửa Project                     | Dữ liệu được cập nhật          |
| 3    | Tạo Task                        | Task xuất hiện trong danh sách |
| 4    | Mở Task Detail                  | Hiển thị đúng thông tin        |
| 5    | Xóa Project                     | Có xác nhận và xóa thành công  |
| 6    | User ngoài Project truy cập URL | Bị Backend từ chối             |

---

# 9. Kế hoạch tuần 27–30/07

## 9.1 Mục tiêu tuần

| Task lớn                 | Kết quả cần đạt                          |
| ------------------------ | ---------------------------------------- |
| Update/Delete Task       | Hoàn thành Task CRUD                     |
| Task state machine       | Chỉ cho phép transition hợp lệ           |
| Search/Filter/Pagination | Tìm, lọc và phân trang Task              |
| Add/List Comment         | Thêm và xem Comment                      |
| Demo tuần                | Demo Task workflow và Comment ngày 30/07 |

## 9.2 Thứ Hai, 27/07/2026

### Task lớn

| Task lớn    | Phạm vi                                       | Kết quả cuối ngày |
| ----------- | --------------------------------------------- | ----------------- |
| Update Task | Backend, validation, permission và form React | Sửa được Task     |
| Delete Task | Backend, cascade và confirm dialog            | Xóa được Task     |

### Task nhỏ

| ID         | Task nhỏ                     | Loại           | Estimate  | Trạng thái |
| ---------- | ---------------------------- | -------------- | ---------:| ---------- |
| TSK-FS-008 | Implement Update/Delete Task | BE             | 2h        | Planned    |
| TSK-FS-009 | Test quyền và cascade        | BE/Test        | 0.75h     | Planned    |
| TSK-FS-010 | Tạo Edit/Delete Task UI      | FE/Integration | 2h        | Planned    |
|            | **Tổng estimate**            |                | **4.75h** |            |

## 9.3 Thứ Ba, 28/07/2026

### Task lớn

| Task lớn                   | Phạm vi                                  | Kết quả cuối ngày           |
| -------------------------- | ---------------------------------------- | --------------------------- |
| Task state machine Backend | Transition map, service, API và HTTP 422 | Backend chặn transition sai |
| Task status Frontend       | Hiển thị action hợp lệ và lỗi 422        | Đổi trạng thái từ giao diện |

### Task nhỏ

| ID         | Task nhỏ                             | Loại           | Estimate | Trạng thái |
| ---------- | ------------------------------------ | -------------- | --------:| ---------- |
| TSK-FS-011 | Tạo allowed-transition map           | BE             | 1h       | Planned    |
| TSK-FS-012 | Implement status service và API      | BE             | 1.5h     | Planned    |
| TSK-FS-013 | Trả HTTP 422 và `allowedTransitions` | BE             | 0.5h     | Planned    |
| TSK-FS-014 | Test 6 trường hợp chuyển trạng thái  | BE/Test        | 1.5h     | Planned    |
| TSK-FS-015 | Tạo status action UI                 | FE/Integration | 1.5h     | Planned    |
|            | **Tổng estimate**                    |                | **6h**   |            |

## 9.4 Thứ Tư, 29/07/2026

### Task lớn

| Task lớn                          | Phạm vi                                                     | Kết quả cuối ngày               |
| --------------------------------- | ----------------------------------------------------------- | ------------------------------- |
| Search và Filter Backend          | Title, status và priority                                   | API trả đúng tập Task           |
| Pagination Backend                | `startAt`, `maxResults`, `total`, `isLast` và order ổn định | Phân trang đúng định dạng       |
| Search/Filter/Pagination Frontend | Control và URL query                                        | User thao tác được từ giao diện |

### Task nhỏ

| ID         | Task nhỏ                                             | Loại  | Estimate  | Trạng thái |
| ---------- | ---------------------------------------------------- | ----- | ---------:| ---------- |
| TSK-FS-016 | Implement search theo title                          | BE    | 1h        | Planned    |
| TSK-FS-017 | Implement filter status và priority                  | BE    | 1h        | Planned    |
| TSK-FS-018 | Implement `startAt`, `maxResults`, `total`, `isLast` | BE    | 1.5h      | Planned    |
| TSK-FS-019 | Thêm thứ tự phân trang ổn định                       | BE/DB | 0.75h     | Planned    |
| TSK-FS-020 | Tạo search/filter/pagination UI                      | FE    | 2.5h      | Planned    |
|            | **Tổng estimate**                                    |       | **6.75h** |            |

## 9.5 Thứ Năm, 30/07/2026

### Task lớn

| Task lớn          | Phạm vi                                     | Kết quả cuối ngày      |
| ----------------- | ------------------------------------------- | ---------------------- |
| Add/List Comment  | Backend, Frontend, validation và quyền      | Thêm và xem Comment    |
| Kiểm thử tích hợp | Task CRUD, state machine, search và Comment | Luồng tuần ổn định     |
| Demo tuần         | Task workflow, search và Comment            | Demo đạt tiêu chí tuần |

### Task nhỏ

| ID          | Task nhỏ                          | Loại           | Estimate  | Trạng thái |
| ----------- | --------------------------------- | -------------- | ---------:| ---------- |
| CMT-FS-001  | Chuẩn hóa Comment entity và DTO   | BE             | 0.5h      | Planned    |
| CMT-FS-002  | Implement Add/List Comment API    | BE             | 1.5h      | Planned    |
| CMT-FS-003  | Test quyền và validation          | BE/Test        | 0.75h     | Planned    |
| CMT-FS-004  | Tạo Comment input và Comment list | FE/Integration | 2h        | Planned    |
| W3-DEMO-001 | Chuẩn bị dữ liệu và chạy thử demo | Demo           | 0.5h      | Planned    |
|             | **Tổng estimate**                 |                | **5.25h** |            |

### Demo 30/07/2026

| Bước | Nội dung demo        | Kết quả mong đợi                  |
| ----:| -------------------- | --------------------------------- |
| 1    | Sửa và xóa Task      | Task CRUD hoàn chỉnh              |
| 2    | `TODO → IN_PROGRESS` | Thành công                        |
| 3    | `IN_PROGRESS → DONE` | Thành công                        |
| 4    | `TODO → DONE`        | Trả HTTP 422                      |
| 5    | `DONE → TODO`        | Trả HTTP 422                      |
| 6    | Search và Filter     | Trả đúng kết quả                  |
| 7    | Chuyển trang         | Response đúng định dạng           |
| 8    | Thêm Comment         | Comment xuất hiện trong danh sách |

---

# 10. Kế hoạch tuần 03–06/08

## 10.1 Mục tiêu tuần

| Task lớn              | Kết quả cần đạt                                  |
| --------------------- | ------------------------------------------------ |
| Update/Delete Comment | Hoàn thành Comment CRUD                          |
| Hoàn thiện Phase 1    | Kiểm thử nhiều user, rate limit và trạng thái UI |
| Member Management     | Add/List/Change Role/Remove Member               |
| Permission Service    | Áp dụng Owner, Editor và Viewer                  |
| Demo tuần             | Demo Phase 1 và member role ngày 06/08           |

## 10.2 Thứ Hai, 03/08/2026

### Task lớn

| Task lớn              | Phạm vi                                 | Kết quả cuối ngày                 |
| --------------------- | --------------------------------------- | --------------------------------- |
| Update/Delete Comment | Backend, Frontend và quyền author/Owner | Hoàn thành Comment CRUD           |
| Kiểm thử Phase 1      | Tách dữ liệu nhiều user và rate limit   | Xác nhận Phase 1 không lộ dữ liệu |

### Task nhỏ

| ID         | Task nhỏ                            | Loại           | Estimate | Trạng thái |
| ---------- | ----------------------------------- | -------------- | --------:| ---------- |
| CMT-FS-005 | Implement Update/Delete Comment API | BE             | 1.75h    | Planned    |
| CMT-FS-006 | Kiểm tra quyền author và Owner      | BE             | 0.75h    | Planned    |
| CMT-FS-007 | Test quyền Comment                  | BE/Test        | 0.75h    | Planned    |
| CMT-FS-008 | Tạo Edit/Delete Comment UI          | FE/Integration | 1.5h     | Planned    |
| P1-H-001   | Test tách dữ liệu nhiều user        | Integration    | 1.5h     | Planned    |
| P1-H-002   | Kiểm tra rate limit và lỗi 429      | BE/Test        | 0.75h    | Planned    |
|            | **Tổng estimate**                   |                | **7h**   |            |

## 10.3 Thứ Ba, 04/08/2026

### Task lớn

| Task lớn                     | Phạm vi                                  | Kết quả cuối ngày        |
| ---------------------------- | ---------------------------------------- | ------------------------ |
| Hoàn thiện giao diện Phase 1 | 429, loading, empty và error             | UI có trạng thái đầy đủ  |
| Hoàn thiện Swagger Phase 1   | API documentation                        | Có tài liệu API Phase 1  |
| Add/List Member              | Repository, API, validation và giao diện | Owner thêm và xem member |

### Task nhỏ

| ID         | Task nhỏ                                    | Loại     | Estimate | Trạng thái |
| ---------- | ------------------------------------------- | -------- | --------:| ---------- |
| P1-H-003   | Hiển thị 429, loading, empty và error       | FE       | 1.5h     | Planned    |
| P1-H-004   | Hoàn thiện Swagger Phase 1                  | Tài liệu | 1h       | Planned    |
| MEM-FS-001 | Hoàn thiện ProjectMember repository         | BE       | 0.75h    | Planned    |
| MEM-FS-002 | Implement List/Add Member API               | BE       | 1.75h    | Planned    |
| MEM-FS-003 | Validate user không tồn tại và member trùng | BE       | 0.5h     | Planned    |
| MEM-FS-004 | Tạo Member section và Add Member form       | FE       | 2h       | Planned    |
|            | **Tổng estimate**                           |          | **7.5h** |            |

## 10.4 Thứ Tư, 05/08/2026

### Task lớn

| Task lớn                    | Phạm vi                                   | Kết quả cuối ngày                    |
| --------------------------- | ----------------------------------------- | ------------------------------------ |
| Central Permission Service  | Owner, Editor và Viewer tại service layer | Có một nơi kiểm tra quyền dùng chung |
| Change Role/Remove Member   | API và Owner invariant                    | Không thể làm Project mất Owner      |
| Áp dụng role vào các module | Project, Task và Comment                  | Backend chặn đúng quyền              |

### Task nhỏ

| ID         | Task nhỏ                                      | Loại | Estimate  | Trạng thái |
| ---------- | --------------------------------------------- | ---- | ---------:| ---------- |
| MEM-FS-005 | Implement `ProjectPermissionService`          | BE   | 1.5h      | Planned    |
| MEM-FS-006 | Implement Change Role/Remove Member API       | BE   | 1.75h     | Planned    |
| MEM-FS-007 | Chặn xóa hoặc hạ role Owner cuối cùng         | BE   | 1h        | Planned    |
| MEM-FS-008 | Áp dụng role vào Project/Task/Comment service | BE   | 1.5h      | Planned    |
|            | **Tổng estimate**                             |      | **5.75h** |            |

## 10.5 Thứ Năm, 06/08/2026

### Task lớn

| Task lớn                   | Phạm vi                                             | Kết quả cuối ngày              |
| -------------------------- | --------------------------------------------------- | ------------------------------ |
| Member Role Frontend       | Role selector, remove action và ẩn action theo role | UI phản ánh đúng quyền         |
| Kiểm thử permission matrix | Owner, Editor và Viewer                             | Backend và Frontend thống nhất |
| Demo tuần                  | Full Phase 1 và member role                         | Demo đạt tiêu chí tuần         |

### Task nhỏ

| ID          | Task nhỏ                           | Loại        | Estimate  | Trạng thái |
| ----------- | ---------------------------------- | ----------- | ---------:| ---------- |
| MEM-FS-009  | Tạo role selector và remove action | FE          | 1.5h      | Planned    |
| MEM-FS-010  | Test permission matrix             | Integration | 1.5h      | Planned    |
| W4-DEMO-001 | Chuẩn bị dữ liệu và chạy thử demo  | Demo        | 0.75h     | Planned    |
|             | **Tổng estimate**                  |             | **3.75h** |            |

### Demo 06/08/2026

| Bước | Nội dung demo                    | Kết quả mong đợi                |
| ----:| -------------------------------- | ------------------------------- |
| 1    | Chạy full flow Phase 1           | Các chức năng cốt lõi hoạt động |
| 2    | Sửa và xóa Comment               | Đúng quyền author/Owner         |
| 3    | Thêm Editor và Viewer            | Member được thêm                |
| 4    | Đổi role                         | Role được cập nhật              |
| 5    | Viewer thao tác trên UI          | Chỉ thấy chức năng đọc          |
| 6    | Viewer gọi write API trực tiếp   | Backend trả 403                 |
| 7    | Xóa hoặc hạ role Owner cuối cùng | Backend từ chối                 |

---

# 11. Kế hoạch tuần 10–13/08

## 11.1 Mục tiêu tuần

| Task lớn   | Kết quả cần đạt                               |
| ---------- | --------------------------------------------- |
| Assignee   | Assign/unassign member cho Task               |
| Watcher    | Watch/unwatch Task                            |
| Attachment | Upload, list, download và delete bằng MinIO   |
| Email      | Mailtrap nhận email assign, status và Comment |
| Demo tuần  | Demo Phase 2 ngày 13/08                       |

## 11.2 Thứ Hai, 10/08/2026

### Task lớn

| Task lớn      | Phạm vi                                | Kết quả cuối ngày          |
| ------------- | -------------------------------------- | -------------------------- |
| Task Assignee | Migration, validation, API và selector | Assign/unassign thành công |
| Task Watcher  | Entity, API và control React           | Watch/unwatch thành công   |

### Task nhỏ

| ID         | Task nhỏ                                 | Loại    | Estimate  | Trạng thái |
| ---------- | ---------------------------------------- | ------- | ---------:| ---------- |
| ASN-FS-001 | Thêm assignee relation và migration      | BE/DB   | 0.75h     | Planned    |
| ASN-FS-002 | Implement assign/unassign API            | BE      | 1.5h      | Planned    |
| ASN-FS-003 | Validate assignee thuộc Project          | BE/Test | 0.75h     | Planned    |
| ASN-FS-004 | Tạo TaskWatcher và watch/unwatch API     | BE      | 1.5h      | Planned    |
| ASN-FS-005 | Tạo assignee selector và watcher control | FE      | 1.75h     | Planned    |
|            | **Tổng estimate**                        |         | **6.25h** |            |

## 11.3 Thứ Ba, 11/08/2026

### Task lớn

| Task lớn               | Phạm vi                                 | Kết quả cuối ngày                  |
| ---------------------- | --------------------------------------- | ---------------------------------- |
| MinIO Infrastructure   | Docker Compose và cấu hình bucket       | MinIO chạy local                   |
| Storage Adapter        | `ObjectStorageService` và MinIO adapter | Backend upload được object         |
| Attachment Persistence | Entity, migration và validation         | Metadata và giới hạn được kiểm tra |

### Task nhỏ

| ID         | Task nhỏ                                    | Loại  | Estimate  | Trạng thái |
| ---------- | ------------------------------------------- | ----- | ---------:| ---------- |
| ATT-FS-001 | Thêm MinIO vào Docker Compose               | Infra | 1h        | Planned    |
| ATT-FS-002 | Tạo `ObjectStorageService` và MinIO adapter | BE    | 2.25h     | Planned    |
| ATT-FS-003 | Tạo Attachment entity và migration          | BE/DB | 1h        | Planned    |
| ATT-FS-004 | Validate type, MIME, 10 MB và tối đa 5 tệp  | BE    | 2h        | Planned    |
|            | **Tổng estimate**                           |       | **6.25h** |            |

## 11.4 Thứ Tư, 12/08/2026

### Task lớn

| Task lớn            | Phạm vi                                   | Kết quả cuối ngày                       |
| ------------------- | ----------------------------------------- | --------------------------------------- |
| Attachment API      | Upload, list, download, delete và cleanup | Backend hoàn thành Attachment lifecycle |
| Attachment Frontend | Upload component, danh sách và action     | Quản lý tệp từ trình duyệt              |

### Task nhỏ

| ID         | Task nhỏ                                  | Loại | Estimate | Trạng thái |
| ---------- | ----------------------------------------- | ---- | --------:| ---------- |
| ATT-FS-005 | Implement Upload/List/Download/Delete API | BE   | 3h       | Planned    |
| ATT-FS-006 | Cleanup object khi xóa tệp hoặc Task      | BE   | 1h       | Planned    |
| ATT-FS-007 | Tạo Attachment UI                         | FE   | 2.5h     | Planned    |
|            | **Tổng estimate**                         |      | **6.5h** |            |

## 11.5 Thứ Năm, 13/08/2026

### Task lớn

| Task lớn            | Phạm vi                                          | Kết quả cuối ngày      |
| ------------------- | ------------------------------------------------ | ---------------------- |
| Kiểm thử Attachment | Type, size, count và lifecycle                   | Attachment đạt yêu cầu |
| Email Notification  | Mailtrap, template, event và listener sau commit | Có đủ ba loại email    |
| Demo tuần           | Assignee, watcher, Attachment và email           | Demo đạt tiêu chí tuần |

### Task nhỏ

| ID          | Task nhỏ                                    | Loại        | Estimate  | Trạng thái |
| ----------- | ------------------------------------------- | ----------- | ---------:| ---------- |
| ATT-FS-008  | Test Attachment                             | Integration | 1h        | Planned    |
| MAIL-FS-001 | Cấu hình Mailtrap và EmailService           | BE/Infra    | 1h        | Planned    |
| MAIL-FS-002 | Tạo 3 email template                        | BE          | 1h        | Planned    |
| MAIL-FS-003 | Publish event assign/status/comment         | BE          | 0.75h     | Planned    |
| MAIL-FS-004 | Tạo listener sau commit                     | BE          | 1h        | Planned    |
| MAIL-FS-005 | Loại trùng recipient và không gửi cho actor | BE          | 0.5h      | Planned    |
| MAIL-FS-006 | Test 3 loại email                           | Integration | 1h        | Planned    |
| W5-DEMO-001 | Chuẩn bị dữ liệu và chạy thử demo           | Demo        | 0.5h      | Planned    |
|             | **Tổng estimate**                           |             | **6.75h** |            |

### Demo 13/08/2026

| Bước | Nội dung demo                               | Kết quả mong đợi            |
| ----:| ------------------------------------------- | --------------------------- |
| 1    | Assign và unassign user                     | Chỉ member được assign      |
| 2    | Watch và unwatch Task                       | Trạng thái watcher cập nhật |
| 3    | Upload, list, download và delete Attachment | Lifecycle hoạt động         |
| 4    | Upload sai định dạng                        | Backend từ chối             |
| 5    | Upload tệp trên 10 MB                       | Backend từ chối             |
| 6    | Upload tệp thứ 6                            | Backend từ chối             |
| 7    | Assign, đổi status và thêm Comment          | Mailtrap nhận đủ email      |

---

# 12. Kế hoạch tuần 17–20/08

## 12.1 Mục tiêu tuần

| Task lớn     | Kết quả cần đạt                                 |
| ------------ | ----------------------------------------------- |
| Realtime     | Hai trình duyệt nhận Task status và Comment mới |
| Notification | Có notification bell, unread count và mark read |
| Slack        | Nhận event Task Done và Comment mới             |
| Regression   | Kiểm thử đầy đủ và sửa lỗi mức cao              |
| Bàn giao     | Swagger, README, migration và demo cuối         |

## 12.2 Thứ Hai, 17/08/2026

### Task lớn

| Task lớn                | Phạm vi                                                     | Kết quả cuối ngày               |
| ----------------------- | ----------------------------------------------------------- | ------------------------------- |
| WebSocket/STOMP Backend | Event, endpoint, broker, CONNECT và SUBSCRIBE authorization | Backend realtime an toàn        |
| React STOMP Client      | Client, token và reconnect                                  | Frontend kết nối được WebSocket |

### Task nhỏ

| ID        | Task nhỏ                                                 | Loại      | Estimate | Trạng thái |
| --------- | -------------------------------------------------------- | --------- | --------:| ---------- |
| RT-FS-001 | Định nghĩa event `TaskStatusChanged` và `CommentCreated` | BE/Design | 0.75h    | Planned    |
| RT-FS-002 | Cấu hình STOMP endpoint và broker                        | BE        | 0.75h    | Planned    |
| RT-FS-003 | Xác thực JWT khi CONNECT                                 | BE        | 1.5h     | Planned    |
| RT-FS-004 | Kiểm tra quyền SUBSCRIBE theo Project                    | BE        | 1.5h     | Planned    |
| RT-FS-005 | Broadcast sau khi transaction commit                     | BE        | 0.75h    | Planned    |
| RT-FS-006 | Tạo React STOMP client và reconnect                      | FE        | 1.75h    | Planned    |
|           | **Tổng estimate**                                        |           | **7h**   |            |

## 12.3 Thứ Ba, 18/08/2026

### Task lớn

| Task lớn             | Phạm vi                                          | Kết quả cuối ngày                     |
| -------------------- | ------------------------------------------------ | ------------------------------------- |
| Realtime Frontend    | Subscribe theo Project, cập nhật Task và Comment | Hai trình duyệt cập nhật không reload |
| Notification Backend | Entity, API và push qua STOMP                    | Notification được lưu và gửi          |

### Task nhỏ

| ID          | Task nhỏ                              | Loại        | Estimate  | Trạng thái |
| ----------- | ------------------------------------- | ----------- | ---------:| ---------- |
| RT-FS-007   | Subscribe/unsubscribe theo Project    | FE          | 1h        | Planned    |
| RT-FS-008   | Cập nhật Task và Comment không reload | FE          | 2h        | Planned    |
| RT-FS-009   | Test với hai user và hai trình duyệt  | Integration | 1h        | Planned    |
| NOTI-FS-001 | Tạo Notification entity và migration  | BE/DB       | 1h        | Planned    |
| NOTI-FS-002 | Implement List/Read/Read-all API      | BE          | 1.5h      | Planned    |
| NOTI-FS-003 | Push Notification qua STOMP           | BE          | 0.75h     | Planned    |
|             | **Tổng estimate**                     |             | **7.25h** |            |

## 12.4 Thứ Tư, 19/08/2026

### Task lớn

| Task lớn              | Phạm vi                                                     | Kết quả cuối ngày             |
| --------------------- | ----------------------------------------------------------- | ----------------------------- |
| Notification Frontend | Bell, unread count và mark read                             | Notification dùng được        |
| Slack Integration     | Abstraction, adapter, trigger, timeout và failure isolation | Slack nhận đúng event         |
| Regression            | Kiểm thử end-to-end và IDOR                                 | Phát hiện lỗi trước ngày demo |

### Task nhỏ

| ID          | Task nhỏ                                         | Loại        | Estimate  | Trạng thái |
| ----------- | ------------------------------------------------ | ----------- | ---------:| ---------- |
| NOTI-FS-004 | Tạo notification bell, unread count và mark read | FE          | 2h        | Planned    |
| WH-FS-001   | Tạo `OutboundWebhookService`                     | BE          | 0.5h      | Planned    |
| WH-FS-002   | Implement Slack adapter                          | BE          | 1h        | Planned    |
| WH-FS-003   | Trigger khi Task Done và có Comment mới          | BE          | 1h        | Planned    |
| WH-FS-004   | Cấu hình timeout và log lỗi an toàn              | BE          | 0.5h      | Planned    |
| WH-FS-005   | Test Slack lỗi không rollback                    | Integration | 0.75h     | Planned    |
| FIN-001     | Full regression và test IDOR                     | Test        | 2.5h      | Planned    |
|             | **Tổng estimate**                                |             | **8.25h** |            |

## 12.5 Thứ Năm, 20/08/2026

### Task lớn

| Task lớn            | Phạm vi                                          | Kết quả cuối ngày       |
| ------------------- | ------------------------------------------------ | ----------------------- |
| Sửa lỗi cuối        | Critical và High defects                         | Build ổn định           |
| Hoàn thiện tài liệu | Swagger, README, `.env.example`, thiết kế và ERD | Có bộ tài liệu bàn giao |
| Chuẩn bị release    | Demo data, dry-run, clean clone và migration     | Có thể chạy lại từ đầu  |
| Demo và bàn giao    | Full end-to-end flow                             | Hoàn thành dự án        |

### Task nhỏ

| ID      | Task nhỏ                                     | Loại     | Estimate | Trạng thái |
| ------- | -------------------------------------------- | -------- | --------:| ---------- |
| FIN-002 | Sửa lỗi Critical/High                        | BE/FE    | 2h       | Planned    |
| FIN-003 | Hoàn thiện Swagger, README và `.env.example` | Tài liệu | 2h       | Planned    |
| FIN-004 | Cập nhật thiết kế và ERD                     | Tài liệu | 0.75h    | Planned    |
| FIN-005 | Chuẩn bị dữ liệu và chạy thử demo            | Demo     | 1.5h     | Planned    |
| FIN-006 | Kiểm tra clean clone và migration            | Bàn giao | 0.75h    | Planned    |
| FIN-007 | Cập nhật Azure Boards                        | Theo dõi | 0.5h     | Planned    |
|         | **Tổng estimate**                            |          | **7.5h** |            |

### Demo cuối 20/08/2026

| Bước | Nội dung demo                      | Kết quả mong đợi                         |
| ----:| ---------------------------------- | ---------------------------------------- |
| 1    | Register, Login, Refresh và Logout | Auth hoạt động đầy đủ                    |
| 2    | Project CRUD                       | Đúng quyền Owner                         |
| 3    | Task CRUD và state machine         | Transition đúng                          |
| 4    | Search, Filter và Pagination       | Kết quả chính xác                        |
| 5    | Comment CRUD                       | Đúng quyền author/Owner                  |
| 6    | Owner, Editor và Viewer            | Backend chặn đúng quyền                  |
| 7    | Assignee và watcher                | Chỉ member hợp lệ                        |
| 8    | Attachment                         | Đúng type, size và count                 |
| 9    | Mailtrap                           | Nhận email đúng trigger                  |
| 10   | Hai trình duyệt realtime           | Không cần reload                         |
| 11   | Notification                       | Unread count và mark read hoạt động      |
| 12   | Slack                              | Nhận Task Done và Comment mới            |
| 13   | Slack lỗi                          | Task/Comment vẫn commit                  |
| 14   | Truy cập và subscribe trái quyền   | Backend từ chối                          |
| 15   | Chạy dự án theo README             | Clone, migration và khởi động thành công |

---

# 13. Chiến lược kiểm thử

## Unit test

- Refresh-token rotation và reuse detection.
- Task state machine.
- ProjectPermissionService.
- Quy tắc Owner cuối cùng.
- Attachment validation.
- Email và Slack failure isolation.

## Integration test

- Register/Login/Refresh/Logout.
- Project isolation.
- Task và Comment authorization.
- Owner/Editor/Viewer.
- Assignee phải thuộc Project.
- Attachment.
- Rate limit.
- WebSocket CONNECT và SUBSCRIBE.

## Frontend test

- Validation Register/Login.
- ProtectedRoute.
- Refresh interceptor.
- Hiển thị action theo role.
- Status action.
- Search/filter/pagination.
- Notification unread count.

---

# 14. Definition of Ready

Một Work Item được xem là sẵn sàng khi:

- Có mục tiêu rõ ràng.
- Có Parent User Story hoặc Feature.
- Có acceptance criteria.
- Đã biết dependency về API hoặc schema.
- Có estimate.
- Được gán đúng iteration.
- Không còn blocker về requirement.
- Có thể hoàn thành trong tuần dự kiến.

---

# 15. Definition of Done

Một User Story chỉ được chuyển Done khi:

- Acceptance criteria đạt.
- Backend và Frontend đã tích hợp.
- Có validation ở Backend.
- Có kiểm tra quyền ở service layer.
- Frontend có loading, empty và error state.
- Test liên quan đã chạy.
- Swagger hoặc tài liệu được cập nhật.
- Code đã push.
- Commit hoặc PR liên kết với Work Item.
- `Remaining Work = 0`.
- Không còn lỗi Critical/High liên quan.
- Có thể demo trên trình duyệt.

---

# 16. Rủi ro

| Rủi ro                                   | Mức ảnh hưởng | Cách xử lý                                          |
| ---------------------------------------- | ------------- | --------------------------------------------------- |
| Refresh interceptor bị lặp               | Cao           | Single-flight, retry một lần, test trên trình duyệt |
| Lỗi phân quyền hoặc IDOR                 | Rất cao       | `ProjectPermissionService`, test nhiều user         |
| Phạm vi tuần quá lớn                     | Cao           | UI đơn giản, ưu tiên luồng demo bắt buộc            |
| Hai nguồn phân quyền Project             | Cao           | Dùng `project_members` làm nguồn chính              |
| Xóa Owner cuối cùng do request đồng thời | Cao           | Transaction và lock membership                      |
| MinIO và database lệch dữ liệu           | Cao           | Storage abstraction, cleanup và log                 |
| Mail hoặc Slack làm lỗi nghiệp vụ        | Trung bình    | Listener sau commit, timeout và log                 |
| WebSocket auth chậm tiến độ              | Trung bình    | Chỉ realtime status và comment                      |
| Tài liệu lệch code                       | Trung bình    | Cập nhật ở mỗi demo gate                            |
