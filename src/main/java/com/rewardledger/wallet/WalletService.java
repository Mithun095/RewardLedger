package com.rewardledger.wallet;

import java.util.Locale;
import java.util.Optional;

import com.rewardledger.common.BusinessException;
import com.rewardledger.common.ErrorCode;
import com.rewardledger.customer.Customer;
import com.rewardledger.customer.CustomerService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WalletService {

    private final WalletRepository wallets;
    private final PointTransactionRepository transactions;
    private final CustomerService customerService;

    public WalletService(WalletRepository wallets, PointTransactionRepository transactions,
            CustomerService customerService) {
        this.wallets = wallets;
        this.transactions = transactions;
        this.customerService = customerService;
    }

    /**
     * Awards points for an order. Safe to retry: the same order id never earns points twice.
     * READ_COMMITTED makes the duplicate check see what other transactions committed while we waited for the lock.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResponse earnFromPurchase(PurchaseRequest request) {
        Customer customer = customerService.getByEmail(request.customerEmail().toLowerCase(Locale.ROOT));
        Wallet wallet = lockWallet(customer.getId());

        String reference = "ORDER:" + request.orderId();
        Optional<PointTransaction> existing = transactions.findByReference(reference);
        if (existing.isPresent()) {
            return replay(existing.get(), wallet);
        }

        long points = wallet.tier().pointsFor(request.amount());
        wallet.earn(points);
        return TransactionResponse.from(record(wallet, TransactionType.EARN, points, reference,
                "Purchase of " + request.amount().toPlainString()));
    }

    /** MANDATORY: spending points only makes sense inside the caller's transaction, never on its own. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void spend(Long customerId, long points, String reference, String description) {
        Wallet wallet = lockWallet(customerId);
        wallet.spend(points);
        record(wallet, TransactionType.CLAIM, -points, reference, description);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void refund(Long customerId, long points, String reference, String description) {
        Wallet wallet = lockWallet(customerId);
        wallet.refund(points);
        record(wallet, TransactionType.REFUND, points, reference, description);
    }

    @Transactional(readOnly = true)
    public WalletResponse getWallet(Long customerId) {
        return WalletResponse.from(findWallet(customerId));
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactions(Long customerId, int page, int size) {
        Wallet wallet = findWallet(customerId);
        return transactions.findByWalletIdOrderByIdDesc(wallet.getId(), PageRequest.of(page, size))
                .map(TransactionResponse::from);
    }

    /** MySQL's default REPEATABLE READ gives both queries the same snapshot, so the comparison is fair. */
    @Transactional(readOnly = true)
    public AuditResponse audit(Long customerId) {
        Wallet wallet = findWallet(customerId);
        long ledgerTotal = transactions.sumPoints(wallet.getId());
        return new AuditResponse(customerId, wallet.getBalance(), ledgerTotal, wallet.getBalance() == ledgerTotal);
    }

    private TransactionResponse replay(PointTransaction original, Wallet wallet) {
        if (!original.getWallet().getId().equals(wallet.getId())) {
            throw new BusinessException(ErrorCode.DUPLICATE_REFERENCE, "Order belongs to another customer");
        }
        return TransactionResponse.from(original);
    }

    private PointTransaction record(Wallet wallet, TransactionType type, long points, String reference,
            String description) {
        return transactions.save(new PointTransaction(wallet, type, points, reference, description));
    }

    private Wallet lockWallet(Long customerId) {
        return wallets.findByCustomerIdForUpdate(customerId).orElseThrow(() -> BusinessException.notFound("Wallet"));
    }

    private Wallet findWallet(Long customerId) {
        return wallets.findByCustomerId(customerId).orElseThrow(() -> BusinessException.notFound("Wallet"));
    }
}
