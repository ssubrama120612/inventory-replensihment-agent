package com.inventory.core.repository;

import com.inventory.core.entity.SupplierProduct;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SupplierProductRepository
        extends JpaRepository<SupplierProduct, Long>, JpaSpecificationExecutor<SupplierProduct> {

    Optional<SupplierProduct> findBySupplierIdAndProductId(Long supplierId, Long productId);

    List<SupplierProduct> findBySupplierId(Long supplierId);

    /** Locks the row so two submissions cannot reserve the same supplier units twice. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select sp from SupplierProduct sp where sp.supplier.id = :supplierId and sp.product.id = :productId")
    Optional<SupplierProduct> findForUpdate(@Param("supplierId") Long supplierId, @Param("productId") Long productId);
}
