package com.gaelectronica.vault.config;

import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.Transaction;
import com.gaelectronica.vault.model.TransactionType;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.AccountRepository;
import com.gaelectronica.vault.repository.TransactionRepository;
import com.gaelectronica.vault.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;

@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner initData(UserRepository userRepository,
                               AccountRepository accountRepository,
                               TransactionRepository transactionRepository,
                               PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepository.count() == 0) {
                log.info("🌱 Creando usuarios de prueba...");

                // Usuario 1
                User user1 = new User("Carlos Méndez", "carlos@test.com", passwordEncoder.encode("123456"));
                user1.setDeviceId("device-001");
                user1.setDeviceName("iPhone 15");
                user1.setDeviceOs("iOS");
                user1.setEmailVerified(true); // Test users are pre-verified
                userRepository.save(user1);

                Account account1 = new Account("0010000001", user1);
                account1.setBalance(new BigDecimal("2500.75"));
                account1.setStatus("ACTIVE");
                accountRepository.save(account1);

                // Transacciones de prueba para Usuario 1
                Transaction t1 = new Transaction(account1, TransactionType.CREDIT, new BigDecimal("3000.00"), new BigDecimal("3000.00"), "Depósito inicial");
                Transaction t2 = new Transaction(account1, TransactionType.DEBIT, new BigDecimal("500.00"), new BigDecimal("2500.00"), "Pago de servicios");
                Transaction t3 = new Transaction(account1, TransactionType.CREDIT, new BigDecimal("0.75"), new BigDecimal("2500.75"), "Intereses ganados");
                transactionRepository.save(t1);
                transactionRepository.save(t2);
                transactionRepository.save(t3);

                log.info("✅ Usuario 1: email=carlos@test.com | password=123456 | balance=2500.75 | transacciones=3");

                // Usuario 2
                User user2 = new User("Ana López", "ana@test.com", passwordEncoder.encode("123456"));
                user2.setDeviceId("device-002");
                user2.setDeviceName("Samsung S24");
                user2.setDeviceOs("Android");
                user2.setEmailVerified(true); // Test users are pre-verified
                userRepository.save(user2);

                Account account2 = new Account("0010000002", user2);
                account2.setBalance(new BigDecimal("150.00"));
                account2.setStatus("ACTIVE");
                accountRepository.save(account2);

                // Transacciones de prueba para Usuario 2
                Transaction t4 = new Transaction(account2, TransactionType.CREDIT, new BigDecimal("200.00"), new BigDecimal("200.00"), "Depósito inicial");
                Transaction t5 = new Transaction(account2, TransactionType.DEBIT, new BigDecimal("50.00"), new BigDecimal("150.00"), "Compra en tienda");
                transactionRepository.save(t4);
                transactionRepository.save(t5);

                log.info("✅ Usuario 2: email=ana@test.com | password=123456 | balance=150.00 | transacciones=2");
                log.info("🎉 Datos de prueba creados correctamente");
            }
        };
    }
}
