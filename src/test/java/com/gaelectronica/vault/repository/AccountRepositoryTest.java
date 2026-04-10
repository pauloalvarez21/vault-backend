package com.gaelectronica.vault.repository;

import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class AccountRepositoryTest {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private UserRepository userRepository;

    private User testUser;
    private Account testAccount;

    @BeforeEach
    void setUp() {
        testUser = new User("Test User", "test@test.com", "hashedPassword");
        userRepository.save(testUser);

        testAccount = new Account("123456789012", testUser);
        testAccount.setBalance(new BigDecimal("1000.50"));
        testAccount.setStatus("ACTIVE");
        accountRepository.save(testAccount);

        testUser.setAccount(testAccount);
        userRepository.save(testUser);
    }

    @Test
    void findByAccountNumber_shouldReturnAccountWhenExists() {
        Optional<Account> result = accountRepository.findByAccountNumber("123456789012");

        assertThat(result).isPresent();
        assertThat(result.get().getAccountNumber()).isEqualTo("123456789012");
        assertThat(result.get().getBalance()).isEqualByComparingTo(new BigDecimal("1000.50"));
        assertThat(result.get().getUser().getEmail()).isEqualTo("test@test.com");
    }

    @Test
    void findByAccountNumber_shouldReturnEmptyWhenNotFound() {
        Optional<Account> result = accountRepository.findByAccountNumber("999999999999");

        assertThat(result).isEmpty();
    }

    @Test
    void findByIdAndUserId_shouldReturnAccountWhenBothMatch() {
        Optional<Account> result = accountRepository.findByIdAndUserId(testAccount.getId(), testUser.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(testAccount.getId());
        assertThat(result.get().getUser().getId()).isEqualTo(testUser.getId());
    }

    @Test
    void findByIdAndUserId_shouldReturnEmptyWhenUserIdDoesNotMatch() {
        Optional<Account> result = accountRepository.findByIdAndUserId(testAccount.getId(), 999L);

        assertThat(result).isEmpty();
    }

    @Test
    void findByIdAndUserId_shouldReturnEmptyWhenAccountNotFound() {
        Optional<Account> result = accountRepository.findByIdAndUserId(999L, testUser.getId());

        assertThat(result).isEmpty();
    }

    @Test
    void save_shouldPersistAccountWithAllFields() {
        User newUser = new User("Another User", "another@test.com", "hash");
        userRepository.save(newUser);

        Account newAccount = new Account("987654321098", newUser);
        newAccount.setBalance(BigDecimal.ZERO);
        newAccount.setStatus("ACTIVE");

        Account savedAccount = accountRepository.save(newAccount);

        assertThat(savedAccount.getId()).isNotNull();
        assertThat(savedAccount.getAccountNumber()).isEqualTo("987654321098");
        assertThat(savedAccount.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(savedAccount.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void save_shouldUpdateAccountBalance() {
        testAccount.setBalance(new BigDecimal("2000.00"));
        accountRepository.save(testAccount);

        Optional<Account> result = accountRepository.findById(testAccount.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getBalance()).isEqualByComparingTo(new BigDecimal("2000.00"));
    }

    @Test
    void save_shouldUpdateAccountStatus() {
        testAccount.setStatus("FROZEN");
        accountRepository.save(testAccount);

        Optional<Account> result = accountRepository.findById(testAccount.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getStatus()).isEqualTo("FROZEN");
    }

    @Test
    void deleteById_shouldRemoveAccount() {
        Long accountId = testAccount.getId();
        accountRepository.deleteById(accountId);

        Optional<Account> result = accountRepository.findById(accountId);
        assertThat(result).isEmpty();
    }

    @Test
    void findById_shouldReturnAccountWithUser() {
        Optional<Account> result = accountRepository.findById(testAccount.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getUser()).isNotNull();
        assertThat(result.get().getUser().getFullName()).isEqualTo("Test User");
    }

    @Test
    void count_shouldReturnCorrectNumberOfAccounts() {
        long count = accountRepository.count();

        assertThat(count).isEqualTo(1);
    }

    @Test
    void findAll_shouldReturnAllAccounts() {
        User secondUser = new User("Second User", "second@test.com", "hash2");
        userRepository.save(secondUser);

        Account secondAccount = new Account("111222333444", secondUser);
        secondAccount.setBalance(new BigDecimal("500.00"));
        secondAccount.setStatus("ACTIVE");
        accountRepository.save(secondAccount);

        var allAccounts = accountRepository.findAll();

        assertThat(allAccounts).hasSize(2);
    }
}
