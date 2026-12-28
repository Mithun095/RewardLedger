package com.rewardledger.wallet;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PointTransactionRepository extends JpaRepository<PointTransaction, Long> {

    Optional<PointTransaction> findByReference(String reference);

    Page<PointTransaction> findByWalletIdOrderByIdDesc(Long walletId, Pageable pageable);

    @Query("select coalesce(sum(t.points), 0) from PointTransaction t where t.wallet.id = :walletId")
    long sumPoints(Long walletId);
}
