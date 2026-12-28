package com.rewardledger.wallet;

import com.rewardledger.common.BusinessException;
import com.rewardledger.common.ErrorCode;
import com.rewardledger.customer.Customer;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/** No setters: the balance can only change through methods that enforce the rules. */
@Entity
@Table(name = "wallets")
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    private long balance;
    private long lifetimePoints;

    protected Wallet() {
    }

    public Wallet(Customer customer) {
        this.customer = customer;
    }

    /** New points from a purchase. They also count towards the customer's tier. */
    public void earn(long points) {
        balance += points;
        lifetimePoints += points;
    }

    /** Points handed back after a cancelled claim. They were already counted towards the tier. */
    public void refund(long points) {
        balance += points;
    }

    public void spend(long points) {
        if (points > balance) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_POINTS,
                    "Need " + points + " points but the balance is " + balance);
        }
        balance -= points;
    }

    public Tier tier() {
        return Tier.forLifetimePoints(lifetimePoints);
    }

    public Long getId() {
        return id;
    }

    public long getBalance() {
        return balance;
    }

    public long getLifetimePoints() {
        return lifetimePoints;
    }
}
