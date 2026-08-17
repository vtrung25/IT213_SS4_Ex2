# So sánh Phương án Thiết kế Lớp Dữ liệu: JPA Entity vs Record DTO

Trong thiết kế hệ thống bóc tách dữ liệu sử dụng Trí tuệ Nhân tạo (LLM), việc lựa chọn lớp dữ liệu nhận kết quả từ `BeanOutputConverter` ảnh hưởng lớn tới tính bền vững, bảo mật và hiệu năng của ứng dụng. Dưới đây là phân tích chi tiết hai phương án dưới góc nhìn **Lập trình phòng thủ (Defensive Programming)**, **tính đóng gói (Encapsulation)**, và **ràng buộc kỹ thuật của Hibernate/JPA**.

---

## 1. So Sánh Chi Tiết Hai Phương Án

| Tiêu chí | Phương án 1: Dùng trực tiếp JPA Entity | Phương án 2: Dùng Java Record DTO trung gian |
| :--- | :--- | :--- |
| **Tính Đóng Gói (Encapsulation)** | **Kém.** JPA Entity bắt buộc phải có các setter công khai (public/protected) và constructor rỗng, cho phép sửa đổi dữ liệu tùy ý. | **Tuyệt vời.** Java Record hoàn toàn bất biến (immutable), các trường là final, không có setter. Dữ liệu một khi được tạo ra là không thể thay đổi. |
| **Kiểm Chứng Dữ Liệu (Validation)** | **Phức tạp & Khó kiểm soát.** Validate diễn ra muộn (khi lưu DB). Dữ liệu lỗi có thể gây ô nhiễm bộ nhớ cache (First-level Cache) của Hibernate. | **Sớm & Chủ động.** Thực hiện ngay tại hàm tạo (Compact Constructor) của Record trước khi dữ liệu đi vào logic xử lý nghiệp vụ. |
| **Ràng Buộc Hibernate (JPA Constraints)** | **Xung đột nghiêm trọng.** LLM không hiểu cơ chế tự sinh ID (`@GeneratedValue`), trường kiểm toán (`createdAt`), hay các quan hệ `@ManyToOne`. | **Không bị ràng buộc.** Tách biệt hoàn toàn mô hình DB khỏi mô hình trao đổi dữ liệu (Data Transfer). |
| **Rủi ro Bảo Mật & Dữ Liệu Rác** | **Cao.** LLM có thể trả về thuộc tính độc hại hoặc bị thiếu các trường bắt buộc gây crash giao dịch DB. | **Thấp.** DTO hoạt động như một lớp lọc "phòng ngự" (Shielding Layer), lọc và kiểm tra dữ liệu trước khi ánh xạ. |

---

## 2. Phân Tích Sâu Dưới Góc Nhìn Kỹ Thuật

### 2.1. Ràng buộc của Hibernate/JPA và Lý do Phương án 1 Thất Bại
Hibernate (JPA Provider) có các yêu cầu kỹ thuật đặc thù mâu thuẫn trực tiếp với kết quả trả về tự do từ mô hình AI:
1. **Default Constructor (Constructor mặc định):** Hibernate cần khởi tạo Proxy Entity bằng constructor không tham số, sau đó dùng Reflection để gán giá trị. Điều này tạo cơ hội cho một thực thể rỗng hoặc thiếu trường bắt buộc tồn tại trong bộ nhớ.
2. **Auto-generated ID (Khóa chính tự sinh):** Trường `id` của JPA Entity thường được gán tự động bởi database (`@GeneratedValue`). Nếu LLM cố tình trả về trường `id` trong JSON, Jackson/Converter sẽ gán giá trị đó vào Entity. Khi gọi `repository.save()`, Hibernate có thể hiểu nhầm đây là một lệnh cập nhật (`UPDATE`) thay vì thêm mới (`INSERT`), dẫn đến lỗi hoặc ghi đè dữ liệu cũ.
3. **Audit Fields (Các trường kiểm toán):** Các trường như `createdAt`, `updatedAt` thường được kiểm soát tự động qua `@PrePersist` hoặc `@LastModifiedDate`. LLM không được phép ghi đè các trường này. Nếu map trực tiếp, LLM có thể tiêm dữ liệu rác vào đây.

### 2.2. Tính Phòng Thủ của Java Record DTO (Phương án 2)
Java Record (giới thiệu từ Java 14+) là công cụ lý tưởng cho lập trình phòng thủ nhờ vào:
1. **Bất biến tuyệt đối (Immutability):** Không thể thay đổi các giá trị sau khi Record được khởi tạo.
2. **Compact Constructor:** Cho phép kiểm chứng dữ liệu tập trung:
   ```java
   public record IncidentExtraction(String orderCode, String licensePlate, ...) {
       public IncidentExtraction {
           Objects.requireNonNull(orderCode, "Order code must not be null");
           if (!licensePlate.matches("^[0-9]{2}[A-Z]-[0-9]{4,5}$")) {
               throw new IllegalArgumentException("Invalid license plate format");
           }
       }
   }
   ```
   Nếu LLM trả về dữ liệu lỗi, ứng dụng sẽ chặn ngay tại pha parse DTO, bảo vệ tầng Database và Service khỏi dữ liệu ô uế.

---

## 3. Kết Luận
**Phương án 2 (Dùng Java Record DTO trung gian) là phương án tối ưu vượt trội.** Nó thiết lập một lá chắn phòng thủ vững chắc (Defensive Shield) ở biên giới của ứng dụng (nơi tiếp nhận kết quả từ AI), đảm bảo tính toàn vẹn của dữ liệu và tuân thủ chặt chẽ các đặc tả kỹ thuật của Hibernate/JPA.
