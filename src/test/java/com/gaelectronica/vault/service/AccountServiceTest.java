package com.gaelectronica.vault.service;

import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AccountService accountService;

    @Test
    void createAccountForUser_shouldCreateAccountWithCorrectProperties() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setId(1L);

        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> {
            Account account = invocation.getArgument(0);
            account.setId(1L);
            return account;
        });

        Account result = accountService.createAccountForUser(user);

        assertThat(result).isNotNull();
        assertThat(result.getAccountNumber()).hasSize(12);
        assertThat(result.getAccountNumber()).matches("[0-9]{12}");
        assertThat(result.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.getStatus()).isEqualTo("ACTIVE");
        assertThat(result.getUser()).isEqualTo(user);

        verify(accountRepository, times(1)).save(any(Account.class));
    }

    @Test
    void createAccountForUser_shouldGenerateUniqueAccountNumbers() {
        User user1 = new User("User 1", "user1@test.com", "hash1");
        User user2 = new User("User 2", "user2@test.com", "hash2");

        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Account account1 = accountService.createAccountForUser(user1);
        Account account2 = accountService.createAccountForUser(user2);

        assertThat(account1.getAccountNumber()).isNotEqualTo(account2.getAccountNumber());
    }

    @Test
    void findById_shouldReturnAccountWhenExists() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        Account account = new Account("123456789012", user);
        account.setId(1L);

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        Optional<Account> result = accountService.findById(1L);

        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(account);
    }

    @Test
    void findById_shouldReturnEmptyWhenNotFound() {
        when(accountRepository.findById(999L)).thenReturn(Optional.empty());

        Optional<Account> result = accountService.findById(999L);

        assertThat(result).isEmpty();
    }

    @Test
    void save_shouldCallRepository() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        Account account = new Account("123456789012", user);

        when(accountRepository.save(any(Account.class))).thenReturn(account);

        Account result = accountService.save(account);

        assertThat(result).isEqualTo(account);
        verify(accountRepository, times(1)).save(account);
    }
}
