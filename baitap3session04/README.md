# Bài 3 · Session 04 — Order Service tìm Product Service qua Eureka

Gọi **`GET http://localhost:8083/api/v1/orders/getProduct/1`** để lấy sản phẩm số 1 **qua Order Service**. Client luôn gọi cùng URL này. Khi Product Service đổi cổng, Order Service đọc địa chỉ mới từ Eureka và chuyển yêu cầu đến đúng instance.

## Cách gọi

```mermaid
sequenceDiagram
    participant C as Postman
    participant O as Order Service
    participant E as Eureka Server
    participant P as Product Service
    O->>E: Đồng bộ danh bạ định kỳ
    E-->>O: Các instance đã đăng ký
    C->>O: GET /api/v1/orders/getProduct/1
    O->>O: discoveryClient.getInstances("PRODUCT-SERVICE")
    alt Có instance
        O->>P: GET /api/v1/products/1 tại URI của instance
        P-->>O: JSON sản phẩm
        O-->>C: 200 và JSON sản phẩm
    else Danh sách trống
        O-->>C: 503 Service Unavailable
    end
```

`ProductCatalogClient` lấy URI bằng `ServiceInstance.getUri()`, nối đường dẫn `/api/v1/products/{id}` và gọi bằng `RestClient`. Nếu một địa chỉ còn trong cache nhưng tiến trình đã dừng, client thử instance tiếp theo. Nếu tất cả đều không liên lạc được, `GlobalExceptionHandler` trả HTTP 503 cùng `ApiResponseError`. Khi Product Service còn hoạt động và xác nhận thiếu sản phẩm, Order trả **404**. Hai kết quả giúp client phân biệt giữa “chưa tra cứu được” và “đã tra cứu nhưng không có sản phẩm”.

Luồng `POST /api/v1/orders` cũng dùng `ProductCatalogClient` để lấy đơn giá thật trước khi lưu đơn vào `order_db`. Nếu tra giá thất bại, request kết thúc trước thao tác ghi. Luồng `GET /api/v1/orders/{id}` vẫn đọc tổng tiền đã lưu và có thể trả đơn cũ ngay cả khi Product Service đang dừng.

## Mở project và chạy

1. Dùng JDK 21 và mở thư mục chứa `settings.gradle` trong IntelliJ IDEA. Khởi động **discovery-server của bài 1 Session 04** nếu [Dashboard Eureka](http://localhost:8761/) chưa hoạt động.
2. Trên Windows đã cài PostgreSQL 18, mở PowerShell tại thư mục bài và chạy các script dưới đây. Chúng khởi động các database thực hành của Session 03 hoặc tạo database khi chạy lần đầu.

   ```powershell
   .\product-service\start-postgres.ps1
   .\order-service\start-postgres.ps1
   ```

3. Chạy `OrderServiceApplication` và `ProductServiceApplication` trong IntelliJ. Order dùng cổng **8083**. Product mặc định dùng **9090**. Chờ `PRODUCT-SERVICE` hiện `UP` trên Dashboard. Order làm mới danh bạ mỗi 5 giây và có thể cần thêm thời gian để nhận thay đổi từ Eureka Server.
4. Mở [URL tra sản phẩm qua Order](http://localhost:8083/api/v1/orders/getProduct/1) hoặc import `DiscoveryClient.postman_collection.json`. Collection có hai nhóm request cho hai trạng thái đang chạy và đã dừng của Product. Nếu database mới chưa có sản phẩm, dùng `POST http://localhost:9090/api/v1/products` với JSON `{"name":"Bút bi xanh","price":5000,"stockQuantity":12}`, rồi thay `productId` trong collection bằng ID nhận được.

Customer Service cũng nằm trong project. Nếu muốn xem đủ ba service trên Dashboard, chạy `.\customer-service\start-postgres.ps1` rồi chạy `CustomerServiceApplication` ở cổng 8081.

## Tự thử đổi cổng và lỗi 503

Giữ nguyên tiến trình Order Service suốt phép thử. Từ thư mục bài, dùng một terminal riêng cho Product Service. Nếu Product đã chạy trong IntelliJ thì dừng instance đó trước.

1. Chạy Product ở cổng ban đầu bằng `.\gradlew.bat :product-service:bootRun --args="--server.port=8082"`. Chờ đăng ký rồi gọi `GET /api/v1/orders/getProduct/1` trên cổng 8083.
2. Dừng Product bằng `Ctrl+C` và gọi lại đúng URL trên Order. API trả **503** khi instance cũ không kết nối được hoặc khi Order đã nhận danh sách trống. Cũng có thể thử trường hợp danh sách trống bằng cách mở Eureka và Order trước khi khởi động Product.
3. Chạy lại Product bằng `.\gradlew.bat :product-service:bootRun` để dùng cổng mặc định **9090**. Chờ đăng ký mới rồi gọi lại **cùng URL**. Order trả **200**. Có thể đổi cổng khác bằng biến môi trường `PRODUCT_PORT` khi khởi động Product.

## Kết quả đã chạy

| Trạng thái của Product | Kết quả tại `GET /api/v1/orders/getProduct/1` |
| --- | --- |
| Đăng ký ở 8082 | HTTP 200, trả sản phẩm số 1. |
| Đã dừng, Order còn giữ địa chỉ cũ | HTTP 503, thông báo không có instance phản hồi thành công. |
| Eureka không còn instance Product | HTTP 503, phản hồi JSON bên dưới. |
| Đăng ký lại ở 9090, cổng 8082 đã đóng | HTTP 200, trả đúng sản phẩm số 1 qua cùng tiến trình Order. |

```json
{
  "timestamp": "2026-12-10T08:16:35",
  "status": 503,
  "error": "Service Unavailable",
  "message": "Eureka chưa ghi nhận instance nào của Product Service.",
  "path": "/api/v1/orders/getProduct/1"
}
```

Dữ liệu sản phẩm nhận được qua Order khi Product chạy ở cổng 9090:

```json
{"id":1,"name":"Bút bi xanh","price":5000.00,"stockQuantity":12}
```

![Dashboard ghi nhận Product Service ở cổng 9090 và Order Service ở cổng 8083](docs/eureka-9090.png)
