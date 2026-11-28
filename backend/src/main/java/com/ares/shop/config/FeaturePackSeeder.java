package com.ares.shop.config;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.*;

/** Khởi tạo dữ liệu mẫu tiếng Việt cho 6 tính năng lớn khi DB (MSSQL) còn trống. */
@Component
@org.springframework.core.annotation.Order(10)
public class FeaturePackSeeder implements CommandLineRunner {
    private final UserRepo users;
    private final ProductRepo products;
    private final TradeListingRepo tradeListings;
    private final RcCustomBuildRepo rcBuilds;
    private final JournalArticleRepo articles;
    private final JournalCommentRepo comments;
    private final WorkshopBookingRepo bookings;

    public FeaturePackSeeder(UserRepo users, ProductRepo products, TradeListingRepo tradeListings,
                             RcCustomBuildRepo rcBuilds, JournalArticleRepo articles,
                             JournalCommentRepo comments, WorkshopBookingRepo bookings) {
        this.users = users;
        this.products = products;
        this.tradeListings = tradeListings;
        this.rcBuilds = rcBuilds;
        this.articles = articles;
        this.comments = comments;
        this.bookings = bookings;
    }

    @Override
    public void run(String... args) {
        User customer = users.findByEmailIgnoreCase("khach@ares.vn").orElse(null);
        User admin = users.findByEmailIgnoreCase("admin@ares.vn").orElse(customer);
        List<Product> allProducts = products.findAll();

        if (tradeListings.count() == 0 && customer != null) {
            seedTradeListings(customer, admin);
        }
        if (rcBuilds.count() == 0 && !allProducts.isEmpty()) {
            seedRcBuilds(allProducts, customer);
        }
        if (articles.count() == 0 || hasDamagedStarterArticle()) {
            seedJournal(allProducts, customer);
        }
        if (bookings.count() == 0) {
            seedWorkshop(customer);
        }
    }

    private void seedTradeListings(User customer, User admin) {
        TradeListing t1 = new TradeListing();
        t1.seller = customer;
        t1.title = "Mini GT LBWK Nissan GT-R R35 (Sealed Card)";
        t1.brandName = "Mini GT";
        t1.scale = "1:64";
        t1.listingType = "TRADE";
        t1.conditionGrade = "MINT_SEALED";
        t1.askingPrice = 420_000;
        t1.desiredTrade = "Đổi ngang Porsche 911 GT3 RS 1:64 hoặc Mazda RX-7 Veilside";
        t1.imageUrl = "/images/toys/hw-r34-0.jpg";
        t1.description = "Hàng sưu tầm bảo quản trong tủ hút ẩm, hộp nguyên seal không móp góc.";
        t1.status = "APPROVED";
        t1.verifiedGrade = "ARES Certified 9.8/10";
        tradeListings.save(t1);

        TradeListing t2 = new TradeListing();
        t2.seller = admin;
        t2.title = "Kyosho Lamborghini Countach LP400 (Ký gửi Collector)";
        t2.brandName = "Kyosho";
        t2.scale = "1:18";
        t2.listingType = "CONSIGN";
        t2.conditionGrade = "BOXED";
        t2.askingPrice = 4_850_000;
        t2.desiredTrade = "Nhận ký gửi bán hoặc đổi Traxxas TRX-4 bù trừ hợp lý";
        t2.imageUrl = "/images/toys/kyosho-countach-0.jpg";
        t2.description = "Bản diecast full mở cửa/cốp/đèn pop-up hoạt động mượt, còn đủ box xốp zin.";
        t2.status = "APPROVED";
        t2.verifiedGrade = "ARES Certified 9.5/10";
        tradeListings.save(t2);

        TradeListing t3 = new TradeListing();
        t3.seller = customer;
        t3.title = "Tamiya Mini 4WD Avante Mk.III Custom Painted";
        t3.brandName = "Tamiya";
        t3.scale = "1:32";
        t3.listingType = "SELL";
        t3.conditionGrade = "CUSTOM";
        t3.askingPrice = 690_000;
        t3.desiredTrade = "Bán nhanh cho anh em đam mê sân đua Mini 4WD";
        t3.imageUrl = "/images/toys/tamiya-mini4wd-0.jpg";
        t3.description = "Đã gắn con lăn nhôm + mass damper, chạy lướt 2 buổi test đường ray.";
        t3.status = "APPROVED";
        t3.verifiedGrade = "Đã test vận hành tại ARES";
        tradeListings.save(t3);
    }

    private void seedRcBuilds(List<Product> all, User customer) {
        Long rcId = findType(all, "RC");
        Long batId = findType(all, "BATTERY");
        Long remId = findType(all, "REMOTE");
        Long whId = findType(all, "WHEEL");
        Long ptId = findType(all, "PART");
        if (rcId == null) return;

        RcCustomBuild b1 = new RcCustomBuild();
        b1.shareCode = "RCB-SPEED1";
        b1.userId = customer != null ? customer.id : null;
        b1.authorName = "Nguyễn Văn Khách";
        b1.title = "Combo Bão Tốc Off-Road 3S Brushless";
        b1.chassisProductId = rcId;
        b1.batteryProductId = batId;
        b1.remoteProductId = remId;
        b1.wheelProductId = whId;
        b1.partProductId = ptId;
        b1.totalPrice = 9_850_000;
        b1.bundleDiscount = 820_000;
        b1.estimatedTopSpeedKmh = 92;
        b1.powerRating = "S (Siêu tốc)";
        b1.compatibilitySummary = "5 món · S (Siêu tốc) · Ước tính 92 km/h";
        b1.likesCount = 18;
        rcBuilds.save(b1);

        RcCustomBuild b2 = new RcCustomBuild();
        b2.shareCode = "RCB-DRIFT2";
        b2.authorName = "ARES Workshop Pro";
        b2.title = "Cấu Hình Drift Sân Cứng 2S Cân Bằng";
        b2.chassisProductId = rcId;
        b2.batteryProductId = batId;
        b2.wheelProductId = whId;
        b2.totalPrice = 6_450_000;
        b2.bundleDiscount = 340_000;
        b2.estimatedTopSpeedKmh = 61;
        b2.powerRating = "A+ (Hiệu năng cao)";
        b2.compatibilitySummary = "3 món · A+ (Hiệu năng cao) · Ước tính 61 km/h";
        b2.likesCount = 11;
        rcBuilds.save(b2);
    }

    private boolean hasDamagedStarterArticle() {
        return List.of("chon-ty-le-164-hay-118-cho-tu-trung-bay-dau-tien",
                        "huong-dan-su-dung-va-bao-quan-pin-lipo-2s-3s-an-toan",
                        "mo-hop-traxxas-slash-4x4-ong-vua-chong-nuoc-moi-dia-hinh")
                .stream().map(articles::findBySlugIgnoreCase)
                .flatMap(Optional::stream).anyMatch(this::isDamagedStarterArticle);
    }

    private boolean isDamagedStarterArticle(JournalArticle article) {
        return article.createdAt != null && article.updatedAt != null
                && article.updatedAt.isBefore(article.createdAt.plusSeconds(2))
                && (Objects.toString(article.title, "").replaceFirst("\\?$", "").contains("?")
                    || Objects.toString(article.excerpt, "").contains("?"));
    }

    private JournalArticle saveStarterArticle(JournalArticle sample) {
        return articles.findBySlugIgnoreCase(sample.slug).map(article -> {
            if (!isDamagedStarterArticle(article)) return article;
            article.title = sample.title;
            article.excerpt = sample.excerpt;
            article.content = sample.content;
            article.authorName = sample.authorName;
            article.coverImage = sample.coverImage;
            article.category = sample.category;
            if (article.issueNumber == null) article.issueNumber = sample.issueNumber;
            return articles.save(article);
        }).orElseGet(() -> articles.save(sample));
    }

    private void seedJournal(List<Product> all, User customer) {
        String pIds = all.stream().limit(3).map(p -> String.valueOf(p.id)).reduce((a, b) -> a + "," + b).orElse("");

        JournalArticle a1 = new JournalArticle();
        a1.slug = "chon-ty-le-164-hay-118-cho-tu-trung-bay-dau-tien";
        a1.title = "Chọn tỷ lệ 1:64 hay 1:18 cho tủ trưng bày mô hình đầu tiên?";
        a1.category = "COLLECTING";
        a1.issueNumber = 2;
        a1.coverImage = "/images/catalog-v1/combo-display.jpg";
        a1.excerpt = "So sánh chi tiết độ hoàn thiện, không gian trưng bày và ngân sách giữa dòng Diecast bỏ túi 1:64 (Mini GT, Hot Wheels Premium) và siêu phẩm 1:18 (Kyosho, AutoArt).";
        a1.content = "Đối với người mới bước vào thế giới mô hình tĩnh Diecast, câu hỏi đầu tiên luôn là nên khởi đầu với tỷ lệ 1:64 nhỏ gọn hay đầu tư thẳng lên tỷ lệ 1:18.\n\n"
                + "1. Tỷ lệ 1:64 (Hot Wheels Premium, Mini GT, Tomica): Kích thước dài khoảng 7-8 cm, rất dễ xếp 30-50 xe trong một kệ mica để bàn. Ngân sách từ 180.000đ - 450.000đ/mẫu giúp bạn nhanh chóng sưu tầm đủ cả bộ JDM hoặc siêu xe châu Âu.\n\n"
                + "2. Tỷ lệ 1:18 (Kyosho, Maisto, Bburago): Dài 24-27 cm, nặng tay với khoang máy, nội thất thảm nỉ, bánh lái đánh được theo vô-lăng và mở full cửa. Thích hợp làm tâm điểm trên bàn làm việc hoặc tủ kính phòng khách.";
        a1.authorName = "Ban biên tập ARES Toys";
        a1.taggedProductIds = pIds;
        a1.viewsCount = 248;
        a1.likesCount = 34;
        boolean createExampleComment = articles.findBySlugIgnoreCase(a1.slug).isEmpty();
        JournalArticle saved1 = saveStarterArticle(a1);

        if (customer != null && createExampleComment) {
            JournalComment c = new JournalComment();
            c.articleId = saved1.id;
            c.userId = customer.id;
            c.authorName = customer.fullName;
            c.content = "Bài viết quá chi tiết! Mình bắt đầu bằng Mini GT 1:64 xong giờ đã lên thêm 2 chiếc Kyosho 1:18 trưng tủ kính.";
            comments.save(c);
        }

        JournalArticle a2 = new JournalArticle();
        a2.slug = "huong-dan-su-dung-va-bao-quan-pin-lipo-2s-3s-an-toan";
        a2.title = "Hướng dẫn sạc xả và bảo quản pin LiPo 2S/3S cho xe RC bền gấp đôi";
        a2.category = "CARE";
        a2.issueNumber = 1;
        a2.coverImage = "/images/toys/lipo-2s-0.jpg";
        a2.excerpt = "Những nguyên tắc vàng khi dùng sạc cân bằng (Balance Charger), đưa pin về mức Storage 3.85V/cell và tránh phù pin khi cất giữ dài ngày.";
        a2.content = "Pin LiPo mang lại dòng xả mạnh mẽ vượt trội cho xe RC địa hình và drift, nhưng cần quy trình sạc chuẩn để đảm bảo tuổi thọ và an toàn.\n\n"
                + "- Luôn dùng chế độ Balance Charge để cân bằng điện áp giữa các cell.\n"
                + "- Sau buổi chơi, nếu không chạy tiếp trong 48h hãy đưa pin về mức Storage (3.80V - 3.85V/cell).\n"
                + "- Không bao giờ để pin cạn dưới 3.2V/cell và nên cất trong túi chống cháy LiPo chuyên dụng.";
        a2.authorName = "Kỹ thuật viên Xưởng ARES";
        a2.taggedProductIds = pIds;
        a2.viewsCount = 192;
        a2.likesCount = 27;
        saveStarterArticle(a2);

        JournalArticle a3 = new JournalArticle();
        a3.slug = "mo-hop-traxxas-slash-4x4-ong-vua-chong-nuoc-moi-dia-hinh";
        a3.title = "Đánh giá thực tế Traxxas Slash 4x4: Bền bỉ bất chấp bùn đất & nước";
        a3.category = "REVIEW";
        a3.issueNumber = 1;
        a3.coverImage = "/images/toys/traxxas-slash-0.jpg";
        a3.excerpt = "Trải nghiệm chạy thử Traxxas Slash 4x4 trên đường sỏi và vũng nước sâu: khả năng cân bằng thân xe, độ nhạy tay khiển và chi phí nâng cấp phụ tùng.";
        a3.content = "Traxxas Slash 4x4 vẫn giữ vững danh hiệu mẫu Short Course Truck đáng chơi nhất cho cả người mới và dân độ chuyên nghiệp.\n\n"
                + "Hệ thống điện tử chống nước cho phép chạy xuyên vũng bùn mà không lo chập chờn RX/ESC. Khung gầm composite chịu va đập cực tốt ở tốc độ trên 60 km/h.";
        a3.authorName = "ARES Test Track";
        a3.taggedProductIds = pIds;
        a3.viewsCount = 165;
        a3.likesCount = 21;
        saveStarterArticle(a3);

        JournalArticle coupe = new JournalArticle();
        coupe.slug = "chuyen-cua-mot-chiec-coupe";
        coupe.title = "Chuyện của một chiếc coupe";
        coupe.category = "CAR_STORIES";
        coupe.issueNumber = 3;
        coupe.coverImage = "/images/journal/coupe-feature.jpg";
        coupe.excerpt = "Từ đường đua đến biểu tượng văn hóa, hành trình của coupe trong lịch sử ô tô là câu chuyện về tốc độ, thiết kế và cảm xúc không bao giờ cũ.";
        coupe.content = "Nhìn một chiếc coupe từ bên hông, hãy để ý đường mui trước tiên. Nó đi từ kính chắn gió, qua nóc, rồi hạ xuống đuôi. Chỉ cần thay đổi độ dốc ở một điểm, dáng xe có thể trông nhẹ nhàng, căng cứng hoặc như đang lao về phía trước dù bánh xe đứng yên.\n\n"
                + "Khi thu nhỏ chiếc xe, hình khối ấy trở thành thứ dễ nhận ra nhất. Một bộ mâm sắc nét hay một chiếc gương đúng kích thước có thể làm mô hình thuyết phục hơn, nhưng đường mui và khoảng cách giữa hai trục mới quyết định chiếc xe có đúng dáng hay không.\n\n"
                + "Lần tới khi đặt một mẫu coupe lên kệ, thử xoay xe sang góc ba phần tư và đặt đèn thấp ngang thân xe. Bóng đổ sẽ làm hiện các đường gân mà ánh sáng từ trên cao thường che mất.";
        coupe.featured = true;
        saveStarterArticle(coupe);
        seedEditorialStory("giu-mo-hinh-luon-nhu-moi", "Giữ mô hình luôn như mới: Các bước cơ bản",
                "CARE", "model-care", 2, "Vệ sinh, bảo quản và trưng bày mô hình đúng cách để giữ bề mặt luôn đẹp.",
                "Dùng cọ mềm để phủi bụi ở khe cửa, quanh mâm và dưới gầm trước khi lau thân xe bằng khăn microfiber sạch. Lau nhẹ từng vùng, tránh miết khăn lên chi tiết dễ bong.\n\nTrưng bày xe ở nơi khô ráo, tránh ánh nắng trực tiếp. Nếu dùng tủ kính, đừng để mô hình áp sát đèn hoặc thành tủ.");
        seedEditorialStory("bat-dau-suu-tam-mo-hinh", "Bắt đầu sưu tầm mô hình: Những điều cần biết",
                "COLLECTING", "collector-shelf", 2, "Từ việc chọn tỉ lệ, chất liệu đến cách xây dựng bộ sưu tập đầu tiên.",
                "Bắt đầu với một chủ đề bạn muốn tìm hiểu, chẳng hạn xe đua đường phố hoặc những chiếc coupe cổ điển. Một chủ đề rõ ràng giúp bạn chọn được các mẫu có mối liên hệ.\n\nĐo chỗ trưng bày trước khi chọn tỉ lệ. Chừa khoảng trống để nhìn từ bên hông và để lấy từng mẫu ra mà không chạm các xe bên cạnh.");
        seedEditorialStory("shelby-cobra-va-duong-dua", "Shelby Cobra 427 – Huyền thoại của đường đua",
                "CAR_STORIES", "cobra-story", 3, "Câu chuyện về chiếc roadster nhỏ với dáng xe đặc trưng của thời đại.",
                "Mũi xe thấp, vòm bánh nổi và hai sọc chạy dọc thân là những chi tiết giúp người xem nhận ra Cobra ngay cả khi xe đã được thu nhỏ.\n\nKhi quan sát mô hình, hãy nhìn từ phía trước ở tầm ngang bánh xe. Góc thấp làm rõ tỉ lệ giữa mui, vòm bánh và kính chắn gió.");
        seedEditorialStory("lich-su-mo-hinh-xe-ti-le-nho", "Lịch sử mô hình xe tỉ lệ nhỏ",
                "CAR_STORIES", "ford-history", 3, "Từ những mẫu kim loại đúc đầu tiên đến các bản thu nhỏ tái hiện từng chi tiết của xe thật.",
                "Mô hình thu nhỏ từng là đồ chơi và vật quảng bá, trước khi trở thành một thú sưu tầm với nhiều tỉ lệ và chất liệu. Tỉ lệ giúp người xem biết mỗi mẫu nhỏ hơn xe thật bao nhiêu lần, đồng thời cho phép đặt các mẫu cạnh nhau để quan sát sự khác biệt.\n\nNgày nay, có những bản giữ dáng thân xe làm trọng tâm và những bản đi sâu vào nội thất, mâm, tem đua hoặc khoang máy. Cả hai đều giúp kể lại câu chuyện của xe theo cách riêng.");
    }

    private void seedEditorialStory(String slug, String title, String category, String cover,
                                    int number, String excerpt, String content) {
        if (articles.findBySlugIgnoreCase(slug).isPresent()) return;
        JournalArticle article = new JournalArticle();
        article.slug = slug;
        article.title = title;
        article.category = category;
        article.coverImage = "/images/journal/" + cover + ".jpg";
        article.issueNumber = number;
        article.excerpt = excerpt;
        article.content = content;
        articles.save(article);
    }

    private void seedWorkshop(User customer) {
        WorkshopBooking b1 = new WorkshopBooking();
        b1.code = "WS-20261127-A101";
        b1.userId = customer != null ? customer.id : null;
        b1.customerName = "Nguyễn Văn Khách";
        b1.phone = "0901234567";
        b1.modelName = "Traxxas Slash 4x4 VXL";
        b1.serviceType = "UPGRADE_BRUSHLESS";
        b1.preferredDate = LocalDate.now().plusDays(1);
        b1.preferredSlot = "14:00 - 16:30";
        b1.notes = "Nâng cấp servo kim loại và hàn đầu cắm pin XT60";
        b1.estimatedCost = 450_000;
        b1.finalCost = 450_000;
        b1.status = "REPAIRING";
        b1.technicianNote = "Đang cân chỉnh visai cầu sau & kiểm tra ESC 3S.";
        bookings.save(b1);

        WorkshopBooking b2 = new WorkshopBooking();
        b2.code = "WS-20261127-B202";
        b2.customerName = "Trần Minh Tuấn";
        b2.phone = "0988112233";
        b2.modelName = "Kyosho Inferno MP10";
        b2.serviceType = "MAINTENANCE";
        b2.preferredDate = LocalDate.now().plusDays(2);
        b2.preferredSlot = "09:00 - 11:30";
        b2.notes = "Bảo dưỡng toàn bộ vòng bi sau giải chạy cuối tuần";
        b2.estimatedCost = 250_000;
        b2.finalCost = 250_000;
        b2.status = "BOOKED";
        bookings.save(b2);
    }

    private Long findType(List<Product> all, String type) {
        return all.stream().filter(p -> type.equalsIgnoreCase(p.type) && p.active).map(p -> p.id).findFirst().orElse(null);
    }
}
