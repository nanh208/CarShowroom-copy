package com.ares.shop.repo;
import com.ares.shop.model.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface ProductRepo extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);
    List<Product> findTop8ByActiveTrueOrderBySoldDesc(); List<Product> findTop8ByActiveTrueAndIsNewTrueOrderByCreatedAtDesc(); List<Product> findTop4ByBrandIdAndIdNotAndActiveTrue(Long b, Long id); List<Product> findByActiveTrueAndStockLessThanEqualOrderByStockAsc(int s);
    List<Product> findByActiveTrueOrderBySoldDesc();
    @Query("select distinct p.scale from Product p where p.active = true and p.scale is not null")
    List<String> findDistinctActiveScales();
}
