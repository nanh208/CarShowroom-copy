# Kiểm tra và hoàn thiện desktop UI 1.0

Đã sửa bố cục tài khoản bị đẩy xuống/chồng lên menu; nội dung các tab nằm cạnh sidebar trên máy tính. Menu tài khoản có bộ icon nét mảnh theo mẫu.

Giỏ hàng UI 1.0 được dựng lại theo ảnh: checkbox chọn món, tổng tiền theo món chọn, đổi biến thể và ảnh tương ứng, lưu để mua sau, khôi phục, giỏ hàng đã lưu và khu tóm tắt đơn. Checkout chỉ nhận các món đã chọn; khi đặt thành công, các món chưa chọn và danh sách mua sau vẫn được giữ lại. API giỏ hàng đã lưu hiện có được sử dụng tiếp.

Đã chỉnh form hỗ trợ, đếm nội dung 1.000 ký tự, chọn danh mục, đính kèm ảnh đến 10MB (backend đã hỗ trợ), khôi phục bản nháp sau đăng nhập; bố cục phần thưởng, huy hiệu mở rộng, đánh giá có sắp xếp, khung hỏi đáp, bộ đếm và điều khiển đấu giá, chân trang theo từng loại trang. Phiên đấu giá đã kết thúc vẫn khóa đặt giá theo dữ liệu server.

Ảnh xe Slash, Countach và các vùng ảnh hỗ trợ/phần thưởng tái sử dụng pixel từ mẫu gốc qua viewport SVG. Các giá, tồn kho, điểm, đánh giá và trạng thái ưu đãi/đấu giá vẫn theo dữ liệu API; không sao chép các con số minh họa trong thiết kế thành giao dịch thực.

## Thanh toán

VNPAY có lựa chọn VNBANK, INTCARD, VNPAYQR hoặc chọn trên cổng; tham số được đưa vào chữ ký. MoMo sử dụng dịch vụ captureWallet và IPN hiện có. Hai frontend cùng dùng backend chính 8080.

Đã thêm mẫu cấu hình và script chạy sandbox, kiểm tra biến còn thiếu mà không in khóa. VietQR chuyển khoản trực tiếp mặc định tắt khi chưa cấu hình tài khoản của cửa hàng; QR qua VNPAY vẫn dùng được trong luồng sandbox.

Chưa xác minh giao dịch sandbox đầu-cuối trên tài khoản của người dùng: người dùng chưa có merchant và backend HTTPS công khai để nhận IPN. Xem PAYMENT-SANDBOX-SETUP.md để cấu hình. Không có nút tự đánh dấu thanh toán thành công.

## Bằng chứng kiểm tra

- Build cả hai frontend thành công; không có JavaScript đầu ra chứa byte NUL.
- 48 trường hợp desktop ở 1536/1920px trên cả hai dự án và hai giao diện: không ghi nhận lỗi JavaScript, ảnh hỏng hoặc tràn ngang trong lượt kiểm tra này. Ảnh lazy được tải trước khi chụp toàn trang.
- 36 trường hợp trang chi tiết, bộ sưu tập, hỗ trợ và phiếu đóng gói/nhãn giao hàng: qua kiểm tra.
- 14 kiểm tra thao tác cuối: bản nháp hỗ trợ, sắp xếp đánh giá, mở khung hỏi đáp, huy hiệu, đổi biến thể trong giỏ, API tạo URL VNPAY cho bốn lựa chọn và từ chối lựa chọn không hỗ trợ: qua kiểm tra.
- 6 kiểm tra giỏ hàng/chọn kênh thanh toán trong lượt desktop: qua kiểm tra. Kiểm tra store giỏ của cả hai frontend xác nhận không mất món chưa chọn và mục mua sau khi hoàn tất checkout.
- 32 màn hình hồi quy trên 390px: phát hiện hóa đơn copy UI 2.0 tràn 11px; đã bọc bảng cuộn ngang, build lại và mở lại hóa đơn ở cả hai UI: tràn trang 0px.
- 10 kiểm thử backend về chữ ký kênh thanh toán, IPN VNPAY/MoMo, webhook ngân hàng và tắt chuyển khoản thật: 0 lỗi, dùng H2 in-memory.

Các lượt kiểm thử không gửi đơn hàng, đánh giá, câu hỏi, phiếu hỗ trợ, đặt giá, nhận thưởng, in hóa đơn hoặc thực hiện thanh toán thật. Việc kiểm tra URL VNPAY dùng đơn chưa trả tiền đã tồn tại, chỉ tạo URL và không mở cổng thanh toán.

Đây là kiểm tra giao diện và các thao tác nêu trên, không phải cam kết mọi tổ hợp nghiệp vụ đều đã được thử.

## Tệp kiểm tra

- `output/ares-full-ui-audit/verification-summary.json`
- `output/ares-full-ui-audit/desktop-reference/report.json` và ảnh chụp
- `output/ares-full-ui-audit/final-interactions.json`
- `output/ares-full-ui-audit/details/report.json`
- `output/ares-full-ui-audit/mobile-regression/report.json`
- `output/ares-full-ui-audit/invoice-recheck.json`
- `output/ares-full-ui-audit/compare-desktop.html`

## Bổ sung sao đánh giá và bộ đếm Flash sale

UI 1.0 luôn hiện điểm trung bình, năm sao và năm thanh phân bố kể cả sản phẩm chưa có đánh giá. Giá trị 0 được hiển thị là 0.0/5 với sao rỗng; dữ liệu đánh giá không thay đổi. Sao ở thông tin đầu trang và thẻ sản phẩm cũng hiển thị nhất quán.

Trang chủ và trang ưu đãi luôn hiện ba ô Giờ / Phút / Giây. Đồng hồ dùng mốc lịch sale từ API theo múi giờ Việt Nam, đếm tới thời điểm bắt đầu hoặc kết thúc phù hợp; khi không có lịch, hiển thị 00:00:00 cùng thông báo rõ ràng. Không tự tạo phiên sale hoặc giảm giá trong cơ sở dữ liệu.

Cả hai frontend build thành công. Kiểm tra lịch đang chạy, sắp bắt đầu, hết hạn và không có lịch bằng hàm thời gian xác định; 14 kiểm tra trình duyệt đã qua trên hai dự án, gồm sản phẩm 108 chưa có đánh giá, sản phẩm 22 có đánh giá thật và UI 2.0 không bị thay đổi. Các lịch sale chạy thử chỉ được chèn trong phản hồi GET của phiên trình duyệt kiểm thử riêng.

Bằng chứng: output/ares-full-ui-audit/rating-timer/report.json và các ảnh chụp cùng thư mục.
