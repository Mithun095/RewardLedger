package com.rewardledger.voucher;

import java.time.Instant;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface VoucherRepository extends JpaRepository<Voucher, Long> {

    Page<Voucher> findByActiveTrueAndExpiresAtAfterOrderById(Instant now, Pageable pageable);

    /** SELECT ... FOR UPDATE: the row lock that stops two customers taking the same last voucher. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Voucher v where v.id = :id")
    Optional<Voucher> findByIdForUpdate(Long id);
}
