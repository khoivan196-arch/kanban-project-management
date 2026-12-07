\# KanbanFlow - Hệ thống quản lý dự án theo Kanban



\## 1. Giới thiệu



KanbanFlow là hệ thống quản lý dự án trên nền tảng Web,

hỗ trợ quản lý công việc nhóm theo phương pháp Kanban.



\## 2. Công nghệ sử dụng



\- Java 17

\- Spring Boot 3.2.5

\- Spring Security và BCrypt

\- Spring Data JPA và Hibernate

\- HTML, JavaScript, Bootstrap 5

\- MySQL

\- WebSocket và STOMP

\- Maven

\- Eclipse IDE

\- Git và GitHub



\## 3. Chức năng hệ thống



\- Đăng ký và đăng nhập.

\- Quản lý tài khoản và phân quyền.

\- Quản lý Workspace.

\- Quản lý dự án và thành viên.

\- Quản lý bảng Kanban.

\- Quản lý công việc.

\- Kéo thả công việc giữa các cột.

\- Gán người phụ trách.

\- Tìm kiếm và lọc công việc.

\- Quản lý nhãn, mức ưu tiên và deadline.

\- Bình luận và đính kèm tài liệu.

\- Thông báo thời gian thực.

\- Quản lý công việc cá nhân.

\- Dashboard thống kê tiến độ.



\## 4. Vai trò người dùng



| Vai trò | Chức năng |

|---|---|

| Admin | Quản trị hệ thống |

| Project Owner / PM | Quản lý dự án |

| Team Lead | Điều phối công việc |

| Member | Thực hiện công việc |

| Viewer | Theo dõi dự án |



\## 5. Hướng dẫn cài đặt



\### Bước 1: Clone repository



git clone https://github.com/khoivan196-arch/kanban-project-management.git



\### Bước 2: Khởi tạo database



\- Mở phpMyAdmin.

\- Tạo database qlkanban\_v2 nếu chưa tồn tại.

\- Import file database/qlkanban\_v2.sql.



\### Bước 3: Cấu hình database



Mở file src/main/resources/application.properties.



Điều chỉnh username và password MySQL phù hợp

với môi trường trên máy tính.



\### Bước 4: Import vào Eclipse



\- File > Import.

\- Maven > Existing Maven Projects.

\- Chọn thư mục chứa pom.xml.

\- Nhấn Finish.



\### Bước 5: Chạy chương trình



Mở KanbanBackendApplication.java.

Chọn Run As > Java Application.



\### Bước 6: Truy cập website



http://localhost:8086



\## 6. Cấu trúc thư mục



\- src/main/java: Backend.

\- src/main/resources/static: Frontend.

\- database: Cơ sở dữ liệu MySQL.

\- docs: Tài liệu phân tích và thiết kế.

\- pom.xml: Cấu hình Maven.



\## 7. Thông tin đồ án



\- Đề tài: Hệ thống quản lý dự án theo Kanban.

\- Loại đồ án: Đồ án chuyên ngành.

\- Trường: Đại học Công nghệ Sài Gòn (STU).

