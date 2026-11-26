# ARES UI 1.0 — kiểm tra ngày 19/11/2026

## Chạy dự án

- Bản chính: http://localhost:5173/
- Bản copy: http://localhost:5174/
- Hai frontend Vue dùng chung API cổng 8080 và cơ sở dữ liệu `D:/CarShowroom/backend/data/modelshop`.
- Khi khởi động lại máy, chạy `D:/CarShowroom-copy/RUN_SHARED_PREVIEW.ps1`. Script không dừng tiến trình đang dùng cổng và ghi log vào `preview-logs`.

## Phạm vi cập nhật

UI 1.0: trang chủ, danh mục, chi tiết sản phẩm, ưu đãi, đấu giá, giỏ hàng, thanh toán, đăng nhập, đơn hàng tài khoản, hỗ trợ và phần thưởng. Dùng bố cục trắng, graphite, đỏ rượu theo ảnh tham chiếu; ảnh đuôi Porsche ở banner trái và nhận tin. Có chuyển cảnh, đổi ảnh biến thể, phản hồi số lượng/giá, menu danh mục và mở nội dung, hỗ trợ giảm chuyển động.

Trang chi tiết có gallery đồng bộ với biến thể, thông số mở sẵn, ảnh chi tiết, mua kèm, đánh giá và hỏi đáp. Đã xử lý gallery đè lên đánh giá và thông số lặp. Giữ handler mua hàng, giá, tồn kho và tính năng hiện có; không tạo số đánh giá, phiên đấu giá hay ưu đãi giả để lấp bố cục.

Có 34 ảnh mới bổ sung trong lượt hoàn thiện này (58 JPEG tổng cộng trong `public/images/catalog-v1`), được đưa vào cả hai dự án. Manifest ảnh nằm trong `docs/design/v1/polish`. Ảnh AI là ảnh minh họa; các mẫu mới chưa có thông số xác nhận giữ trạng thái chờ nhập kho.

Chỉnh ảnh tại `/admin/media-layout`: tải/chọn ảnh, vị trí X/Y, cover/contain, tỉ lệ và chiều cao cho các vị trí đã đăng ký. Thiết lập được lưu ở backend chung. Đã thử góc ảnh chính sản phẩm trên cả UI 1.0 và 2.0, cả hai cổng, rồi khôi phục thiết lập trước thử.

## Kết quả kiểm tra

- Build Vue thành công cho cả hai dự án.
- Backend chính: 16 bài kiểm thử qua; backend copy: 9 bài kiểm thử mục tiêu qua.
- Đối chiếu DB: 57 sản phẩm, 42 biến thể, 55 đơn, 6 người dùng; ID, giá, tồn kho, số đã bán không đổi so với bản sao lưu trước lượt hoàn thiện. Không phải khôi phục cờ sản phẩm sau lần khởi động cuối.
- Trình duyệt Chrome: 27 lượt trang ở 1440/768/390px, thêm 15 lượt trang có đăng nhập/giỏ hàng; không phát hiện tràn ngang trong phạm vi thử.
- Chọn màu, selector cố định, mũi tên gallery hoạt động ở cả hai UI và hai frontend. Chọn Cam giữ đúng biến thể và ảnh khi thêm giỏ/chuyển UI.
- Đăng nhập thật bằng tài khoản demo, hiện/ẩn mật khẩu, accordion đơn hàng, lưu để mua sau/khôi phục, FAQ hỗ trợ đã thử.
- Thanh toán: tăng/giảm số lượng và xóa dùng store giỏ hàng hiện có; chọn VNPAY đã thử. Không bấm đặt đơn, gửi phiếu hỗ trợ hay nhận thưởng trong QA.
- 10 trang chụp đầy đủ: không phát hiện lỗi JavaScript, HTTP 5xx hoặc ảnh hỏng trong lượt kiểm tra cuối.

Log chi tiết: `ares-pages-qa/report.json`, `protected-report.json`, `final-interactions.json`, `ares-polish-qa/report.json`. Ảnh chụp là trang web thật, không phải ảnh thiết kế.

## Thanh toán Sandbox

Đã tắt xác nhận thanh toán giả và chỉ nhận kết quả có chữ ký hợp lệ. Return URL hiển thị trạng thái; xác nhận thanh toán qua callback/IPN của cổng. Cấu hình hiện báo `vnpaySandbox=true`, `devSimulate=false`, `callbackReady=false`.

**Chưa thể xác nhận thanh toán xuyên suốt:** cần URL HTTPS công khai cho backend và cấu hình callback tại VNPAY. Người dùng đã chọn chuẩn bị cấu hình trước. Xem `docs/PAYMENT-SANDBOX.md` trong mỗi dự án. Không cần đổi dữ liệu đơn hàng để chuẩn bị bước này.

## Giới hạn

Thiết kế đã triển khai theo bố cục và hình ảnh tham chiếu, không cam kết trùng từng pixel trên mọi màn hình. Các khu vực dữ liệu rỗng/đã hết hạn thể hiện trạng thái thật. Kiểm tra trình duyệt không thay thế kiểm tra mọi nghiệp vụ hoặc giao dịch sandbox thực tế.
