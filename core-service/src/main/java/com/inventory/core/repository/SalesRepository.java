package com.inventory.core.repository;

import com.inventory.core.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

public interface SalesRepository extends JpaRepository<Sale, Long>, JpaSpecificationExecutor<Sale> {

    Optional<Sale> findBySaleReference(String saleReference);

    @Query("select sum(s.quantity) from Sale s where s.product.id = :productId and s.createdAt >= :since")
    Long sumQuantitySince(@Param("productId") Long productId, @Param("since") LocalDateTime since);

    @Query("select sum(s.totalAmount) from Sale s where s.product.id = :productId and s.createdAt >= :since")
    BigDecimal sumAmountSince(@Param("productId") Long productId, @Param("since") LocalDateTime since);
}
