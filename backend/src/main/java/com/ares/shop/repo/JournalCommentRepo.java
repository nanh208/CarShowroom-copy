package com.ares.shop.repo;

import com.ares.shop.model.JournalComment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface JournalCommentRepo extends JpaRepository<JournalComment, Long> {
    List<JournalComment> findByArticleIdOrderByCreatedAtDesc(Long articleId);
}
