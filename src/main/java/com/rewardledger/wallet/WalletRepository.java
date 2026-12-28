package com.rewardledger.wallet;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

    Optional<Wallet> findByCustomerId(Long customerId);

    /** SELECT ... FOR UPDATE: other transactions wait here until this one commits or rolls back. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.customer.id = :customerId")
    Optional<Wallet> findByCustomerIdForUpdate(Long customerId);
}
