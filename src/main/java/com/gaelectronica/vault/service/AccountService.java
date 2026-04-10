package com.gaelectronica.vault.service;

import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.AccountRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    public Account createAccountForUser(User user) {
        String accountNumber = generateAccountNumber();
        Account account = new Account(accountNumber, user);
        account.setBalance(BigDecimal.ZERO);
        account.setStatus("ACTIVE");
        return accountRepository.save(account);
    }

    public Optional<Account> findById(Long id) {
        return accountRepository.findById(id);
    }

    @Transactional
    public Account save(Account account) {
        return accountRepository.save(account);
    }

    private String generateAccountNumber() {
        String raw = UUID.randomUUID().toString().replaceAll("[^0-9]", "");
        return raw.substring(0, 12);
    }
}
