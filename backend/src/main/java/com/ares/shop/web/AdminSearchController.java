package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin")
public class AdminSearchController {
    private final OrderRepo orders;
    private final ProductRepo products;
    private final UserRepo users;
    private final TicketRepo tickets;
    private final AuctionRepo auctions;

    public AdminSearchController(OrderRepo orders, ProductRepo products, UserRepo users, TicketRepo tickets, AuctionRepo auctions) {
        this.orders = orders;
        this.products = products;
        this.users = users;
        this.tickets = tickets;
        this.auctions = auctions;
    }

    @GetMapping("/search")
    public Map<String, Object> search(@RequestParam(defaultValue = "") String q) {
        String raw = q == null ? "" : q.trim();
        if (raw.isEmpty()) {
            return Map.of("orders", List.of(), "products", List.of(), "customers", List.of(), "tickets", List.of(), "auctions", List.of());
        }
        String focus = "";
        String term = raw;
        if (raw.startsWith("#")) { focus = "orders"; term = raw.substring(1).trim(); }
        else if (raw.startsWith("@")) { focus = "customers"; term = raw.substring(1).trim(); }
        else if (raw.toUpperCase(Locale.ROOT).startsWith("SKU:")) { focus = "products"; term = raw.substring(4).trim(); }
        else if (raw.toUpperCase(Locale.ROOT).startsWith("HT")) { focus = "tickets"; }

        String low = term.toLowerCase(Locale.ROOT);
        int limit = focus.isEmpty() ? 5 : 8;

        List<Map<String, Object>> orderHits = (focus.isEmpty() || "orders".equals(focus))
                ? orders.findAll(PageRequest.of(0, 120, Sort.by("createdAt").descending())).stream()
                .filter(o -> contains(o.code, low) || contains(o.buyerName, low) || contains(o.phone, low) || contains(o.email, low))
                .limit(limit)
                .map(o -> Map.<String, Object>of(
                        "id", o.id, "code", o.code,
                        "buyerName", Objects.toString(o.buyerName, ""),
                        "phone", Objects.toString(o.phone, ""),
                        "total", o.total,
                        "status", o.status != null ? o.status.name() : "PENDING"
                )).toList()
                : List.of();

        List<Map<String, Object>> productHits = (focus.isEmpty() || "products".equals(focus))
                ? products.findAll(PageRequest.of(0, 120, Sort.by("id").descending())).stream()
                .filter(p -> contains(p.name, low) || contains(p.sku, low) || (p.brand != null && contains(p.brand.name, low)))
                .limit(limit)
                .map(p -> Map.<String, Object>of(
                        "id", p.id, "name", Objects.toString(p.name, ""),
                        "sku", Objects.toString(p.sku, ""),
                        "price", p.price, "stock", p.stock,
                        "image", p.images.isEmpty() ? "" : p.images.get(0)
                )).toList()
                : List.of();

        List<Map<String, Object>> customerHits = (focus.isEmpty() || "customers".equals(focus))
                ? users.findAll(PageRequest.of(0, 150, Sort.by("id").descending())).stream()
                .filter(u -> u.role == Enums.Role.USER && (contains(u.fullName, low) || contains(u.email, low) || contains(u.phone, low)))
                .limit(limit)
                .map(u -> Map.<String, Object>of(
                        "id", u.id, "fullName", Objects.toString(u.fullName, ""),
                        "email", Objects.toString(u.email, ""),
                        "phone", Objects.toString(u.phone, ""),
                        "tier", Objects.toString(u.tier, "Đồng")
                )).toList()
                : List.of();

        List<Map<String, Object>> ticketHits = (focus.isEmpty() || "tickets".equals(focus))
                ? tickets.findAllByOrderByUpdatedAtDesc().stream()
                .filter(t -> contains(t.code, low) || contains(t.subject, low))
                .limit(limit)
                .map(t -> Map.<String, Object>of(
                        "id", t.id, "code", Objects.toString(t.code, ""),
                        "subject", Objects.toString(t.subject, ""),
                        "status", t.status != null ? t.status.name() : "OPEN"
                )).toList()
                : List.of();

        List<Map<String, Object>> auctionHits = focus.isEmpty()
                ? auctions.findAll(Sort.by("id").descending()).stream()
                .filter(a -> contains(a.title, low) || contains(a.brandName, low))
                .limit(5)
                .map(a -> Map.<String, Object>of(
                        "id", a.id, "title", Objects.toString(a.title, ""),
                        "currentPrice", a.currentPrice,
                        "status", a.getStatus().name()
                )).toList()
                : List.of();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("orders", orderHits);
        out.put("products", productHits);
        out.put("customers", customerHits);
        out.put("tickets", ticketHits);
        out.put("auctions", auctionHits);
        return out;
    }

    private static boolean contains(String field, String low) {
        return field != null && field.toLowerCase(Locale.ROOT).contains(low);
    }
}
