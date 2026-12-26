# CosmeticStore

Nền tảng ứng dụng quản lý bán hàng cho cửa hàng mỹ phẩm, dùng Java, Spring Boot, Spring MVC, Thymeleaf và Salespoint Framework.

## Công nghệ và phiên bản

- Java: 25 (máy phát triển đã kiểm tra: 25.0.4.1)
- Maven: 3.9.5
- Spring Boot: 4.1.1
- Salespoint Framework: 11.0.0
- Database: H2 trong profile `dev`; PostgreSQL trong profile `postgres`

Salespoint 11.0.0 yêu cầu Java 25 và được xây dựng với Spring Boot 4.1.1. Annotation `@EnableSalespoint` bật cấu hình lõi của Salespoint. Dự án dùng Catalog, Inventory, Orders và User Accounts do Salespoint cung cấp, không định nghĩa lại các module này.

## Yêu cầu

- JDK 25
- Maven 3.9+
- PostgreSQL chỉ cần thiết khi chạy profile `postgres`

## Chạy trong VS Code

1. Cài Extension Pack for Java và Extension Pack for Spring Boot.
2. Mở thư mục `CosmeticStore` trong VS Code và chọn JDK 25 làm Java runtime.
3. Chạy `mvn spring-boot:run` trong terminal tích hợp. Mặc định project dùng profile `dev` và H2 trong bộ nhớ.
4. Mở <http://localhost:8080>.

## Đăng nhập phát triển

Tài khoản mẫu được tạo qua `UserAccountManagement` và chỉ được seed khi profile `dev` hoạt động:

| Vai trò | Tên đăng nhập | Mật khẩu mặc định dev |
|---|---|---|
| MANAGER | `manager` | `ManagerDev123!` |
| STAFF | `staff` | `StaffDev123!` |

Salespoint mã hóa mật khẩu khi lưu. Có thể override bằng `MANAGER_SAMPLE_USERNAME`, `MANAGER_SAMPLE_PASSWORD`, `STAFF_SAMPLE_USERNAME` và `STAFF_SAMPLE_PASSWORD`. Không dùng profile `dev` hoặc các mật khẩu mẫu này khi triển khai.

Security kiểm tra quyền ở server: `/manager/**` yêu cầu `MANAGER`; `/staff/**` cho `MANAGER` và `STAFF`. Hãy đặt các màn hình quản trị và thao tác nhân viên tương lai dưới đúng prefix này. Trang `/login` dùng form login Spring Security; đăng xuất là POST `/logout` với CSRF token.

Các lệnh Maven tương đương:

```powershell
mvn clean compile
mvn test
mvn spring-boot:run
```

## PostgreSQL

Tạo database `cosmeticstore`, rồi cấu hình biến môi trường trước khi chạy:

```powershell
$env:SPRING_PROFILES_ACTIVE = "postgres"
$env:DB_URL = "jdbc:postgresql://localhost:5432/cosmeticstore"
$env:DB_USERNAME = "cosmeticstore"
$env:DB_PASSWORD = "<mật-khẩu-của-bạn>"
mvn spring-boot:run
```

Không đưa mật khẩu thật vào Git. `spring.jpa.hibernate.ddl-auto=update` được cấu hình để Hibernate cập nhật schema khi phát triển; cần rà soát chiến lược migration trước khi triển khai thật. Salespoint tự quản lý entity và repository thuộc các module của framework.

## Dependency chính

- `de.tudresden.inf.st:salespoint-framework:11.0.0`
- Spring Boot Web MVC, Thymeleaf và Data JPA starters
- PostgreSQL JDBC driver và H2 (runtime)
- Spring Boot Starter WebMVC Test (test)

Salespoint Maven repository được khai báo trong `pom.xml` qua HTTPS tại `https://www.st.inf.tu-dresden.de/SalesPoint/repository` (cùng repository chính thức, dùng giao thức bảo mật để Maven tải dependency được).

## Tài liệu

- [Salespoint Reference](https://st.inf.tu-dresden.de/SalesPoint/salespoint-reference.html)
- [Salespoint official website](https://st.inf.tu-dresden.de/SalesPoint/index.html)
- [Salespoint GitHub](https://github.com/st-tu-dresden/salespoint)
- [Salespoint changelog](https://st.inf.tu-dresden.de/SalesPoint/changelog.html)
