"""Generate the standalone CarShowroom reference from the current working tree."""

import json
import re
from collections import Counter
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
FRONT = ROOT / "frontend/src"
JAVA = ROOT / "backend/src/main/java/com/ares/shop"


def relative(path):
    return path.relative_to(ROOT).as_posix()


def read(path):
    return path.read_text(encoding="utf-8-sig")


NOTES = """Home|Trang chủ|Mở trang chủ để xem banner, danh mục, flash sale, combo và đề xuất; bố cục phụ thuộc theme, dịp lễ và cấu hình admin.
About|Giới thiệu|Đọc thông tin cửa hàng và các liên kết điều hướng.
Products|Danh mục và tìm kiếm|Nhập từ khóa hoặc lọc theo danh mục, hãng, giá, tỉ lệ và tồn kho; API trả danh sách phân trang.
ProductDetail|Chi tiết sản phẩm|Chọn biến thể, xem ảnh, phụ kiện phù hợp, lịch sử giá, đánh giá và hỏi đáp; thêm vào giỏ hoặc mua ngay.
Auctions|Danh sách đấu giá|Duyệt phiên theo trạng thái rồi mở phiên để xem giá, thời gian và lịch sử.
AuctionDetail|Đặt giá và tự động đấu giá|Đăng nhập, đặt giá hoặc cài mức trần tự động; dịch vụ đấu giá kiểm tra phiên, ghi lượt và xử lý kết thúc.
Promotions|Ưu đãi|Xem khuyến mãi, mã giảm và flash sale; việc áp dụng thực tế được kiểm tra khi đặt hàng.
Support|Trung tâm hỗ trợ|Chọn kênh hỗ trợ, tạo phiếu hoặc tra cứu thông tin dịch vụ và bảo hành theo các mục trên trang.
TicketDetail|Chi tiết phiếu hỗ trợ|Mở mã phiếu thuộc tài khoản để đọc và trao đổi với nhân viên.
PayMock|Thanh toán theo mã đơn|Mở từ đơn để chọn kênh, lấy QR hoặc chuyển sang cổng thanh toán; trạng thái lấy từ backend.
Invoice|Hóa đơn khách hàng|Mở hóa đơn theo mã đơn và dùng chức năng in của trình duyệt.
Wishlist|Yêu thích|Lưu mẫu để xem lại; danh sách dùng store tùy chọn và có luồng chia sẻ riêng.
SharedWishlist|Danh sách yêu thích chia sẻ|Mở đường dẫn người khác đã chia sẻ để xem danh sách.
Compare|So sánh mẫu xe|Chọn mẫu từ danh mục hoặc chi tiết rồi mở bảng đối chiếu.
Faq|Câu hỏi thường gặp|Mở câu hỏi theo nhóm; nội dung dùng dữ liệu hướng dẫn trong frontend.
Cart|Giỏ hàng|Đổi số lượng, xóa hoặc lưu mua sau; đi tới checkout để tính giá cuối.
Checkout|Đặt hàng|Chọn địa chỉ, giao hàng, mã giảm và cách trả tiền; gửi yêu cầu tạo đơn rồi chuyển tới trang phù hợp.
Track|Tra cứu đơn|Nhập mã đơn và thông tin xác minh mà biểu mẫu yêu cầu để xem tiến độ.
GiftCards|Thẻ quà tặng|Chọn cấu hình thẻ; các lựa chọn thanh toán phụ thuộc kênh được bật.
Bundles|Combo|Duyệt các gói, cấu hình khi được hỗ trợ và thêm gói vào giỏ.
Collections|Bộ sưu tập|Duyệt các bộ theo chủ đề rồi mở trang bộ.
CollectionDetail|Chi tiết bộ sưu tập|Đọc nội dung bộ và duyệt các mẫu thuộc bộ theo slug.
Upcoming|Sắp ra mắt và đặt trước|Xem mẫu sắp về và thao tác đặt trước hoặc nhận thông tin khi giao diện cho phép.
ScaleFinder|Tìm tỉ lệ phù hợp|Chọn nhu cầu và điều kiện trưng bày để lọc mẫu phù hợp.
ShelfStudio|Thiết kế kệ trưng bày|Cấu hình kệ và bố trí các mẫu để xem trước cách trưng bày.
Garage|Garage cá nhân|Đăng nhập để quản lý mô hình, trình bày bộ sưu tập và thiết lập chia sẻ.
PublicGarage|Garage công khai|Mở slug được chia sẻ để xem bộ sưu tập công khai.
TradeMarket|Sàn giao lưu và ký gửi|Duyệt tin, gửi tin hoặc đề nghị giao dịch theo quyền; admin kiểm duyệt và cập nhật trạng thái.
RcBuilder|Lắp ráp RC tùy biến|Chọn linh kiện, kiểm tra tương thích, lưu cấu hình hoặc mở cấu hình chia sẻ.
Journal|Báo ARES|Rút lá Át để mở bài nổi bật; tìm và lọc theo chuyên mục hoặc số; rút bài ngẫu nhiên và lưu bài trong trình duyệt.
JournalDetail|Đọc bài báo|Đọc theo slug, lưu hoặc thích bài, lật sang bài khác; đăng nhập để bình luận.
Workshop|Xưởng RC|Chọn dịch vụ và gửi lịch hẹn; biên tập viên vận hành cập nhật báo giá và tiến độ qua admin.
Certificate|Chứng nhận điện tử|Mở mã chứng nhận để tra cứu hồ sơ liên quan.
CommunityHub|Nhiệm vụ và bảng xếp hạng|Xem thành tích và các nhiệm vụ; đăng nhập để nhận quyền lợi nếu đủ điều kiện.
Rewards|Điểm thưởng và thành viên|Đăng nhập để xem hạng, điểm và các lựa chọn đổi thưởng.
Notifications|Thông báo|Đọc thông báo của tài khoản và đánh dấu đã đọc.
OrderDetail|Chi tiết đơn|Xem trạng thái và timeline; hủy, thanh toán, đổi trả hoặc lấy hóa đơn khi điều kiện đơn cho phép.
Login|Đăng nhập|Dùng tài khoản dự án hoặc chọn OAuth nếu đã cấu hình.
Register|Đăng ký|Điền thông tin tài khoản để gửi yêu cầu đăng ký.
ForgotPassword|Quên mật khẩu|Yêu cầu mã khôi phục, xác minh rồi đặt mật khẩu mới; kênh gửi phụ thuộc cấu hình.
OAuthCallback|Callback OAuth|Nhận ticket do backend cấp và đổi lấy phiên đăng nhập; hoàn thiện thông tin nếu được yêu cầu.
Account|Hồ sơ và sổ địa chỉ|Quản lý thông tin, địa chỉ và xem các hoạt động tài khoản.
NotFound|Trang không tìm thấy|Xử lý URL không khớp route.
AdminLayout|Khung quản trị|Mở /admin bằng tài khoản STAFF hoặc ADMIN; thanh điều hướng dựa trên quyền được cấp.
Dashboard|Tổng quan điều hành|Xem các chỉ số, đơn cần xử lý và cảnh báo theo dữ liệu quản trị.
AdminProducts|Quản lý sản phẩm|Tạo, sửa và quản lý biến thể, ảnh, giá và tồn kho theo biểu mẫu.
AdminMedia|Thư viện ảnh|Tải lên, chọn và quản lý tệp ảnh.
AdminPos|Bán tại quầy|Chọn hàng, khách và phương thức nhận tiền để lập giao dịch POS.
AdminSalesChannels|Kênh bán On/Off|Xem số liệu theo kênh và thời gian.
AdminOrders|Danh sách đơn|Lọc đơn, mở chi tiết và xử lý theo quyền vận hành.
AdminOrderDetail|Điều phối đơn|Cập nhật trạng thái, thu tiền, vận chuyển và tác vụ chi tiết.
AdminCustomers|Khách hàng|Xem hồ sơ, lịch sử và các thao tác được cấp theo tài khoản.
AdminPromotions|Voucher|Tạo hoặc sửa điều kiện, hạn và mức giảm.
AdminAuctions|Quản lý đấu giá|Tạo phiên, xem lượt đặt, hủy hoặc đóng theo trạng thái.
AdminInventory|Tồn kho|Quản lý nhập xuất và kiểm tra lịch sử biến động.
AdminReturns|Đổi trả và hoàn tiền|Mở yêu cầu, kiểm tra bằng chứng và cập nhật kết quả xử lý.
AdminFlash|Flash sale|Đặt lịch, giá và phạm vi flash sale.
AdminBanners|Banner|Quản lý nội dung, ảnh và lịch hiển thị.
AdminCatalog|Danh mục và hãng|Quản lý nhóm, danh mục và thương hiệu phục vụ lọc hàng.
AdminQuestions|Kiểm duyệt hỏi đáp|Mở và xử lý câu hỏi sản phẩm.
AdminTickets|Phiếu hỗ trợ|Đọc, phản hồi và cập nhật tiến độ phiếu.
AdminReports|Xuất CSV|Chọn báo cáo và tải bản xuất bằng quyền ADMIN.
AdminReviews|Kiểm duyệt đánh giá|Duyệt hoặc xử lý nội dung đánh giá sản phẩm.
AdminChat|Live chat|Mở hội thoại, gửi phản hồi và đính kèm.
AdminAudit|Nhật ký thao tác|Tra lịch sử thao tác quản trị bằng tài khoản ADMIN.
AdminPurchasing|Nhập hàng và gợi ý|Xem gợi ý tồn và quản lý chứng từ đặt nhập.
AdminSegments|Phân nhóm khách|Xây dựng hoặc xem phân khúc phục vụ vận hành.
AdminCarts|Giỏ bị bỏ quên|Xem giỏ hàng đã đồng bộ và dữ liệu phục vụ theo dõi.
AdminBundles|Combo và thẻ quà|Cấu hình gói bán và các mục liên quan thẻ quà.
AdminHomeLayout|Bố cục trang chủ|Bật tắt hoặc sắp thứ tự các khối được hỗ trợ.
AdminMediaLayout|Ảnh giao diện|Chọn ảnh thay thế và quản lý vị trí ảnh trong bố cục.
AdminAnalytics|Phân tích doanh số|Xem tổng hợp và phân rã doanh số theo nhóm.
AdminEmails|Hộp thư đi|Theo dõi thư và trạng thái xử lý.
AdminChatbot|Quản trị chatbot|Chỉnh cài đặt hỗ trợ tự động và các dữ liệu mà giao diện cung cấp.
AdminPreorders|Quản lý đặt trước|Xem đăng ký và cập nhật tình trạng xử lý.
AdminCollections|Quản lý bộ sưu tập|Tạo bộ chủ đề, đặt nội dung và chọn mẫu trưng bày.
AdminTrade|Duyệt giao lưu và ký gửi|Xem tin, kiểm duyệt và cập nhật thông tin xác nhận.
AdminJournal|Biên tập Báo ARES|Viết, xem trước, tải ảnh, lưu nháp, gán số và xuất bản; bài nháp đi qua API quản trị.
AdminWorkshop|Điều phối xưởng RC|Xem lịch, cập nhật kỹ thuật viên, báo giá và trạng thái.
AdminIntelligence|Dự báo và rủi ro COD|Xem phân tích dự báo và xử lý các hồ sơ rủi ro mà hệ thống ghi nhận.
AdminStaff|Quản lý nhân viên|Quản lý hồ sơ nhân viên bằng quyền ADMIN.
AdminStaffDebts|Công nợ nhân viên|Xem các khoản công nợ và cập nhật nghiệp vụ theo quyền.
AdminWarehouses|Danh sách kho|Quản lý các kho và cấu hình dùng trong luồng tồn kho.
AdminBroadcast|Gửi thông báo|Soạn nội dung, chọn đối tượng và gửi qua chức năng quản trị.
AdminJobs|Tác vụ nền|Theo dõi và thao tác tác vụ được hỗ trợ bằng quyền ADMIN.
AdminAppearance|Chủ đề và hiệu ứng|Cấu hình giao diện, chế độ ngày lễ và các hiệu ứng toàn site.
AdminPermissions|Quyền nhân viên|ADMIN chọn các nhóm chức năng STAFF được phép dùng và lưu ma trận.
PackingSlips|In phiếu đóng gói|Mở từ khu quản lý đơn theo danh sách đơn được chọn và in.
ShippingLabels|In nhãn vận chuyển|Mở trang in từ khu quản lý đơn để tạo nhãn theo dữ liệu đơn.
"""
notes = {key: (title, description) for key, title, description in (
    line.split("|") for line in NOTES.strip().splitlines()
)}


def parse_routes():
    routes = []
    pattern = r"path:\s*'([^']*)',\s*component:\s*\(\) => import\('\./([^']+)'\)(.*)"
    for line in read(FRONT / "router.js").splitlines():
        match = re.search(pattern, line)
        if not match:
            continue
        route, entry, meta = match.groups()
        file = FRONT / entry
        role = "Quản trị" if "/admin/" in "/" + entry else "Khách hàng"
        if role == "Quản trị" and not route.startswith("/"):
            route = "/admin" + ("/" + route if route else "")
        access = "ADMIN" if "adminOnly" in meta else (
            "ADMIN / STAFF có quyền" if role == "Quản trị" else (
                "Đăng nhập" if "auth: true" in meta else "Route công khai"))
        title, description = notes[file.stem]
        routes.append((route, file, role, access, title, description))
    return routes


def model_endpoints():
    endpoints = []
    for file in sorted((JAVA / "web").glob("*.java")):
        source = read(file)
        prefix_match = re.search(r'@RequestMapping\(\s*"([^"]+)"\s*\)\s*public\s+class', source)
        prefix = prefix_match[1] if prefix_match else ""
        lines = source.splitlines()
        for line, value in enumerate(lines, 1):
            match = re.search(r'@(Get|Post|Put|Patch|Delete|Request)Mapping\s*(?:\((.*)\))?', value)
            if not match:
                continue
            verb, arguments = match.groups()
            if verb == "Request" and not arguments:
                continue
            arguments = arguments or ""
            found = re.search(r'\bmethod\s*=\s*RequestMethod\.(\w+)', arguments)
            for path in re.findall(r'"([^"]*)"', arguments) or [""]:
                if path and not path.startswith("/"):
                    continue
                endpoint = prefix + path
                if not endpoint.startswith("/api"):
                    continue
                if verb == "Request" and endpoint == prefix:
                    continue
                following = "\n".join(lines[line:line + 14])
                handler = re.search(r"\bpublic\s+[\w.,<>?\[\] ]+?\s+(\w+)\s*\(", following)
                endpoints.append((found[1] if found else (verb.upper() if verb != "Request" else "ANY"),
                                  endpoint, relative(file), line, handler[1] if handler else ""))
    return endpoints


def api_refs(source):
    return sorted(set(re.findall(r"""\bapi\.(?:get|post|put|patch|delete)\s*\(\s*['"`](/[^'"`\n]+)['"`]""", source)))


def route_detail(file, endpoints):
    source = read(file)
    dependencies = []
    for raw in re.findall(r"""from\s+['"]([.][^'"]+)['"]""", source):
        path = (file.parent / raw).resolve()
        for candidate in (path, path.with_suffix(".js")):
            if candidate.is_file():
                dependencies.append(candidate)
                break
    refs = sorted({*api_refs(source), *(ref for f in dependencies for ref in api_refs(read(f)))})
    controllers = set()
    for ref in refs:
        path = "/api" + re.sub(r"\$\{[^}]+\}", "{id}", ref.split("?")[0]).rstrip("/")
        pattern = re.sub(r"\\\{[^}]+\\\}", r"[^/]+", re.escape(path))
        for _, endpoint, controller, _, _ in endpoints:
            normalized = re.sub(r"\{[^}]+\}", "{id}", endpoint)
            if normalized == path or re.fullmatch(pattern, normalized) or (len(path.split("/")) >= 4 and normalized.startswith(path + "/")):
                controllers.add(controller)
    return refs, sorted({relative(p) for p in dependencies} | controllers)


routes = parse_routes()
endpoints = model_endpoints()
rows = []
for route, file, group, access, title, description in routes:
    apis, links = route_detail(file, endpoints)
    rows.append(dict(group=group, title=title, route=route, access=access, description=description,
                     file=relative(file), apis=apis, links=links))
for verb, route, file, line, handler in endpoints:
    rows.append(dict(group="API", title=verb + " " + route, route=route, file=file, line=line,
                     description=(f"Hàm {handler}(). " if handler else "") +
                     "Quyền và nghiệp vụ được kiểm tra trong cấu hình bảo mật hoặc trong handler.",
                     links=[], apis=[]))
for match in re.finditer(r"path:\s*'([^']+)',\s*redirect:\s*'([^']+)'", read(FRONT / "router.js")):
    rows.append(dict(group="Khách hàng", title="Đường dẫn chuyển hướng", route=match[1],
                     file="frontend/src/router.js", description=f"Vue Router chuyển sang {match[2]}.",
                     links=[], apis=[]))
for folder, label in [
    (FRONT / "components", "Thành phần giao diện"), (FRONT / "stores", "Kho trạng thái"),
    (FRONT / "composables", "Logic dùng chung Vue"),
    (JAVA / "service", "Dịch vụ backend"), (JAVA / "model", "Mô hình dữ liệu"),
    (JAVA / "repo", "Truy cập dữ liệu"), (JAVA / "config", "Cấu hình backend"),
    (JAVA / "security", "Xác thực và phân quyền"), (JAVA / "web", "Controller và xử lý HTTP"),
    (ROOT / "backend/src/test", "Kiểm thử backend"), (ROOT / "database", "Tài liệu và SQL"),
    (ROOT / "scripts", "Vận hành"), (ROOT / "frontend/src", "Khởi tạo và tiện ích frontend"),
    (ROOT / "backend/src/main/resources", "Cấu hình ứng dụng"),
]:
    files = folder.glob("*") if folder == FRONT else folder.rglob("*")
    for file in sorted(files):
        if file.is_file() and file.suffix in {".js", ".vue", ".css", ".java", ".sql", ".xml", ".md", ".ps1", ".properties", ".py"}:
            source = read(file) if file.suffix in {".js", ".vue", ".java"} else ""
            refs = api_refs(source)
            symbols = sorted(set(re.findall(r"\bpublic\s+[\w.,<>?\[\] ]+?\s+(\w+)\s*\(", source)))
            symbols += sorted(set(re.findall(r"""@(?:click|submit)(?:\.\w+)*="(\w+)\s*\(""", source)))
            rows.append(dict(group=label, title=file.stem, route="", file=relative(file),
                             description="Các điểm vào trong tệp gồm " + ", ".join(symbols) + "." if symbols else label,
                             links=[], apis=refs))
for name in ["README.md", "RUN_ALL.bat", "RUN_BACKEND.bat", "RUN_FRONTEND.bat",
             "frontend/package.json", "frontend/vite.config.js", "backend/pom.xml",
             "docs/PAYMENT-SANDBOX.md", "docs/PAYMENT-SANDBOX-SETUP.md", "docs/SOCIAL-LOGIN-AND-EMAIL.md"]:
    rows.append(dict(group="Vận hành", title=Path(name).name, route="", file=name,
                     description="Tệp khởi động, cấu hình hoặc hướng dẫn trong repo.", links=[], apis=[]))

flows = [
    ["Kiến trúc tổng thể", ["Vue Router · giao diện", "Axios · Vite proxy", "Spring Security · JWT", "Controller → Service → Repository", "SQL Server · JPA"],
     "Vite chạy cổng 5173, chuyển /api và /uploads sang Spring Boot cổng 8080. Java 21 và cấu hình thực tế trong application.properties. Ảnh tĩnh nằm trong frontend/public.",
     ["frontend/src/router.js", "frontend/src/api.js", "frontend/vite.config.js", "backend/src/main/resources/application.properties", relative(JAVA / "security/SecurityConfig.java")]],
    ["Mua hàng và sau mua", ["Danh mục → chọn mẫu/biến thể", "Giỏ → địa chỉ, phí giao, voucher", "Backend kiểm tra và tạo đơn", "COD hoặc thanh toán trực tuyến", "Điều phối → nhận hàng → hỗ trợ"],
     "Giỏ và checkout là hai bước khác nhau. Backend áp dụng nghiệp vụ tạo đơn và tồn kho. Sau mua có chi tiết đơn, hủy hoặc đổi trả theo điều kiện, in hóa đơn và tra cứu.",
     ["frontend/src/stores/cart.js", "frontend/src/views/Checkout.vue", relative(JAVA / "service/OrderService.java"), "frontend/src/views/OrderDetail.vue"]],
    ["Tiền về và đối soát", ["Đơn và mã thanh toán", "VietQR / cổng đang bật", "Callback, IPN hoặc webhook", "Kiểm tra xác thực và giao dịch", "Cập nhật trạng thái đơn"],
     "VietQR, SePay, payOS, Casso, VNPay, MoMo và các kênh sandbox ZaloPay/OnePay có mã tích hợp. Sự hiện diện trong mã nguồn không chứng minh nhà cung cấp đang bật. Một lượt chuyển hướng về website không tự xác nhận tiền đã vào.",
     [relative(JAVA / "web/PaymentController.java"), relative(JAVA / "service/payment/PaymentConfirmationService.java"), "docs/PAYMENT-SANDBOX.md"]],
    ["Đấu giá", ["Admin tạo phiên", "Khách mở phiên", "Đặt giá hoặc đặt trần", "Dịch vụ xử lý giá và lịch", "Kết thúc phiên → xử lý người thắng"],
     "Màn chi tiết tách lượt đặt thủ công và tự động. Xem dịch vụ đấu giá và tác vụ nền để tra các điều kiện chấp nhận hoặc kết thúc phiên.",
     ["frontend/src/views/AuctionDetail.vue", relative(JAVA / "web/AuctionController.java"), relative(JAVA / "service/AuctionService.java")]],
    ["Biên tập Báo ARES", ["Admin viết và tải bìa", "Lưu nháp · xem trước", "Gán số và xuất bản", "API công khai → lá Át / kho số", "Đọc · bình luận · đánh dấu"],
     "Bài nháp dùng API quản trị; API độc giả lọc bài đã xuất bản. Dấu trang nằm trong localStorage; bài, số và bình luận nằm ở backend.",
     ["frontend/src/views/admin/AdminJournal.vue", "frontend/src/views/Journal.vue", "frontend/src/views/JournalDetail.vue", "frontend/src/journal.js", "frontend/src/journal.css", relative(JAVA / "web/JournalController.java")]],
    ["Tài khoản và quyền", ["Đăng nhập / OAuth", "JWT", "Router kiểm tra quyền trang", "SecurityConfig kiểm tra yêu cầu", "Ma trận STAFF và quyền nghiệp vụ"],
     "Admin có các mục riêng. STAFF chỉ dùng được nhóm đã được cấp theo cấu hình. OAuth và kênh gửi email cần được cấu hình trước.",
     ["frontend/src/stores/auth.js", relative(JAVA / "web/AuthController.java"), relative(JAVA / "service/OAuthService.java"), relative(JAVA / "config/StaffPermissionInterceptor.java")]],
    ["Vận hành cửa hàng", ["Tạo danh mục, sản phẩm và kho", "Nhập hàng / tồn", "Bán online hoặc POS", "Xử lý đơn và vận chuyển", "Báo cáo, hoàn trả và chăm sóc"],
     "Admin và STAFF được cấp quyền có thể vận hành các nhóm độc lập. POS, tồn kho, mua hàng, vận chuyển, báo cáo và khách hàng đều có đường vào riêng trong bảng.",
     ["frontend/src/views/admin/AdminLayout.vue", relative(JAVA / "web/PosController.java"), relative(JAVA / "web/OpsController.java"), relative(JAVA / "service/CarrierShippingService.java")]],
    ["Cộng đồng và dịch vụ RC", ["Garage / cấu hình RC", "Chia sẻ hoặc đăng tin", "Duyệt tin / xưởng nhận hẹn", "Theo dõi trạng thái", "Chứng nhận, nhiệm vụ, điểm"],
     "Các nhánh Garage, Trade, Workshop và Community dùng controller riêng; không phải bước bắt buộc của quy trình mua hàng.",
     [relative(JAVA / "web/GarageController.java"), relative(JAVA / "web/TradeController.java"), relative(JAVA / "web/WorkshopController.java"), relative(JAVA / "web/CommunityController.java")]],
]

template = r"""<!doctype html>
<html lang="vi">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Bản đồ dự án CarShowroom · ARES</title>
<style>
:root{color-scheme:light;--ink:#182632;--muted:#495d67;--line:#dce3e2;--paper:#f1f5f2;--card:white;--green:#146659;--dark:#102c32;--mint:#c4e9d5;font:16px/1.55 "Segoe UI",Arial,sans-serif}
*{box-sizing:border-box}body{margin:0;background:var(--paper);color:var(--ink)}a{color:var(--green)}h1,h2,h3,p{margin:0}h1,h2{line-height:1.08;letter-spacing:-.04em}h1{font-size:clamp(43px,7vw,88px)}h2{font-size:clamp(28px,4vw,44px)}h3{font-size:19px}p+p{margin-top:.55em}.wrap{max-width:1320px;margin:auto;padding-inline:clamp(16px,4vw,52px)}
header{background:var(--dark);color:white;padding:40px 0 42px;border-bottom:5px solid var(--mint)}header p{color:#d1e5e4;max-width:70ch;margin-top:10px}.mast{font-weight:700;letter-spacing:.12em;color:var(--mint);font-size:13px;margin-bottom:30px}.hero-grid{display:grid;grid-template-columns:1.45fr 1fr;align-items:end;gap:30px}.stats{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px}.stat{border-top:1px solid #8db1ae;padding:8px 0;font-size:14px;color:#d1e5e4}.stat strong{display:block;color:white;font-size:31px;line-height:1.25}
nav{background:#fff;border-bottom:1px solid var(--line)}nav .wrap{display:flex;flex-wrap:wrap;gap:8px 24px;padding-block:10px}nav a{font-weight:680;text-decoration:none}main>section{padding-block:30px;border-bottom:1px solid var(--line)}.lede{margin:9px 0 16px;color:var(--muted)}.run{display:grid;grid-template-columns:1fr 1fr;gap:12px}.panel{background:var(--card);padding:16px;border:1px solid var(--line);border-radius:12px;min-width:0}.panel p{margin-top:8px}.panel pre{padding:10px;border-radius:6px;overflow:auto;background:#eaf1ed;color:#163529;line-height:1.45;font-size:13px}
.tabs,.toolbar{display:flex;flex-wrap:wrap;gap:8px;margin:14px 0}.tabs button,button,select,input{font:inherit}.tabs button,button,select{padding:6px 12px;border:1px solid #a8bfb8;border-radius:6px;background:white;color:var(--ink)}button{cursor:pointer}button:hover{border-color:var(--green)}button[aria-pressed=true]{background:var(--green);border-color:var(--green);color:white}input{border:1px solid #a8bfb8;border-radius:6px;padding:8px 12px;min-width:0;flex:1 1 270px}input:focus-visible,button:focus-visible,summary:focus-visible,select:focus-visible,a:focus-visible{outline:3px solid #399b8b;outline-offset:3px}
.chain{display:flex;gap:7px;align-items:stretch;margin:16px 0 10px;list-style:none;padding:0}.chain li{display:flex;align-items:center;gap:7px;flex:1;min-width:0;font-size:14px}.chain li span:first-child{display:grid;align-items:center;background:#e0f0e7;border:1px solid #c3ddcf;border-radius:8px;padding:12px;min-height:67px;flex:1;font-weight:650}.chain .arrow{color:var(--green);font-weight:bold}.files{display:flex;flex-wrap:wrap;gap:4px 12px;margin:7px 0}.files a,code{font:13px/1.5 Consolas,monospace;overflow-wrap:anywhere}.table-scroll{overflow:auto;border:1px solid var(--line);border-radius:9px;background:white}table{border-collapse:collapse;width:100%;text-align:left}th,td{padding:10px 14px;vertical-align:top;border-bottom:1px solid var(--line)}th{background:#e4efea;color:#214139;font-size:14px}td:first-child{width:28%}td:last-child{width:30%}td p{font-size:14px;color:var(--muted)}tr:last-child td{border-bottom:0}.row-title{font-weight:700;display:block}.tag{font-size:12px;color:var(--green);display:block}.file-primary{font:13px/1.4 Consolas,monospace;overflow-wrap:anywhere}details{margin-top:6px}summary{cursor:pointer;color:var(--green);font-size:14px}details .files{display:grid}#list-status{color:var(--muted);margin-bottom:8px}#pager{display:flex;gap:10px;align-items:center;margin-top:10px}button:disabled{opacity:.52;cursor:default}.flow-note{color:var(--muted)}.scope{padding:18px 0 28px;color:var(--muted)}
@media(max-width:760px){.hero-grid,.run{grid-template-columns:1fr}.chain{display:grid}.chain li{display:grid;grid-template-columns:1fr 20px}.chain li span:first-child{min-height:0}.chain .arrow{transform:rotate(90deg)}th,td{min-width:150px}.paper{overflow-wrap:anywhere}}
@media print{.toolbar,.tabs,#pager{display:none}header{background:white;color:var(--ink)}header p,.stat,.stat strong,.mast{color:var(--ink)}}
</style>
</head>
<body>
<header><div class="wrap"><div class="mast">ARES CARSHOWROOM / TÀI LIỆU DỰ ÁN</div><div class="hero-grid">
<div><h1>Bản đồ dự án</h1><p>Từ màn hình người dùng đến API, dữ liệu và tệp nguồn. Mở từng luồng để xem các bước và điểm vào trong mã.</p></div>
<div class="stats" id="stats"></div></div></div></header>
<nav aria-label="Mục lục"><div class="wrap"><a href="#chay">Khởi chạy</a><a href="#luong">Sơ đồ luồng</a><a href="#tinh-nang">Danh mục tra cứu</a></div></nav>
<main class="wrap">
<section id="chay"><h2>Khởi chạy trên Windows</h2><p class="lede">Chạy từ thư mục gốc CarShowroom. Backend phục vụ API và frontend mở giao diện.</p>
<div class="run">
<div class="panel"><h3>Backend · cổng 8080</h3><p>Cần JDK 21, Maven và SQL Server theo cấu hình dự án. Nếu dùng tệp <code>.env.mssql</code>, đoạn PowerShell dưới đây nạp biến vào tiến trình Maven.</p>
<pre>Get-Content -LiteralPath '.env.mssql' | ForEach-Object {
  if ($_ -match '^(MSSQL_[A-Z0-9_]+)=(.*)$') {
    [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
  }
}
Set-Location backend
mvn spring-boot:run</pre>
<p>Nếu máy dùng Maven đi kèm NetBeans, thay <code>mvn</code> bằng đường dẫn <code>mvn.cmd</code> tương ứng. Trong phiên chạy trước, <code>RUN_BACKEND.bat</code> báo lỗi cú pháp, còn chạy trực tiếp đã mở được Báo ARES.</p></div>
<div class="panel"><h3>Frontend · cổng 5173</h3><p>Mở một PowerShell khác từ thư mục gốc, cài phụ thuộc nếu đây là lần đầu, rồi chạy Vite.</p>
<pre>Set-Location frontend
npm ci
npm run dev</pre>
<p><a href="http://localhost:5173/">Cửa hàng</a> · <a href="http://localhost:5173/admin">Quản trị</a> · <a href="http://localhost:5173/journal">Báo ARES</a> · <a href="http://localhost:5173/admin/journal">Biên tập báo</a></p>
<p>Kiểm tra bản build với <code>npm run build</code>. Kiểm thử backend với <code>mvn test</code> từ <code>backend</code>. Profile kiểm thử dùng H2. Cấu hình chạy chính hiện dùng SQL Server, dù phần mở đầu README còn nhắc H2/MySQL.</p></div></div></section>
<section id="luong"><h2>Sơ đồ luồng chạy</h2><div class="tabs" id="flows" aria-label="Chọn luồng"></div>
<div class="panel" id="active-flow"></div></section>
<section id="tinh-nang"><h2>Danh mục tra cứu</h2><p class="lede">Tìm theo tên tính năng, route, API hoặc tên tệp. Mở “API và tệp liên quan” để truy vết từ giao diện.</p>
<div class="toolbar"><input id="search" type="search" aria-label="Tìm trong dự án" placeholder="Ví dụ: Báo ARES, checkout, webhook, kho…"><select id="group" aria-label="Nhóm chức năng"><option value="">Tất cả nhóm</option></select></div>
<p id="list-status" role="status"></p><div class="table-scroll"><table><thead><tr><th>Tính năng / điểm vào</th><th>Cách dùng và logic</th><th>Vị trí trong mã</th></tr></thead><tbody id="rows"></tbody></table></div>
<div id="pager"><button id="prev" type="button">Trang trước</button><span id="page"></span><button id="next" type="button">Trang sau</button></div></section>
<div class="scope">Phạm vi là mã nguồn hiện tại của dự án gốc. Các đường API là kiểm kê tĩnh từ khai báo Spring, các tệp liên quan lấy từ import trực tiếp và lời gọi API nhận diện được. API ghép động hoặc qua tiện ích trung gian cần tra tiếp trong tệp nguồn. Sự xuất hiện trong bảng không đồng nghĩa đã kiểm thử từng màn hình hoặc bật từng tích hợp.</div>
</main>
<script id="project-data" type="application/json">__DATA__</script>
<script>
const data = JSON.parse(document.getElementById('project-data').textContent);
const get = id => document.getElementById(id);
function node(tag, text, className) {
  const element = document.createElement(tag);
  if (text) element.textContent = text;
  if (className) element.className = className;
  return element;
}
function sourceLink(file, line) {
  const link = node('a', file + (line ? ':' + line : ''), 'file-primary');
  link.href = '../' + file.split('/').map(encodeURIComponent).join('/') + (line ? '#L' + line : '');
  link.target = '_blank';
  link.rel = 'noopener';
  link.title = file + (line ? ' · dòng ' + line : '');
  return link;
}
function showFlow(index) {
  const [title, steps, description, files] = data.flows[index];
  const chain = node('ol', '', 'chain');
  steps.forEach((step, index) => {
    const item = node('li');
    item.append(node('span', step));
    if (index < steps.length - 1) item.append(node('span', '→', 'arrow'));
    chain.append(item);
  });
  const links = node('div', '', 'files');
  links.append(...files.map(file => sourceLink(file)));
  get('active-flow').replaceChildren(node('h3', title), chain, node('p', description, 'flow-note'), links);
  Array.from(get('flows').children).forEach((button, i) => button.setAttribute('aria-pressed', String(index === i)));
}
for (const [index, [title]] of data.flows.entries()) {
  const button = node('button', title);
  button.onclick = () => showFlow(index);
  get('flows').append(button);
}
showFlow(0);
for (const [label, value] of data.stats) {
  const metric = node('div', '', 'stat');
  metric.append(node('strong', String(value)), node('span', label));
  get('stats').append(metric);
}
for (const [label, count] of data.groups) {
  const option = node('option', label + ' · ' + count);
  option.value = label;
  get('group').append(option);
}
const normalize = value => value.toLowerCase().normalize('NFD').replace(/\p{M}/gu, '').replace(/đ/g, 'd');
const index = data.rows.map(row => normalize([row.title,row.route,row.group,row.file,row.description,...row.apis,...row.links].join(' ')));
let page = 0;
const pageSize = 20;
function render() {
  const words = normalize(get('search').value.trim()).split(/\s+/).filter(Boolean);
  const group = get('group').value;
  const results = data.rows.filter((row,i) => (!group || row.group === group) && words.every(word => index[i].includes(word)));
  const pages = Math.max(1, Math.ceil(results.length / pageSize));
  page = Math.min(page, pages - 1);
  const output = document.createDocumentFragment();
  for (const row of results.slice(page * pageSize, (page + 1) * pageSize)) {
    const tr = node('tr'), identity = node('td'), how = node('td'), files = node('td');
    identity.append(node('span', row.group, 'tag'), node('span', row.title, 'row-title'));
    if (row.route && row.group !== 'API') identity.append(node('code', row.route));
    how.append(node('p', row.description));
    if (row.access) how.append(node('span', row.access, 'tag'));
    files.append(sourceLink(row.file, row.line));
    if (row.links.length || row.apis.length) {
      const detail = node('details'), links = node('div', '', 'files');
      detail.append(node('summary', 'API và tệp liên quan'));
      for (const route of row.apis) links.append(node('code', '/api' + route));
      links.append(...row.links.map(file => sourceLink(file)));
      detail.append(links);
      files.append(detail);
    }
    tr.append(identity,how,files);
    output.append(tr);
  }
  get('rows').replaceChildren(output);
  get('list-status').textContent = results.length ? results.length + ' mục phù hợp' : 'Không tìm thấy mục phù hợp.';
  get('page').textContent = (page + 1) + ' / ' + pages;
  get('prev').disabled = page === 0;
  get('next').disabled = page + 1 >= pages;
}
for (const id of ['search','group']) get(id).addEventListener('input', () => { page = 0; render(); });
get('prev').onclick = () => { page--; render(); };
get('next').onclick = () => { page++; render(); };
render();
</script>
</body>
</html>
"""

groups = Counter(row["group"] for row in rows)
payload = {
    "flows": flows, "rows": rows, "groups": list(groups.items()),
    "stats": [["Màn hình định tuyến", len(routes)], ["Khai báo API", len(endpoints)],
              ["Tệp được lập chỉ mục", len({row["file"] for row in rows})]],
}
output = ROOT / "docs/carshowroom-project-map.html"
output.write_text(template.replace("__DATA__", json.dumps(payload, ensure_ascii=False).replace("<", "\\u003c")),
                  encoding="utf-8")
print(f"{len(routes)} routes · {len(endpoints)} API declarations · {len(rows)} index entries")
print(output)
