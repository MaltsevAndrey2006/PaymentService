package andrey.dev.paymentservice.repository;

import andrey.dev.paymentservice.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Page<Payment> findByUserId(Long userId, Pageable pageable);

    Page<Payment> findByOrderId(Long orderId, Pageable pageable);

    @Query(nativeQuery = true, value = "SELECT SUM(payment_amount) FROM payments WHERE user_id = :userId AND timestamp BETWEEN :start AND :end")
    BigDecimal sumByUserIdAndDateRange(@Param("userId") Long userId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query(nativeQuery = true, value = "SELECT SUM(payment_amount) FROM payments WHERE timestamp BETWEEN :start AND :end")
    BigDecimal sumDateRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

}
