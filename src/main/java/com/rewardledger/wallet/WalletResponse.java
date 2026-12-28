package com.rewardledger.wallet;

public record WalletResponse(long balance, long lifetimePoints, Tier tier) {

    static WalletResponse from(Wallet wallet) {
        return new WalletResponse(wallet.getBalance(), wallet.getLifetimePoints(), wallet.tier());
    }
}
