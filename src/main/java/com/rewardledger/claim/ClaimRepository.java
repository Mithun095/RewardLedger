package com.rewardledger.claim;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    Optional<Claim> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);

    long countByCustomerIdAndVoucherIdAndStatusNot(Long customerId, Long voucherId, ClaimStatus excluded);

    /** The entity graph loads each voucher in the same query, avoiding one extra query per claim (N+1). */
    @EntityGraph(attributePaths = "voucher")
    Page<Claim> findByCustomerIdOrderByIdDesc(Long customerId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Claim c where c.id = :id and c.customer.id = :customerId")
    Optional<Claim> findOwnedForUpdate(Long id, Long customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Claim c where c.code = :code")
    Optional<Claim> findByCodeForUpdate(String code);
}
