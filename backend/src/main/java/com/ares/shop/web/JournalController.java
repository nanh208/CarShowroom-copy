package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.*;

/** Public magazine and editorial CMS. */
@RestController
public class JournalController {
    private final JournalArticleRepo articles;
    private final JournalCommentRepo comments;
    private final ProductRepo products;

    public JournalController(JournalArticleRepo articles, JournalCommentRepo comments, ProductRepo products) {
        this.articles = articles;
        this.comments = comments;
        this.products = products;
    }

    @GetMapping("/api/public/journal")
    public List<Map<String, Object>> listPublic(@RequestParam(required = false) String category, @RequestParam(required = false) String q) {
        String cat = category != null ? category.trim().toUpperCase() : "";
        String kw = q != null ? q.trim().toLowerCase() : "";
        return articles.findByPublishedTrueOrderByFeaturedDescCreatedAtDesc().stream()
                .filter(a -> cat.isEmpty() || "ALL".equals(cat) || cat.equalsIgnoreCase(a.category))
                .filter(a -> kw.isEmpty() || (Objects.toString(a.title, "") + " " + Objects.toString(a.excerpt, "")).toLowerCase().contains(kw))
                .map(a -> toDto(a, false))
                .toList();
    }

    @GetMapping("/api/public/journal/{slug}")
    @Transactional
    public Map<String, Object> getBySlug(@PathVariable String slug) {
        JournalArticle a = publishedArticle(slug);
        a.viewsCount += 1;
        articles.save(a);
        Map<String, Object> result = toDto(a, true);
        List<JournalArticle> otherArticles = articles.findByPublishedTrueOrderByFeaturedDescCreatedAtDesc()
                .stream().filter(other -> !Objects.equals(other.id, a.id)).toList();
        otherArticles.stream().filter(other -> a.issueNumber != null && a.issueNumber.equals(other.issueNumber))
                .findFirst().or(() -> otherArticles.stream().findFirst())
                .ifPresent(other -> result.put("nextArticle", Map.of("slug", other.slug, "title", other.title)));
        return result;
    }

    @PostMapping("/api/public/journal/{slug}/like")
    @Transactional
    public Map<String, Object> like(@PathVariable String slug) {
        JournalArticle a = publishedArticle(slug);
        a.likesCount += 1;
        articles.save(a);
        return Map.of("likesCount", a.likesCount);
    }

    public record CommentReq(String content) {}

    @PostMapping("/api/journal/{slug}/comments")
    @Transactional
    public JournalComment addComment(@PathVariable String slug, @RequestBody CommentReq r) {
        User me = Current.user();
        JournalArticle a = publishedArticle(slug);
        if (r.content() == null || r.content().isBlank()) throw ApiException.bad("Nội dung bình luận trống");
        JournalComment c = new JournalComment();
        c.articleId = a.id;
        c.userId = me.id;
        c.authorName = me.fullName;
        c.content = r.content().trim();
        return comments.save(c);
    }

    private JournalArticle publishedArticle(String slug) {
        return articles.findBySlugIgnoreCase(slug.trim()).filter(a -> a.published)
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy bài viết"));
    }

    @GetMapping("/api/admin/journal")
    public List<Map<String, Object>> adminList() {
        return articles.findAllByOrderByCreatedAtDesc().stream().map(a -> toDto(a, false)).toList();
    }

    @GetMapping("/api/admin/journal/{id}")
    public Map<String, Object> adminDetail(@PathVariable Long id) {
        JournalArticle article = articles.findById(id)
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy bài viết"));
        Map<String, Object> result = toDto(article, false);
        result.put("content", Objects.toString(article.content, ""));
        return result;
    }

    public record ArticleReq(String slug, String title, String category, String coverImage, String excerpt,
                             String content, String videoUrl, String authorName, String taggedProductIds,
                             Boolean published, Boolean featured, Integer issueNumber) {}

    @PostMapping("/api/admin/journal")
    @Transactional
    public Map<String, Object> adminCreate(@RequestBody ArticleReq r) {
        if (r.title() == null || r.title().isBlank()) throw ApiException.bad("Tiêu đề bài viết bắt buộc");
        JournalArticle a = new JournalArticle();
        applyReq(a, r);
        a.slug = uniqueSlug(r.slug() != null && !r.slug().isBlank() ? r.slug() : r.title(), null);
        return toDto(articles.save(a), false);
    }

    @PutMapping("/api/admin/journal/{id}")
    @Transactional
    public Map<String, Object> adminUpdate(@PathVariable Long id, @RequestBody ArticleReq r) {
        JournalArticle a = articles.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy bài viết"));
        if (r.title() == null || r.title().isBlank()) throw ApiException.bad("Tiêu đề bài viết bắt buộc");
        applyReq(a, r);
        if (r.slug() != null && !r.slug().isBlank()) a.slug = uniqueSlug(r.slug(), a.id);
        a.updatedAt = LocalDateTime.now();
        return toDto(articles.save(a), false);
    }

    @DeleteMapping("/api/admin/journal/{id}")
    @Transactional
    public Map<String, Object> adminDelete(@PathVariable Long id) {
        JournalArticle a = articles.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy bài viết"));
        comments.deleteAll(comments.findByArticleIdOrderByCreatedAtDesc(id));
        articles.delete(a);
        return Map.of("ok", true);
    }

    private void applyReq(JournalArticle a, ArticleReq r) {
        a.title = r.title().trim();
        if (a.title.length() > 220) throw ApiException.bad("Tiêu đề tối đa 220 ký tự");
        if (r.issueNumber() != null && r.issueNumber() < 1) throw ApiException.bad("Số báo phải lớn hơn 0");
        String category = Objects.toString(r.category(), "").trim().toUpperCase(Locale.ROOT);
        a.category = Set.of("REVIEW", "GUIDE", "UNBOXING", "NEWS", "CAR_STORIES", "COLLECTING", "CARE")
                .contains(category) ? category : "REVIEW";
        a.coverImage = r.coverImage() != null && !r.coverImage().isBlank() ? r.coverImage().trim() : "/images/catalog-v1/porsche-gt3rs.jpg";
        a.excerpt = Objects.toString(r.excerpt(), "").trim();
        a.content = Objects.toString(r.content(), "").trim();
        a.videoUrl = Objects.toString(r.videoUrl(), "").trim();
        a.authorName = r.authorName() != null && !r.authorName().isBlank() ? r.authorName().trim() : "Ban biên tập ARES";
        a.taggedProductIds = Objects.toString(r.taggedProductIds(), "").trim();
        boolean wasPublished = a.id != null && a.published;
        a.published = r.published() == null || r.published();
        if (a.published && a.content.isBlank()) throw ApiException.bad("Bài công khai cần có nội dung");
        if (a.published && a.publishedAt == null) a.publishedAt = wasPublished ? a.createdAt : LocalDateTime.now();
        a.issueNumber = r.issueNumber();
        a.featured = Boolean.TRUE.equals(r.featured());
    }

    private String uniqueSlug(String raw, Long ignoreId) {
        String base = Normalizer.normalize(raw.toLowerCase(Locale.ROOT).replace('đ', 'd'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (base.isBlank()) base = "bai-viet-" + System.currentTimeMillis();
        if (base.length() > 145) base = base.substring(0, 145).replaceAll("-$", "");
        String cand = base;
        int i = 2;
        while (articles.findBySlugIgnoreCase(cand).filter(ex -> !Objects.equals(ex.id, ignoreId)).isPresent()) {
            cand = base + "-" + (i++);
        }
        return cand;
    }

    private Map<String, Object> toDto(JournalArticle a, boolean includeDetails) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.id);
        m.put("slug", a.slug);
        m.put("title", a.title);
        m.put("category", a.category);
        m.put("coverImage", Objects.toString(a.coverImage, "/images/catalog-v1/porsche-gt3rs.jpg"));
        m.put("excerpt", Objects.toString(a.excerpt, ""));
        m.put("authorName", Objects.toString(a.authorName, "Ban biên tập ARES"));
        m.put("videoUrl", Objects.toString(a.videoUrl, ""));
        m.put("taggedProductIds", Objects.toString(a.taggedProductIds, ""));
        m.put("viewsCount", a.viewsCount);
        m.put("likesCount", a.likesCount);
        m.put("published", a.published);
        m.put("featured", a.featured);
        m.put("issueNumber", a.issueNumber);
        m.put("publishedAt", a.publishedAt == null ? a.createdAt : a.publishedAt);
        String body = Objects.toString(a.content, "").trim();
        m.put("readingMinutes", body.isEmpty() ? 1 : Math.max(1, (body.split("\\s+").length + 199) / 200));
        m.put("createdAt", a.createdAt);
        if (includeDetails) {
            m.put("content", Objects.toString(a.content, ""));
            List<Map<String, Object>> tagged = new ArrayList<>();
            if (a.taggedProductIds != null && !a.taggedProductIds.isBlank()) {
                for (String tok : a.taggedProductIds.split(",")) {
                    try {
                        long pid = Long.parseLong(tok.trim());
                        products.findById(pid).ifPresent(p -> {
                            Map<String, Object> pm = new LinkedHashMap<>();
                            pm.put("id", p.id);
                            pm.put("name", p.name);
                            pm.put("price", p.price);
                            pm.put("stock", p.stock);
                            pm.put("scale", Objects.toString(p.scale, ""));
                            pm.put("image", !p.images.isEmpty() ? p.images.get(0) : "/images/logo-mark.png");
                            tagged.add(pm);
                        });
                    } catch (NumberFormatException ignored) {}
                }
            }
            m.put("taggedProducts", tagged);
            m.put("comments", comments.findByArticleIdOrderByCreatedAtDesc(a.id));
        }
        return m;
    }
}
