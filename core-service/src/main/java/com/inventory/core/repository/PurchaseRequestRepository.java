package com.inventory.core.repository;

import com.inventory.core.entity.PurchaseRequest;
import com.inventory.common.enums.PurchaseStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface PurchaseRequestRepository
        extends JpaRepository<PurchaseRequest, Long>, JpaSpecificationExecutor<PurchaseRequest> {

    Optional<PurchaseRequest> findFirstByProductIdAndStatusIn(Long productId, Collection<PurchaseStatus> statuses);

    Optional<PurchaseRequest> findFirstByProductIdAndStatusInAndIdNot(Long productId,
                                                                      Collection<PurchaseStatus> statuses,
                                                                      Long id);

    /** Locks the purchase request row so status changes (submit / receive / cancel) are serialised. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select pr from PurchaseRequest pr where pr.id = :id")
    Optional<PurchaseRequest> findByIdForUpdate(@Param("id") Long id);
}
