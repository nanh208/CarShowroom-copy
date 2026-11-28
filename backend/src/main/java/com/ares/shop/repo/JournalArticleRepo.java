package com.ares.shop.repo;

import com.ares.shop.model.JournalArticle;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface JournalArticleRepo extends JpaRepository<JournalArticle, Long> {
    List<JournalArticle> findByPublishedTrueOrderByFeaturedDescCreatedAtDesc();
    List<JournalArticle> findAllByOrderByCreatedAtDesc();
    Optional<JournalArticle> findBySlugIgnoreCase(String slug);
}
