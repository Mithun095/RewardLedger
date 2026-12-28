package com.rewardledger.customer;

import java.util.Locale;

import com.rewardledger.common.BusinessException;
import com.rewardledger.common.ErrorCode;
import com.rewardledger.wallet.Wallet;
import com.rewardledger.wallet.WalletRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customers;
    private final WalletRepository wallets;
    private final PasswordEncoder passwordEncoder;

    public CustomerService(CustomerRepository customers, WalletRepository wallets, PasswordEncoder passwordEncoder) {
        this.customers = customers;
        this.wallets = wallets;
        this.passwordEncoder = passwordEncoder;
    }

    /** Creates the customer and their empty wallet together: both are saved or neither is. */
    @Transactional
    public CustomerResponse register(RegisterRequest request) {
        String email = request.email().toLowerCase(Locale.ROOT);
        if (customers.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_REGISTERED, "Email is already registered");
        }
        String passwordHash = passwordEncoder.encode(request.password());
        Customer customer = customers.save(new Customer(request.name(), email, passwordHash));
        wallets.save(new Wallet(customer));
        return CustomerResponse.from(customer);
    }

    public Customer getByEmail(String email) {
        return customers.findByEmail(email).orElseThrow(() -> BusinessException.notFound("Customer"));
    }
}
