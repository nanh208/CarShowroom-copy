package com.ares.shop.repo;

import com.ares.shop.model.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.*;

public interface OrderRepo extends JpaRepository<CustomerOrder, Long> {
    List<CustomerOrder> findByUserIdOrderByCreatedAtDesc(Long uid);
    List<CustomerOrder> findAllByOrderByCreatedAtDesc();
    @Query("select o from CustomerOrder o order by o.createdAt desc")
    List<CustomerOrder> findRecentOrders(Pageable pageable);
    List<CustomerOrder> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(LocalDateTime from, LocalDateTime to);
    @Query("select o from CustomerOrder o where o.status <> :excluded and (o.createdAt is null or o.createdAt >= :cutoff)")
    List<CustomerOrder> findRecentActiveOrders(@Param("excluded") Enums.OrderStatus excluded, @Param("cutoff") LocalDateTime cutoff);
    @Query("select o.phone, o.status, o.createdAt from CustomerOrder o where o.phone is not null and o.phone <> ''")
    List<Object[]> findPhoneOrderSignals();
    @Query("select o from CustomerOrder o where o.status <> com.ares.shop.model.Enums$OrderStatus.CANCELLED "
            + "and o.paymentStatus <> com.ares.shop.model.Enums$PaymentStatus.PAID "
            + "and o.transactionRef is not null "
            + "and (o.transactionRef like 'ZALOPAY-PENDING:%' or o.transactionRef like 'MOMO-PENDING:%' or o.transactionRef like 'ONEPAY-PENDING:%') "
            + "and (o.createdAt is null or o.createdAt >= :cutoff) order by o.createdAt desc")
    List<CustomerOrder> findPendingGatewayOrders(@Param("cutoff") LocalDateTime cutoff);
    Optional<CustomerOrder> findByCode(String c);
    /** Khoá dòng đơn hàng khi xác nhận thanh toán từ webhook/IPN (tránh 2 giao dịch cùng cộng tiền). */
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from CustomerOrder o where o.code = :code")
    Optional<CustomerOrder> lockByCode(@org.springframework.data.repository.query.Param("code") String code);
    List<CustomerOrder> findByChannelOrderByCreatedAtDesc(String channel);
    List<CustomerOrder> findByStaffIdOrderByCreatedAtDesc(Long staffId);
    List<CustomerOrder> findByShiftIdOrderByCreatedAtDesc(Long shiftId);
}
