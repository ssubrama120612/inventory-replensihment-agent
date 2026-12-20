package com.inventory.core.repository;

import com.inventory.core.entity.Inventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByProductId(Long productId);

    /** Reads the inventory row with SELECT ... FOR UPDATE so concurrent changes are serialised. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventory i where i.product.id = :productId")
    Optional<Inventory> findByProductIdForUpdate(@Param("productId") Long productId);

    @Query(value = "select i from Inventory i join i.product p "
            + "where p.active = true and i.availableQuantity < i.minimumStockLevel",
            countQuery = "select count(i) from Inventory i join i.product p "
                    + "where p.active = true and i.availableQuantity < i.minimumStockLevel")
    Page<Inventory> findLowStock(Pageable pageable);
}
