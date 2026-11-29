package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.*;
import java.util.stream.*;

/**
 * Trợ lý ảo (rule/keyword-based, tiếng Việt). Thứ tự xử lý: mã đơn → mã giảm giá → ý định do admin cấu hình
 * → tìm sản phẩm → không hiểu (gợi ý gặp nhân viên). Mọi lượt hỏi được ghi BotLog để admin xem lại.
 */
@RestController
public class BotController {
    private final ChatIntentRepo intents; private final BotLogRepo logs; private final ProductRepo products; private final PromotionRepo promos;
    private final OrderRepo orders; private final TicketRepo tickets; private final ChatRepo chats;
    private final AddressRepo addresses;
    private final com.ares.shop.service.OrderService orderService;
    private final com.ares.shop.service.payment.PaymentProps paymentProps;
    private final com.ares.shop.service.AiConsultantService aiService;
    public BotController(ChatIntentRepo intents, BotLogRepo logs, ProductRepo products, PromotionRepo promos, OrderRepo orders, TicketRepo tickets, ChatRepo chats,
                         AddressRepo addresses, com.ares.shop.service.OrderService orderService,
                         com.ares.shop.service.payment.PaymentProps paymentProps,
                         com.ares.shop.service.AiConsultantService aiService) {
        this.intents = intents; this.logs = logs; this.products = products; this.promos = promos; this.orders = orders; this.tickets = tickets; this.chats = chats;
        this.addresses = addresses; this.orderService = orderService; this.paymentProps = paymentProps;
        this.aiService = aiService;
    }

    public static String norm(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s.toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").replace('đ', 'd').replaceAll("[^a-z0-9: ]", " ").replaceAll("\\s+", " ").trim();
    }
    static final List<String> DEFAULT_QUICK = List.of("Tra cứu đơn hàng", "Mã giảm giá", "Phí ship", "Đổi trả", "Gợi ý quà tặng", "Gặp nhân viên");
    static final Set<String> STOP = Set.of("cho", "toi", "minh", "ban", "shop", "co", "khong", "la", "gi", "nao", "the", "voi", "mot", "can", "muon", "tim", "mua", "xem", "ve", "cua", "va", "hay", "duoc", "nhe", "a", "oi", "em", "anh", "chi", "hoi", "o", "dau", "bao", "nhieu", "gia", "san", "pham", "loai");
    static final Pattern ORDER = Pattern.compile("\\b([a-z]{2}\\d{8,})\\b");
    static final Pattern PHONE = Pattern.compile("\\b(0\\d{9})\\b");

    public record Ask(String text, Long productId, String page) {}
    public record FeedbackReq(int feedback) {}

    @PostMapping("/api/public/bot/{session}") @Transactional
    public Map<String, Object> ask(@PathVariable String session, @RequestBody Ask a) {
        String q = Optional.ofNullable(a.text()).orElse("").trim();
        if (q.isEmpty() || q.length() > 500) throw ApiException.bad("Câu hỏi trống hoặc quá dài");
        if (session.length() > 64) throw ApiException.bad("Phiên không hợp lệ");
        String n = norm(q); User u = Current.userOrNull();
        Map<String, Object> r = new LinkedHashMap<>(); r.put("quick", DEFAULT_QUICK); String intent = null; String modelUsed = null;
        boolean askViewedProduct = a.productId() != null && has(n, "xe nay", "mau nay", "san pham nay", "em nay", "chiec nay", "tu van mau xe dang xem", "chat lieu", "bao hanh", "pin", "kich thuoc", "them xe nay", "yeu thich xe nay");
        boolean preferAi = askViewedProduct || has(n,
                "so sanh", " vs ", "flash sale", "giam soc", "dau gia", "garage", "ke trung bay", "ke ao",
                "combo", "diem thuong", "hang vip", "duoi ", "re hon", "mau khac",
                "them vao gio", "cho vao gio", "dat giup", "mo gio", "xem gio", "che do toi", "che do sang",
                "dark mode", "light mode", "dua toi toi", "mo trang", "loc xe", "xem nhanh", "yeu thich",
                "len dau trang", "giao dien 2", "giao dien 1", "chi cho",
                "dat hang", "mua luon", "chot don", "dat luon", "thanh toan luon", "dat mua", "ap ma", "san ma",
                "xoa gio hang", "tang so luong", "doi so luong", "dat ngay");

        Matcher om = ORDER.matcher(n);
        if (!askViewedProduct && om.find()) { intent = "order"; orderLookup(om.group(1).toUpperCase(), n, u, r); }
        else if (!preferAi && has(n, "ma giam", "giam gia", "coupon", "voucher", "ma uu dai")) {
            intent = "coupon";
            var list = promos.findByActiveTrue().stream().filter(p -> p.isPublic && p.isValidNow()).limit(5).map(p -> {
                Map<String, Object> m = new LinkedHashMap<>(); m.put("code", p.code); m.put("title", p.title);
                m.put("value", p.kind == Enums.VoucherKind.PERCENT ? "Giảm " + p.discountPercent + "%" : "Giảm " + com.ares.shop.service.MailService.vnd(p.amount));
                m.put("minOrder", p.minOrder); m.put("endDate", p.endDate); return m; }).toList();
            r.put("text", list.isEmpty() ? "Hiện chưa có mã giảm giá công khai. Bạn đăng ký nhận tin để được báo sớm nhé!" : "Đây là các mã đang dùng được — chạm để sao chép. Ở trang thanh toán, hệ thống cũng tự áp mã có lợi nhất cho bạn.");
            r.put("coupons", list);
        } else if (!askViewedProduct && has(n, "tra cuu don", "don hang cua toi", "kiem tra don", "don cua toi", "trang thai don")) {
            intent = "order-help"; r.put("text", "Gõ mã đơn (VD: TS2610151234…) kèm số điện thoại đặt hàng để mình tra cứu. Nếu đã đăng nhập, chọn đơn ngay bên dưới.");
            r.put("askOrder", true);
        } else if (!askViewedProduct && has(n, "nhan vien", "nguoi that", "tu van vien", "gap nguoi", "support", "khieu nai")) {
            intent = "handoff"; r.put("text", "Mình sẽ chuyển bạn tới nhân viên ARES. Bấm “Chuyển nhân viên” để gửi kèm nội dung đã trao đổi."); r.put("handoff", true);
        } else {
            ChatIntent best = null; int bestScore = 0;
            if (!preferAi) {
                for (ChatIntent it : intents.findAllByOrderBySortOrderAscIdAsc()) {
                    if (!Boolean.TRUE.equals(it.active) || it.keywords == null) continue;
                    int sc = 0; for (String k : it.keywords.split(",")) { String kk = norm(k); if (!kk.isEmpty() && (" " + n + " ").contains(" " + kk + " ") || (!kk.isEmpty() && kk.contains(" ") && n.contains(kk))) sc += kk.split(" ").length; }
                    if (sc > bestScore) { bestScore = sc; best = it; }
                }
            }
            if (best != null) {
                intent = best.name; best.hits = Optional.ofNullable(best.hits).orElse(0) + 1; intents.save(best);
                r.put("text", best.answer);
                if (best.quickReplies != null && !best.quickReplies.isBlank()) r.put("quick", Arrays.stream(best.quickReplies.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
            } else {
                var ai = aiService.consult(q, u, session, a.productId(), a.page());
                intent = "ai-consultant";
                modelUsed = ai.modelUsed();
                r.put("text", ai.text());
                if (!ai.products().isEmpty()) r.put("products", ai.products());
                if (!ai.quick().isEmpty()) r.put("quick", ai.quick());
                if (ai.comparison() != null) r.put("comparison", ai.comparison());
                if (!ai.highlights().isEmpty()) r.put("highlights", ai.highlights());
                if (!ai.actions().isEmpty()) r.put("actions", ai.actions());
                if (!ai.commands().isEmpty()) r.put("commands", ai.commands());
                r.put("aiPowered", ai.aiPowered());
                r.put("modelUsed", ai.modelUsed());
            }
        }
        BotLog l = new BotLog(); l.session = session; l.userId = u == null ? null : u.id; l.question = q; l.intent = intent; l.matched = intent != null;
        l.modelUsed = modelUsed; l.productId = a.productId();
        String ans = String.valueOf(r.get("text"));
        l.answer = ans.length() > 3900 ? ans.substring(0, 3900) : ans; logs.save(l);
        r.put("intent", intent); r.put("id", l.id); return r;
    }

    @PostMapping("/api/public/bot/{session}/feedback/{logId}")
    public Map<String, Object> feedback(@PathVariable String session, @PathVariable Long logId, @RequestBody FeedbackReq req) {
        if (req.feedback() != 1 && req.feedback() != -1) throw ApiException.bad("Đánh giá phải là 1 hoặc -1");
        BotLog l = logs.findById(logId).filter(x -> session.equals(x.session))
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy tin nhắn để đánh giá"));
        l.feedback = req.feedback();
        logs.save(l);
        return Map.of("ok", true, "feedback", l.feedback);
    }
    private static boolean has(String n, String... ks) { for (String k : ks) if (n.contains(k)) return true; return false; }

    private void orderLookup(String code, String n, User u, Map<String, Object> r) {
        var o = orders.findByCode(code).orElse(null);
        Matcher pm = PHONE.matcher(n);
        boolean mine = o != null && u != null && o.user != null && o.user.id.equals(u.id);
        boolean phoneOk = o != null && pm.find() && pm.group(1).equals(o.phone);
        if (o == null) { r.put("text", "Không tìm thấy đơn " + code + ". Bạn kiểm tra lại mã đơn giúp mình nhé."); return; }
        Map<String, Object> m = new LinkedHashMap<>(); m.put("code", o.code); m.put("status", o.status); m.put("paymentStatus", o.paymentStatus);
        m.put("etaFrom", o.etaFrom); m.put("etaTo", o.etaTo); m.put("createdAt", o.createdAt);
        if (mine || phoneOk) { m.put("total", o.total); m.put("timeline", o.timeline); m.put("items", o.items.stream().map(i -> i.quantity + " × " + i.productName).toList()); }
        r.put("order", m);
        r.put("text", mine || phoneOk ? "Thông tin đơn " + code + ":" : "Trạng thái đơn " + code + " (gửi kèm số điện thoại đặt hàng để xem chi tiết):");
        r.put("quick", List.of("Đổi trả", "Gặp nhân viên"));
    }

    private List<Map<String, Object>> search(String n) {
        List<String> words = Arrays.stream(n.split(" ")).filter(w -> w.length() > 1 && !STOP.contains(w)).toList();
        if (words.isEmpty()) return List.of();
        Long maxPrice = null; Matcher pm = Pattern.compile("(duoi|<)\\s*(\\d+)\\s*(k|tr|trieu)?").matcher(n);
        if (pm.find()) { long v = Long.parseLong(pm.group(2)); String unit = pm.group(3); maxPrice = "k".equals(unit) ? v * 1000 : unit != null ? v * 1_000_000 : v < 1000 ? v * 1_000_000 : v; }
        Integer age = null; Matcher am = Pattern.compile("(\\d{1,2})\\s*tuoi").matcher(n); if (am.find()) age = Integer.parseInt(am.group(1));
        final Long mp = maxPrice; final Integer ag = age;
        List<String> kw = words.stream().filter(w -> !w.matches("\\d+|duoi|tuoi|k|tr|trieu|re|qua|tang|be|tre")).toList();
        return products.findAll().stream().filter(p -> p.active && (mp == null || p.price <= mp) && (ag == null || p.ageMin <= ag)).map(p -> {
            String hay = norm(p.name + " " + (p.brand == null ? "" : p.brand.name) + " " + p.type + " " + p.scale + " " + p.grp);
            long sc = kw.stream().filter(hay::contains).count(); if (kw.isEmpty() && (mp != null || ag != null)) sc = 1;
            return Map.entry(p, sc); }).filter(e -> e.getValue() > 0)
            .sorted((a, b) -> a.getValue().equals(b.getValue()) ? Integer.compare(b.getKey().sold, a.getKey().sold) : Long.compare(b.getValue(), a.getValue()))
            .limit(4).map(e -> { Product p = e.getKey(); Map<String, Object> m = new LinkedHashMap<>(); m.put("id", p.id); m.put("name", p.name); m.put("price", p.price);
                m.put("image", p.images.isEmpty() ? "" : p.images.get(0)); m.put("stock", p.stock); return m; }).collect(Collectors.toList());
    }

    @GetMapping("/api/public/bot/{session}")
    public List<BotLog> history(@PathVariable String session) { return logs.findTop100BySessionOrderByIdAsc(session); }

    /** Chuyển nhân viên: khách đăng nhập → tạo phiếu hỗ trợ kèm bản ghi; khách vãng lai → mở chat trực tiếp. */
    @PostMapping("/api/public/bot/{session}/handoff") @Transactional
    public Map<String, Object> handoff(@PathVariable String session, @RequestBody(required = false) Map<String, String> b) {
        var hist = logs.findTop100BySessionOrderByIdAsc(session);
        String transcript = hist.stream().skip(Math.max(0, hist.size() - 8)).map(l -> "Khách: " + l.question + "\nBot: " + l.answer).collect(Collectors.joining("\n"));
        if (transcript.isBlank()) transcript = "(chưa có hội thoại)";
        User u = Current.userOrNull();
        if (u != null) {
            Ticket t = new Ticket(); t.user = u; t.subject = "Chuyển từ trợ lý ảo: " + (hist.isEmpty() ? "cần hỗ trợ" : hist.get(hist.size() - 1).question);
            if (t.subject.length() > 120) t.subject = t.subject.substring(0, 120);
            t.category = "Trợ lý ảo"; t.code = "HT" + String.valueOf(System.currentTimeMillis()).substring(5);
            TicketMessage m = new TicketMessage(); m.ticket = t; m.author = u.fullName; m.content = "[Bản ghi trợ lý ảo]\n" + transcript; t.messages.add(m);
            tickets.save(t); return Map.of("ticket", t.code, "mode", "ticket");
        }
        ChatMessage c = new ChatMessage(); c.sessionId = session; c.customerName = b == null ? null : b.get("name");
        c.content = "[Từ trợ lý ảo]\n" + (transcript.length() > 1900 ? transcript.substring(transcript.length() - 1900) : transcript); chats.save(c);
        return Map.of("mode", "chat");
    }

    // ===== Admin: cấu hình ý định + bản ghi hội thoại =====
    @GetMapping("/api/admin/bot/intents") public List<ChatIntent> list() { return intents.findAllByOrderBySortOrderAscIdAsc(); }
    @PostMapping("/api/admin/bot/intents") public ChatIntent create(@RequestBody ChatIntent i) { i.id = null; return intents.save(check(i)); }
    @PutMapping("/api/admin/bot/intents/{id}") public ChatIntent update(@PathVariable Long id, @RequestBody ChatIntent i) {
        ChatIntent old = intents.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy ý định")); i.id = id; i.hits = old.hits; return intents.save(check(i)); }
    @DeleteMapping("/api/admin/bot/intents/{id}") public void del(@PathVariable Long id) { intents.deleteById(id); }
    private ChatIntent check(ChatIntent i) {
        if (i.name == null || i.name.isBlank() || i.keywords == null || i.keywords.isBlank() || i.answer == null || i.answer.isBlank()) throw ApiException.bad("Cần tên, từ khoá và câu trả lời");
        i.updatedAt = LocalDateTime.now(); if (i.hits == null) i.hits = 0; if (i.active == null) i.active = true; return i;
    }
    /** Thử câu hỏi ở trang cấu hình (ghi vào phiên admin-test, không tính thống kê). */
    @PostMapping("/api/admin/bot/test")
    public Map<String, Object> test(@RequestBody Ask a) { var r = ask("admin-test", a); return r; }

    @GetMapping("/api/admin/bot/transcripts")
    public List<Map<String, Object>> transcripts() {
        Map<String, List<BotLog>> by = new LinkedHashMap<>();
        for (BotLog l : logs.findTop1000ByOrderByIdDesc()) if (!"admin-test".equals(l.session)) by.computeIfAbsent(l.session, k -> new ArrayList<>()).add(l);
        return by.entrySet().stream().map(e -> { var ls = new ArrayList<>(e.getValue()); Collections.reverse(ls);
            Map<String, Object> m = new LinkedHashMap<>(); m.put("session", e.getKey()); m.put("userId", ls.get(0).userId); m.put("count", ls.size());
            m.put("unmatched", ls.stream().filter(l -> !Boolean.TRUE.equals(l.matched)).count()); m.put("last", ls.get(ls.size() - 1).createdAt); m.put("messages", ls); return m; }).toList();
    }
    @GetMapping("/api/admin/bot/stats")
    public Map<String, Object> stats() {
        var all = logs.findTop1000ByOrderByIdDesc().stream().filter(l -> !"admin-test".equals(l.session)).toList();
        Map<String, Long> byIntent = all.stream().filter(l -> l.intent != null).collect(Collectors.groupingBy(l -> l.intent, LinkedHashMap::new, Collectors.counting()));
        Map<String, Long> unmatched = all.stream().filter(l -> !Boolean.TRUE.equals(l.matched)).collect(Collectors.groupingBy(l -> norm(l.question), Collectors.counting()));
        long aiCount = all.stream().filter(l -> "ai-consultant".equals(l.intent)).count();
        long ruleCount = all.size() - aiCount;
        long helpfulCount = all.stream().filter(l -> Integer.valueOf(1).equals(l.feedback)).count();
        long unhelpfulCount = all.stream().filter(l -> Integer.valueOf(-1).equals(l.feedback)).count();
        long rated = helpfulCount + unhelpfulCount;
        long satisfactionRate = rated == 0 ? 100 : Math.round(helpfulCount * 100.0 / rated);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", all.size());
        out.put("matchedRate", all.isEmpty() ? 0 : Math.round(all.stream().filter(l -> Boolean.TRUE.equals(l.matched)).count() * 100.0 / all.size()));
        out.put("sessions", all.stream().map(l -> l.session).distinct().count());
        out.put("aiCount", aiCount);
        out.put("ruleCount", ruleCount);
        out.put("helpfulCount", helpfulCount);
        out.put("unhelpfulCount", unhelpfulCount);
        out.put("satisfactionRate", satisfactionRate);
        out.put("byIntent", byIntent.entrySet().stream().sorted((x, y) -> Long.compare(y.getValue(), x.getValue())).map(e -> Map.of("intent", e.getKey(), "count", e.getValue())).toList());
        out.put("unmatched", unmatched.entrySet().stream().sorted((x, y) -> Long.compare(y.getValue(), x.getValue())).limit(15).map(e -> Map.of("q", e.getKey(), "count", e.getValue())).toList());
        return out;
    }

    // ===== Admin AI Config & Test =====
    @GetMapping("/api/admin/bot/ai-config")
    public Map<String, Object> getAiConfig() {
        return aiService.getConfig();
    }

    @PostMapping("/api/admin/bot/ai-config")
    public Map<String, Object> saveAiConfig(@RequestBody Map<String, Object> req) {
        aiService.saveConfig(req);
        return aiService.getConfig();
    }

    @PostMapping("/api/admin/bot/ai-test")
    public Map<String, Object> testAi(@RequestBody Ask a) {
        String q = Optional.ofNullable(a.text()).orElse("").trim();
        var ai = aiService.consult(q, Current.userOrNull(), "admin-ai-test", a.productId(), a.page());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("text", ai.text());
        r.put("products", ai.products());
        r.put("quick", ai.quick());
        if (ai.comparison() != null) r.put("comparison", ai.comparison());
        if (!ai.highlights().isEmpty()) r.put("highlights", ai.highlights());
        if (!ai.actions().isEmpty()) r.put("actions", ai.actions());
        if (!ai.commands().isEmpty()) r.put("commands", ai.commands());
        r.put("aiPowered", ai.aiPowered());
        r.put("modelUsed", ai.modelUsed());
        return r;
    }

    // ===== Shopping Agent: Tự điền thông tin & Đặt đơn trực tiếp trong chat =====
    @GetMapping("/api/public/bot/{session}/agent-prefill")
    @Transactional(readOnly = true)
    public Map<String, Object> agentPrefill(@PathVariable String session, @RequestParam(defaultValue = "0") long subtotal) {
        User u = Current.userOrNull();
        Address def = u == null ? null : addresses.findByUserIdOrderByIdDesc(u.id).stream()
                .sorted((a, b) -> Boolean.compare(b.isDefault, a.isDefault))
                .findFirst().orElse(null);

        String bestCode = null;
        long bestDisc = 0;
        if (subtotal > 0) {
            for (Promotion p : promos.findByActiveTrue()) {
                if (!p.isPublic || !p.isValidNow() || subtotal < p.minOrder) continue;
                long disc = orderService.discount(p, subtotal);
                if (disc > bestDisc) {
                    bestDisc = disc;
                    bestCode = p.code;
                }
            }
        }

        String fullLine = "";
        if (def != null) {
            fullLine = java.util.stream.Stream.of(def.line, def.ward, def.district)
                    .filter(x -> x != null && !x.isBlank())
                    .map(String::trim)
                    .collect(Collectors.joining(", "));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("loggedIn", u != null);
        out.put("buyerName", def != null && def.receiverName != null && !def.receiverName.isBlank() ? def.receiverName : (u != null ? u.fullName : ""));
        out.put("phone", def != null && def.phone != null && !def.phone.isBlank() ? def.phone : (u != null && u.phone != null ? u.phone : ""));
        out.put("email", u != null ? u.email : "");
        out.put("shippingAddress", fullLine);
        out.put("city", def != null && def.city != null && !def.city.isBlank() ? def.city : "TP. Hồ Chí Minh");
        out.put("points", u != null ? u.points : 0);
        out.put("bestPromoCode", bestCode);
        out.put("bestDiscount", bestDisc);
        out.put("freeShipFrom", com.ares.shop.service.OrderService.FREE_SHIP_FROM);
        return out;
    }

    public record AgentOrderReq(
            String buyerName,
            String phone,
            String email,
            String shippingAddress,
            String city,
            String note,
            String promoCode,
            String paymentMethod,
            List<com.ares.shop.service.OrderService.ItemReq> items
    ) {}

    @PostMapping("/api/public/bot/{session}/agent-order")
    @Transactional
    public Map<String, Object> agentOrder(@PathVariable String session, @RequestBody AgentOrderReq r) {
        if (r == null || r.items() == null || r.items().isEmpty()) throw ApiException.bad("Giỏ hàng đặt nhanh đang trống");
        String buyerName = Optional.ofNullable(r.buyerName()).orElse("").trim();
        String phone = Optional.ofNullable(r.phone()).orElse("").trim();
        String addr = Optional.ofNullable(r.shippingAddress()).orElse("").trim();
        if (buyerName.length() < 2) throw ApiException.bad("Vui lòng nhập họ tên người nhận");
        if (phone.length() < 8) throw ApiException.bad("Vui lòng nhập số điện thoại hợp lệ");
        if (addr.length() < 5) throw ApiException.bad("Vui lòng nhập địa chỉ giao hàng chi tiết");
        String city = (r.city() == null || r.city().isBlank()) ? "TP. Hồ Chí Minh" : r.city().trim();

        User u = Current.userOrNull();
        Enums.PaymentMethod pm = Enums.PaymentMethod.COD;
        if (u != null && r.paymentMethod() != null && !r.paymentMethod().isBlank()) {
            try { pm = Enums.PaymentMethod.valueOf(r.paymentMethod().trim().toUpperCase(Locale.ROOT)); } catch (Exception ignored) {}
        }

        String email = (r.email() != null && r.email().contains("@"))
                ? r.email().trim()
                : (u != null ? u.email : phone.replaceAll("\\D", "") + "@guest.ares.vn");

        var req = new com.ares.shop.service.OrderService.CheckoutReq(
                buyerName, phone, email, addr, city,
                (r.note() == null || r.note().isBlank()) ? "Đặt nhanh qua ARES AI Agent" : r.note().trim(),
                r.promoCode(), 0, pm, null, r.items(),
                false, null, "STANDARD", null, null, u == null, true, false
        );
        CustomerOrder o = orderService.place(u, req);

        BotLog l = new BotLog();
        l.session = session;
        l.userId = u == null ? null : u.id;
        l.question = "[Agent Order] " + buyerName + " · " + r.items().size() + " SP";
        l.intent = "agent-order";
        l.matched = true;
        l.modelUsed = "ARES Shopping Agent";
        l.answer = "Đơn hàng " + o.code + " · " + com.ares.shop.service.MailService.vnd(o.total);
        logs.save(l);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", o.code);
        res.put("status", o.status);
        res.put("paymentStatus", o.paymentStatus);
        res.put("paymentMethod", o.paymentMethod);
        res.put("subtotal", o.subtotal);
        res.put("discount", o.discount);
        res.put("shippingFee", o.shippingFee);
        res.put("total", o.total);
        res.put("etaFrom", o.etaFrom);
        res.put("etaTo", o.etaTo);
        res.put("items", o.items.stream().map(i -> i.quantity + " × " + i.productName).toList());
        if (u != null && o.paymentMethod == Enums.PaymentMethod.BANK_QR) {
            res.put("bank", paymentProps.bankInfo(o.code, o.total));
        }
        return res;
    }
}
