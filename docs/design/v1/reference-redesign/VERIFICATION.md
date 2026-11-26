# UI 1.0 — thiết kế lại theo ảnh tham chiếu

Đã áp dụng vào frontend Vue của D:/CarShowroom và D:/CarShowroom-copy.

- Thay hệ thống chữ của UI 1.0 bằng kiểu sans gọn tương ứng ảnh mẫu; headline banner dùng serif.
- Thu gọn trang chủ: banner ba khung, danh mục, thanh quyền lợi, ưu đãi ngang, ba combo, ba hàng sản phẩm song song, đánh giá và footer sáu cột.
- Thẻ sản phẩm UI 1.0 có tên, sao/số đánh giá thật, giá và nút giỏ hàng dạng biểu tượng; giữ hàm thêm giỏ hiện có. Trang phục vẫn truy cập được qua khối mở rộng trên trang chủ và danh mục.
- Trang chi tiết có ảnh studio mới, thanh 360/video/yêu thích/so sánh/chia sẻ dưới gallery, nút phóng to, cụm mua hàng rõ ràng, quyền lợi bốn cột, thông số và ảnh nổi bật, biểu đồ đánh giá dựa trên dữ liệu thực.
- Bổ sung form nhận tin ở cột cuối footer bằng cùng API newsletter hiện có.
- Đã xử lý giá combo bị cắt, biểu tượng giỏ hàng bị cắt, độ tương phản nút Mua ngay và grid sản phẩm liên quan bị xuống dòng ở desktop.
- Giữ logic thương mại, thanh toán, tồn kho, ID và cơ sở dữ liệu. Thay đổi proxy xem trước sang địa chỉ IPv4 cụ thể để giảm lỗi kết nối localhost; không đổi API nghiệp vụ.

## Kiểm tra

- Build cả hai Vue frontend thành công.
- 15 lượt trang thiết kế ở 1024/1440/390px: không ghi nhận lỗi JavaScript, HTTP 5xx, ảnh hỏng hay tràn ngang trong lượt cuối.
- Kiểm tra thêm 15 lượt trang có đăng nhập ở 1440/768/390px: tài khoản, phần thưởng, hỗ trợ, thanh toán, đấu giá; không tràn ngang trong lượt thử.
- Đăng nhập, hiện/ẩn mật khẩu, mở đơn hàng, lưu để mua sau/khôi phục, FAQ và chọn VNPAY đã thử; không tạo đơn hay thực hiện giao dịch.
- Hai dự án, cả UI 1.0 và 2.0: thử chọn Cam và thêm giỏ đúng biến thể, ảnh và dữ liệu.
- Ảnh chụp và JSON trong output/ares-reference-qa; các trang có đăng nhập trong output/ares-pages-qa. Trang đối chiếu: output/ares-reference-qa/compare.html.

Lỗi quyền kết nối của môi trường tự động từng làm lượt đầu không tải đầy đủ. Đã khởi động lại máy chủ và chạy lại thành công bằng Chromium đi kèm Playwright, đồng thời quan sát trang trong Chrome thật qua Computer Use. Không coi lượt trang trắng ban đầu là kết quả đạt.

## Ảnh mới

Tạo bằng công cụ image_gen tích hợp, sau đó chuyển sang JPEG để phục vụ trong dự án:

- frontend/public/images/catalog-v1/hero-reference-v1.jpg
- frontend/public/images/catalog-v1/slash-reference-v1.jpg

Prompt và nguồn ảnh lưu tại docs/design/v1/reference-redesign/image-prompts.json của mỗi dự án. Ảnh mới chỉ thay phần trình bày UI 1.0, không ghi đè ảnh tải lên thủ công.

## Giới hạn thực tế

Bám bố cục và hình ảnh tham chiếu; không tuyên bố trùng từng pixel. Số đánh giá, ngày giao, phiên đấu giá và ưu đãi phản ánh dữ liệu đang có nên có thể khác số minh họa trong ảnh mẫu. VNPAY Sandbox vẫn cần URL HTTPS công khai để xác nhận thanh toán xuyên suốt như đã thống nhất trước đó.
