# CosmeticStore

Nền tảng ứng dụng quản lý bán hàng cho cửa hàng mỹ phẩm, dùng Java, Spring Boot, Spring MVC, Thymeleaf và Salespoint Framework.

## Công nghệ và phiên bản

- Java: 25 (máy phát triển đã kiểm tra: 25.0.4.1)
- Maven: 3.9.5
- Spring Boot: 4.1.1
- Salespoint Framework: 11.0.0
- Cơ sở dữ liệu: H2 trong profile `dev`; PostgreSQL trong profile `postgres`

Salespoint 11.0.0 yêu cầu Java 25 và được xây dựng với Spring Boot 4.1.1. Annotation `@EnableSalespoint` bật cấu hình lõi của Salespoint. Dự án dùng Catalog và User Accounts do Salespoint cung cấp. Tồn kho mỹ phẩm được mở rộng theo lô có hạn sử dụng bằng entity `InventoryBatch`; luồng bán hàng gọi nghiệp vụ này khi xác nhận đơn.

## Yêu cầu

- JDK 25
- Maven 3.9+
- PostgreSQL chỉ cần thiết khi chạy profile `postgres`

## Chạy trong VS Code

1. Cài Extension Pack for Java và Extension Pack for Spring Boot.
2. Mở thư mục `CosmeticStore` trong VS Code và chọn JDK 25 làm môi trường chạy Java.
3. Chạy `mvn spring-boot:run` trong terminal tích hợp. Mặc định dự án dùng profile `dev` và H2 lưu tại `data/cosmeticstore`, dữ liệu còn sau khi khởi động lại.
4. Mở <http://localhost:8080>.

## Đăng nhập phát triển

Tài khoản mẫu được tạo qua `UserAccountManagement` và chỉ được khởi tạo khi profile `dev` hoạt động:

| Vai trò | Tên đăng nhập | Mật khẩu mặc định dev |
|---|---|---|
| MANAGER | `manager` | `ManagerDev123!` |
| STAFF | `staff` | `StaffDev123!` |

Salespoint mã hóa mật khẩu khi lưu. Có thể ghi đè bằng `MANAGER_SAMPLE_USERNAME`, `MANAGER_SAMPLE_PASSWORD`, `STAFF_SAMPLE_USERNAME` và `STAFF_SAMPLE_PASSWORD`. Không dùng profile `dev` hoặc các mật khẩu mẫu này khi triển khai.

Spring Security kiểm tra quyền ở máy chủ: `/manager/**` yêu cầu `MANAGER`; `/staff/**` cho `MANAGER` và `STAFF`. Hãy đặt các màn hình quản trị và thao tác nhân viên tương lai dưới đúng tiền tố này. Trang `/login` dùng biểu mẫu đăng nhập của Spring Security; đăng xuất gửi POST tới `/logout` kèm mã thông báo CSRF.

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

## Thư viện chính

- `de.tudresden.inf.st:salespoint-framework:11.0.0`
- Spring Boot Web MVC, Thymeleaf và các starter Data JPA
- PostgreSQL JDBC driver và H2 (runtime)
- Spring Boot Starter WebMVC Test (test)

## Quản lý sản phẩm

Đăng nhập bằng Manager hoặc Staff rồi mở `/staff/products` để xem, tìm theo mã/tên và xem chi tiết sản phẩm. Manager có thể thêm, chỉnh sửa và ngừng kinh doanh tại các URL `/manager/products/**`; Staff chỉ có quyền đọc. Quyền được kiểm tra ở Spring Security phía server.

Sản phẩm mỹ phẩm là entity `CosmeticProduct` mở rộng `org.salespointframework.catalog.Product`; `CosmeticProductCatalog` mở rộng `Catalog<CosmeticProduct>` của Salespoint. Tên, giá, mã định danh và danh mục kế thừa/tận dụng Product; entity bổ sung mã nghiệp vụ, thương hiệu, dung tích, mô tả và trạng thái kinh doanh. Ngừng kinh doanh chỉ đổi trạng thái, không xóa dữ liệu. Giá được lưu bằng `Money` theo VND. Các trường form được kiểm tra tại server.

Các luồng quản lý sản phẩm được kiểm tra bằng MockMvc trong `mvn test`, gồm tạo, mã trùng, dữ liệu không hợp lệ, tìm kiếm, sửa, ngừng kinh doanh và phân quyền hai vai trò.

Kho Maven của Salespoint được khai báo trong `pom.xml` qua HTTPS tại `https://www.st.inf.tu-dresden.de/SalesPoint/repository` (đây là kho chính thức, dùng giao thức bảo mật để Maven tải thư viện).

## Tài liệu

- [Tài liệu tham khảo Salespoint](https://st.inf.tu-dresden.de/SalesPoint/salespoint-reference.html)
- [Trang chính thức của Salespoint](https://st.inf.tu-dresden.de/SalesPoint/index.html)
- [Mã nguồn Salespoint trên GitHub](https://github.com/st-tu-dresden/salespoint)
- [Nhật ký thay đổi của Salespoint](https://st.inf.tu-dresden.de/SalesPoint/changelog.html)

## Dữ liệu sản phẩm mẫu

Profile `dev` nạp 100 sản phẩm tham chiếu từ `src/main/resources/data/cosmetic-products.csv` qua `DevelopmentProductInitializer` và Catalog của Salespoint. Mỗi dòng lưu thông tin sản phẩm, giá tham chiếu bằng VND, đường dẫn trang Guardian và ngày tra cứu. Mã sản phẩm đã tồn tại sẽ bị bỏ qua để việc khởi tạo lặp lại không tạo bản ghi trùng.

Chạy `mvn spring-boot:run` với profile `dev` mặc định, đăng nhập bằng `manager` hoặc `staff`, sau đó mở <http://localhost:8080/staff/products>. Tìm kiếm theo tên sản phẩm hoặc mã `MP001`–`MP100`.

Các bài test kiểm tra 100 mã mẫu duy nhất, các trường bắt buộc, giá dương, trạng thái ban đầu `ACTIVE`, khởi tạo lặp lại, tìm kiếm, quản lý sản phẩm và quyền truy cập của Manager/Staff.

## Hình ảnh sản phẩm

`CosmeticProduct.imagePath` lưu đường dẫn HTTPS của ảnh Pexels cho từng sản phẩm mẫu. Trình duyệt tải ảnh từ Pexels; `/images/products/placeholder.svg` là ảnh thay thế cục bộ khi không tải được ảnh. `image_sources.csv` lưu trang ảnh, đường dẫn ảnh và trang giấy phép. Các ảnh chỉ mang tính minh họa và không đại diện cho bao bì thật của sản phẩm được liệt kê. Hãy xem [giấy phép Pexels](https://www.pexels.com/license/) trước khi sử dụng lại.

## Bảng điều khiển H2 (chỉ dùng trong môi trường dev)

Với profile `dev` mặc định, chạy `mvn spring-boot:run`, sau đó mở <http://localhost:8080/h2-console>. Sử dụng JDBC URL `jdbc:h2:file:./data/cosmeticstore`, người dùng `sa` và để trống mật khẩu. H2 Console được cấu hình trong `application.properties`; profile PostgreSQL sẽ tắt nó. Dữ liệu database được giữ trong thư mục `data` ở thư mục gốc project và đã được Git bỏ qua.

## Quản lý thương hiệu

Manager có thể quản lý thương hiệu tại `/manager/brands`. Mã thương hiệu và tên đã chuẩn hóa theo chữ hoa/thường hoặc khoảng trắng phải là duy nhất. Việc ngừng hoạt động sử dụng trạng thái mềm: sản phẩm hiện có vẫn giữ liên kết và tên thương hiệu hiển thị, trong khi sản phẩm mới hoặc đang chỉnh sửa chỉ có thể chọn thương hiệu đang hoạt động. `CosmeticProduct` giữ cột thương hiệu dạng văn bản cũ để chuyển đổi an toàn các dòng dữ liệu hiện có trong H2/PostgreSQL. `BrandDataInitializer` có tính lặp lại, tạo lại hoặc tái sử dụng Brand và cập nhật `brand_id` cho từng sản phẩm mà không thay đổi các trường khác. `CosmeticProduct.brandEntity` là quan hệ nhiều-một được quản lý; `getBrand()` cung cấp tên thương hiệu hiển thị cho các view Thymeleaf hiện có.

## Quản lý nhân viên

Manager có thể truy cập `/manager/employees` để xem, tìm kiếm, lọc, tạo, chỉnh sửa, khóa/mở khóa và đặt lại mật khẩu cho tài khoản nhân viên. Chức năng sử dụng trực tiếp Salespoint `UserAccount` và `UserAccountManagement`; không tạo entity tài khoản hoặc cơ chế xác thực thay thế.

Họ và tên, email, role và trạng thái sử dụng các thuộc tính được Salespoint `UserAccount` hỗ trợ. Mật khẩu mới được Salespoint mã hóa bằng `PasswordEncoder` hiện có. `/manager/employees/**` chỉ được truy cập bởi role `MANAGER`; tài khoản Staff bị khóa không thể đăng nhập hoặc tiếp tục truy cập các khu vực bảo vệ.

## Quản lý tồn kho và lô hàng

Manager và Staff có thể xem tồn kho tại `/staff/inventory`. Manager có thể nhập lô hàng và điều chỉnh số lượng tồn; thao tác ghi dữ liệu nằm dưới `/manager/inventory/**` và được bảo vệ bởi Spring Security. Mỗi `InventoryBatch` lưu mã lô, sản phẩm, ngày nhập, hạn sử dụng và số lượng đã nhập; số lượng còn lại nằm trong `MultiInventoryItem` của Salespoint, truy cập qua `MultiInventory`. Salespoint không tự trừ `MultiInventoryItem` khi hoàn tất đơn, nên `InventoryService` chọn lô theo FEFO. Mã lô là duy nhất. Không cho nhập số lượng không dương, ngày nhập ở tương lai hoặc hàng đã hết hạn.

Danh sách cảnh báo hiển thị lô còn hàng có hạn sử dụng từ hôm nay đến hết ngưỡng cấu hình. Mặc định ngưỡng là 30 ngày và có thể thay bằng biến môi trường `INVENTORY_EXPIRY_WARNING_DAYS`. Hàng hết hạn được giữ lại để kiểm kê nhưng không được chọn khi xuất theo FEFO.

`InventoryService.deductByFefo(productCode, quantity)` cung cấp thao tác xuất kho theo hạn sử dụng sớm nhất, khóa các lô liên quan trong giao dịch và chỉ cập nhật khi tổng lượng hàng đủ. `SaleService` gọi thao tác này khi xác nhận bán hàng.

## Bán hàng và lịch sử đơn hàng

Manager và Staff bán hàng tại `/staff/cart`: tìm sản phẩm, thêm vào giỏ, sửa số lượng, nhập tiền khách đưa và xác nhận. Giỏ hàng dùng `Cart` của Salespoint và nằm trong session. `SaleService.checkout` kiểm tra lại giá, trạng thái và tồn kho, trừ kho theo FEFO rồi lưu đơn qua `OrderManagement` trong một transaction; bất kỳ bước nào lỗi thì toàn bộ được hoàn tác. Trạng thái đơn chuyển từ `OPEN` sang `PAID` rồi `COMPLETED`.

Lịch sử nằm tại `/staff/orders`. Manager xem mọi đơn, Staff chỉ xem đơn của mình. `SaleAllocation` lưu mã sản phẩm, đơn giá lúc bán và số lượng lấy từ từng lô.

Profile `dev` tạo sẵn lô mẫu: `MP002` có hai lô (một lô gần hết hạn), `MP003` có một lô đã hết hạn, `MP004` chỉ còn một sản phẩm, `MP001` chưa có hàng.

Nếu máy còn database của phiên bản cũ (cột `available_quantity`), hãy tắt ứng dụng và xóa các file `cosmeticstore.*.db` trong thư mục `data/` trước khi chạy lại; với PostgreSQL thì tạo lại database. `ddl-auto=update` không tự xóa cột cũ nên việc nhập lô sẽ báo lỗi. Dữ liệu đã nhập tay sẽ mất, dữ liệu mẫu được tạo lại.

## Lịch sử kho

Mỗi lần nhập lô hoặc điều chỉnh tồn được lưu vào `StockMovement`: số cũ, số mới, lý do, người thực hiện và thời gian. Điều chỉnh tồn bắt buộc có lý do. Manager tra cứu tại `/manager/inventory/history` theo mã lô hoặc mã sản phẩm. Lượng xuất bán theo lô nằm trong chi tiết đơn hàng. Danh sách sản phẩm được phân trang, mỗi trang 20 sản phẩm.
