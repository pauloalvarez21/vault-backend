package com.gaelectronica.vault.repository;

import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.Transaction;
import com.gaelectronica.vault.model.TransactionType;
import com.gaelectronica.vault.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class TransactionRepositoryTest {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private UserRepository userRepository;

    private Account testAccount;

    @BeforeEach
    void setUp() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        userRepository.save(user);

        testAccount = new Account("123456789012", user);
        testAccount.setBalance(new BigDecimal("1000.00"));
        testAccount.setStatus("ACTIVE");
        accountRepository.save(testAccount);

        user.setAccount(testAccount);
        userRepository.save(user);

        // Create some transactions
        Transaction tx1 = new Transaction(testAccount, TransactionType.CREDIT, new BigDecimal("500.00"), new BigDecimal("1500.00"), "Deposit");
        Transaction tx2 = new Transaction(testAccount, TransactionType.DEBIT, new BigDecimal("200.00"), new BigDecimal("1300.00"), "Withdrawal");
        Transaction tx3 = new Transaction(testAccount, TransactionType.CREDIT, new BigDecimal("100.00"), new BigDecimal("1400.00"), "Transfer abc12345 - Payment");

        transactionRepository.saveAll(List.of(tx1, tx2, tx3));
    }

    @Test
    void findByAccountOrderByCreatedAtDesc_shouldReturnAllTransactions() {
        List<Transaction> result = transactionRepository.findByAccountOrderByCreatedAtDesc(testAccount);

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getCreatedAt()).isAfterOrEqualTo(result.get(1).getCreatedAt());
        assertThat(result.get(1).getCreatedAt()).isAfterOrEqualTo(result.get(2).getCreatedAt());
    }

    @Test
    void findByAccountOrderByCreatedAtDesc_shouldReturnEmptyForNoTransactions() {
        User newUser = new User("No Tx User", "notx@test.com", "hash");
        userRepository.save(newUser);

        Account newAccount = new Account("999888777666", newUser);
        newAccount.setBalance(BigDecimal.ZERO);
        newAccount.setStatus("ACTIVE");
        accountRepository.save(newAccount);

        List<Transaction> result = transactionRepository.findByAccountOrderByCreatedAtDesc(newAccount);

        assertThat(result).isEmpty();
    }

    @Test
    void findByAccountOrderByCreatedAtDesc_withPageable_shouldReturnPagedResults() {
        Pageable pageable = PageRequest.of(0, 2);
        Page<Transaction> result = transactionRepository.findByAccountOrderByCreatedAtDesc(testAccount, pageable);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getTotalPages()).isEqualTo(2);
    }

    @Test
    void findByAccountOrderByCreatedAtDesc_withPageable_shouldReturnSecondPage() {
        Pageable pageable = PageRequest.of(1, 2);
        Page<Transaction> result = transactionRepository.findByAccountOrderByCreatedAtDesc(testAccount, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getNumber()).isEqualTo(1);
    }

    @Test
    void findByAccountOrderByCreatedAtDesc_withPageableAndSort_shouldRespectSorting() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("amount").descending());
        Page<Transaction> result = transactionRepository.findByAccountOrderByCreatedAtDesc(testAccount, pageable);

        assertThat(result.getContent()).hasSize(3);
        // Note: The repository method overrides sorting with createdAt DESC
        assertThat(result.getContent().get(0).getCreatedAt())
                .isAfterOrEqualTo(result.getContent().get(1).getCreatedAt());
    }

    @Test
    void findByAccountOrderByCreatedAtDesc_shouldIncludeTransactionDetails() {
        List<Transaction> result = transactionRepository.findByAccountOrderByCreatedAtDesc(testAccount);

        Transaction firstTx = result.get(0);
        assertThat(firstTx.getType()).isNotNull();
        assertThat(firstTx.getAmount()).isNotNull();
        assertThat(firstTx.getBalanceAfter()).isNotNull();
        assertThat(firstTx.getDescription()).isNotNull();
        assertThat(firstTx.getCreatedAt()).isNotNull();
    }

    @Test
    void findByAccountOrderByCreatedAtDesc_shouldFilterByAccount() {
        // Create another account with its own transactions
        User anotherUser = new User("Another User", "another@test.com", "hash");
        userRepository.save(anotherUser);

        Account anotherAccount = new Account("111222333444", anotherUser);
        anotherAccount.setBalance(new BigDecimal("500.00"));
        anotherAccount.setStatus("ACTIVE");
        accountRepository.save(anotherAccount);

        Transaction otherTx = new Transaction(anotherAccount, TransactionType.CREDIT, new BigDecimal("999.99"), new BigDecimal("1499.99"), "Other account tx");
        transactionRepository.save(otherTx);

        List<Transaction> result = transactionRepository.findByAccountOrderByCreatedAtDesc(testAccount);

        assertThat(result).hasSize(3);
        assertThat(result).noneMatch(tx -> tx.getAmount().compareTo(new BigDecimal("999.99")) == 0);
    }

    @Test
    void save_shouldPersistTransactionWithAllFields() {
        Transaction newTx = new Transaction(
                testAccount,
                TransactionType.DEBIT,
                new BigDecimal("50.00"),
                new BigDecimal("950.00"),
                "Test transaction"
        );

        Transaction savedTx = transactionRepository.save(newTx);

        assertThat(savedTx.getId()).isNotNull();
        assertThat(savedTx.getAccount()).isEqualTo(testAccount);
        assertThat(savedTx.getType()).isEqualTo(TransactionType.DEBIT);
        assertThat(savedTx.getAmount()).isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(savedTx.getBalanceAfter()).isEqualByComparingTo(new BigDecimal("950.00"));
        assertThat(savedTx.getDescription()).isEqualTo("Test transaction");
    }

    @Test
    void findById_shouldReturnTransactionWithAccount() {
        List<Transaction> allTxs = transactionRepository.findByAccountOrderByCreatedAtDesc(testAccount);
        Long txId = allTxs.get(0).getId();

        var result = transactionRepository.findById(txId);

        assertThat(result).isPresent();
        assertThat(result.get().getAccount()).isNotNull();
        assertThat(result.get().getAccount().getAccountNumber()).isEqualTo("123456789012");
    }

    @Test
    void count_shouldReturnCorrectNumberOfTransactions() {
        long count = transactionRepository.count();

        assertThat(count).isEqualTo(3);
    }

    @Test
    void findAll_shouldReturnAllTransactions() {
        List<Transaction> allTxs = transactionRepository.findAll();

        assertThat(allTxs).hasSize(3);
    }

    @Test
    void deleteById_shouldRemoveTransaction() {
        List<Transaction> allTxs = transactionRepository.findByAccountOrderByCreatedAtDesc(testAccount);
        Long txId = allTxs.get(0).getId();

        transactionRepository.deleteById(txId);

        assertThat(transactionRepository.findById(txId)).isEmpty();
        assertThat(transactionRepository.count()).isEqualTo(2);
    }
}
