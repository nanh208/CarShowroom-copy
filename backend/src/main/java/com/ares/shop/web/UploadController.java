package com.ares.shop.web;

import com.ares.shop.model.Enums;
import com.ares.shop.model.Product;
import com.ares.shop.repo.ProductRepo;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Stream;

/**
 * Quan ly tai len va thu vien hinh anh san pham, banner, danh gia tai /uploads/**.
 */
@RestController
public class UploadController {
    public static final Path DIR = Paths.get("uploads").toAbsolutePath();
    private static final Path META_FILE = DIR.resolve("_meta.json");
    private static final Set<String> OK = Set.of("jpg", "jpeg", "png", "webp", "gif", "svg");
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_INSTANT;

    private final ProductRepo products;
    private final ObjectMapper mapper;

    public UploadController(ProductRepo products, ObjectMapper mapper) {
        this.products = products;
        this.mapper = mapper;
    }

    private static void requireStaff() {
        var u = Current.user();
        if (u.role == Enums.Role.USER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Chỉ nhân viên hoặc quản trị viên được quản lý thư viện ảnh");
        }
    }

    private static String safeSlug(String rawName) {
        String base = rawName.contains(".") ? rawName.substring(0, rawName.lastIndexOf('.')) : rawName;
        String clean = Normalizer.normalize(base.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('đ', 'd')
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (clean.isEmpty()) clean = "img";
        if (clean.length() > 28) clean = clean.substring(0, 28);
        return clean + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private synchronized Map<String, Map<String, String>> readMeta() {
        try {
            if (!Files.exists(META_FILE)) return new LinkedHashMap<>();
            return mapper.readValue(Files.readString(META_FILE), new TypeReference<>() {});
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }

    private synchronized void writeMeta(String filename, String label, String category, String originalName) {
        try {
            Files.createDirectories(DIR);
            Map<String, Map<String, String>> all = readMeta();
            Map<String, String> entry = new LinkedHashMap<>();
            if (label != null && !label.isBlank()) entry.put("label", label.trim());
            if (category != null && !category.isBlank()) entry.put("category", category.trim());
            if (originalName != null && !originalName.isBlank()) entry.put("originalName", originalName);
            if (!entry.isEmpty()) {
                all.put(filename, entry);
                Files.writeString(META_FILE, mapper.writeValueAsString(all));
            }
        } catch (Exception ignored) {}
    }

    @GetMapping("/api/uploads")
    public List<Map<String, Object>> listMedia(@RequestParam(required = false) String q) {
        requireStaff();
        if (!Files.exists(DIR)) return List.of();
        Map<String, Map<String, String>> meta = readMeta();
        List<Map<String, Object>> res = new ArrayList<>();
        try (Stream<Path> stream = Files.list(DIR)) {
            stream.filter(Files::isRegularFile).forEach(p -> {
                String name = p.getFileName().toString();
                String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";
                if (!OK.contains(ext)) return;
                Map<String, String> mInfo = meta.getOrDefault(name, Map.of());
                String label = mInfo.getOrDefault("label", "");
                if (q != null && !q.isBlank()) {
                    String kw = q.trim().toLowerCase(Locale.ROOT);
                    if (!name.toLowerCase(Locale.ROOT).contains(kw) && !label.toLowerCase(Locale.ROOT).contains(kw)) return;
                }

                try {
                    BasicFileAttributes attrs = Files.readAttributes(p, BasicFileAttributes.class);
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("name", name);
                    m.put("url", "/uploads/" + name);
                    m.put("size", attrs.size());
                    m.put("ext", ext.toUpperCase());
                    m.put("lastModified", attrs.lastModifiedTime().toMillis());
                    m.put("updatedAt", ISO.format(attrs.lastModifiedTime().toInstant()));
                    if (!label.isEmpty()) m.put("label", label);
                    if (!mInfo.getOrDefault("category", "").isEmpty()) m.put("category", mInfo.get("category"));
                    res.add(m);
                } catch (Exception ignored) {}
            });
        } catch (IOException e) {
            throw ApiException.bad("Khong the doc thu muc anh: " + e.getMessage());
        }
        res.sort((a, b) -> Long.compare((Long) b.get("lastModified"), (Long) a.get("lastModified")));
        return res;
    }

    @GetMapping("/api/uploads/library")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> library(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String source
    ) {
        requireStaff();
        Map<String, Map<String, Object>> byUrl = new LinkedHashMap<>();
        for (Map<String, Object> up : listMedia(null)) {
            Map<String, Object> row = new LinkedHashMap<>(up);
            row.put("source", "UPLOAD");
            row.put("deletable", true);
            byUrl.put(String.valueOf(row.get("url")), row);
        }

        for (Product p : products.findAll()) {
            if (p.images == null) continue;
            for (String url : p.images) {
                if (url == null || url.isBlank()) continue;
                String cleanUrl = url.trim();
                Map<String, Object> existing = byUrl.get(cleanUrl);
                if (existing != null) {
                    existing.putIfAbsent("label", p.name);
                    existing.putIfAbsent("category", p.type);
                    existing.put("sku", p.sku);
                    existing.put("productId", p.id);
                    existing.put("productName", p.name);
                } else {
                    String fn = cleanUrl.contains("/") ? cleanUrl.substring(cleanUrl.lastIndexOf('/') + 1) : cleanUrl;
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("name", fn);
                    row.put("url", cleanUrl);
                    row.put("label", p.name);
                    row.put("sku", p.sku);
                    row.put("category", p.type);
                    row.put("productId", p.id);
                    row.put("productName", p.name);
                    row.put("size", 0L);
                    row.put("source", "PRODUCT");
                    row.put("deletable", cleanUrl.startsWith("/uploads/"));
                    row.put("lastModified", 0L);
                    row.put("updatedAt", p.createdAt != null ? p.createdAt.toString() : "");
                    byUrl.put(cleanUrl, row);
                }
            }
        }

        String kw = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        String src = source == null ? "" : source.trim().toUpperCase(Locale.ROOT);
        return byUrl.values().stream()
                .filter(row -> src.isEmpty() || "ALL".equals(src) || src.equalsIgnoreCase(String.valueOf(row.get("source"))))
                .filter(row -> {
                    if (kw.isEmpty()) return true;
                    String hay = (Objects.toString(row.get("name"), "") + " "
                            + Objects.toString(row.get("label"), "") + " "
                            + Objects.toString(row.get("productName"), "") + " "
                            + Objects.toString(row.get("sku"), "") + " "
                            + Objects.toString(row.get("category"), "")).toLowerCase(Locale.ROOT);
                    return hay.contains(kw);
                })
                .toList();
    }

    public record AssignMediaReq(Long productId, List<String> urls, Boolean asPrimary) {}

    @PostMapping("/api/uploads/assign-product")
    @Transactional
    public Map<String, Object> assignToProduct(@RequestBody AssignMediaReq req) {
        requireStaff();
        if (req == null || req.productId() == null || req.urls() == null || req.urls().isEmpty()) {
            throw ApiException.bad("Vui lòng chọn sản phẩm và ít nhất 1 hình ảnh");
        }
        Product p = products.findById(req.productId())
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy sản phẩm"));
        List<String> incoming = req.urls().stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).distinct().toList();
        if (incoming.isEmpty()) throw ApiException.bad("Danh sách ảnh không hợp lệ");
        if (p.images == null) p.images = new ArrayList<>();
        if (Boolean.TRUE.equals(req.asPrimary())) {
            List<String> merged = new ArrayList<>(incoming);
            for (String old : p.images) if (!merged.contains(old)) merged.add(old);
            p.images = merged;
        } else {
            for (String u : incoming) if (!p.images.contains(u)) p.images.add(u);
        }
        products.save(p);
        return Map.of("ok", true, "productId", p.id, "productName", p.name, "images", p.images);
    }

    @PostMapping("/api/uploads")
    public Map<String, String> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String label,
            @RequestParam(required = false) String category
    ) throws IOException {
        Current.user();
        if (file.isEmpty() || file.getSize() > 10 * 1024 * 1024) throw ApiException.bad("Anh toi da 10MB");
        String name = Optional.ofNullable(file.getOriginalFilename()).orElse("image.jpg");
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!OK.contains(ext)) throw ApiException.bad("Chi nhan dinh dang anh JPG, PNG, WEBP, GIF, SVG");
        Files.createDirectories(DIR);
        String fn = safeSlug(name) + "." + ext;
        file.transferTo(DIR.resolve(fn));
        writeMeta(fn, label, category, name);
        Map<String, String> out = new LinkedHashMap<>();
        out.put("url", "/uploads/" + fn);
        out.put("name", fn);
        out.put("originalName", name);
        if (label != null && !label.isBlank()) out.put("label", label.trim());
        if (category != null && !category.isBlank()) out.put("category", category.trim());
        return out;
    }

    @PostMapping("/api/uploads/batch")
    public List<Map<String, String>> uploadBatch(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam(required = false) String label,
            @RequestParam(required = false) String category
    ) throws IOException {
        Current.user();
        if (files == null || files.length == 0) throw ApiException.bad("Vui long chon it nhat 1 file anh");
        Files.createDirectories(DIR);
        List<Map<String, String>> list = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file.isEmpty()) continue;
            String name = Optional.ofNullable(file.getOriginalFilename()).orElse("image.jpg");
            String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";
            if (!OK.contains(ext)) continue;
            String fn = safeSlug(name) + "." + ext;
            file.transferTo(DIR.resolve(fn));
            writeMeta(fn, label, category, name);
            Map<String, String> item = new LinkedHashMap<>();
            item.put("url", "/uploads/" + fn);
            item.put("name", fn);
            item.put("originalName", name);
            if (label != null && !label.isBlank()) item.put("label", label.trim());
            if (category != null && !category.isBlank()) item.put("category", category.trim());
            list.add(item);
        }
        return list;
    }

    @DeleteMapping("/api/uploads/{filename}")
    public Map<String, Object> deleteImage(@PathVariable String filename) {
        requireStaff();
        if (filename == null || filename.isBlank() || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw ApiException.bad("Ten file khong hop le");
        }
        Path target = DIR.resolve(filename).normalize();
        if (!target.startsWith(DIR)) {
            throw ApiException.bad("Duong dan file khong hop le");
        }
        try {
            boolean deleted = Files.deleteIfExists(target);
            return Map.of("success", deleted, "filename", filename);
        } catch (IOException e) {
            throw ApiException.bad("Loi khi xoa anh: " + e.getMessage());
        }
    }
}
