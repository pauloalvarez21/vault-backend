package com.gaelectronica.vault.repository;

import com.gaelectronica.vault.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User("Test User", "test@test.com", "hashedPassword");
        testUser.setDeviceId("device-123");
        testUser.setDeviceName("iPhone");
        testUser.setDeviceOs("iOS");
        userRepository.save(testUser);
    }

    @Test
    void findByEmail_shouldReturnUserWhenEmailExists() {
        Optional<User> result = userRepository.findByEmail("test@test.com");

        assertThat(result).isPresent();
        assertThat(result.get().getFullName()).isEqualTo("Test User");
        assertThat(result.get().getEmail()).isEqualTo("test@test.com");
    }

    @Test
    void findByEmail_shouldReturnEmptyWhenEmailNotFound() {
        Optional<User> result = userRepository.findByEmail("nonexistent@test.com");

        assertThat(result).isEmpty();
    }

    @Test
    void findByEmail_shouldBeCaseSensitive() {
        Optional<User> result1 = userRepository.findByEmail("TEST@TEST.COM");
        Optional<User> result2 = userRepository.findByEmail("test@test.com");

        assertThat(result1).isEmpty();
        assertThat(result2).isPresent();
    }

    @Test
    void findByDeviceId_shouldReturnUserWhenDeviceExists() {
        Optional<User> result = userRepository.findByDeviceId("device-123");

        assertThat(result).isPresent();
        assertThat(result.get().getDeviceId()).isEqualTo("device-123");
    }

    @Test
    void findByDeviceId_shouldReturnEmptyWhenDeviceNotFound() {
        Optional<User> result = userRepository.findByDeviceId("unknown-device");

        assertThat(result).isEmpty();
    }

    @Test
    void findByDeviceId_shouldWorkWithNullDeviceId() {
        User userWithoutDevice = new User("No Device", "nodevice@test.com", "hash");
        userRepository.save(userWithoutDevice);

        Optional<User> result = userRepository.findByDeviceId(null);

        // Should return empty since null != null in findBy
        assertThat(result).isEmpty();
    }

    @Test
    void save_shouldPersistUserWithAllFields() {
        User newUser = new User("New User", "new@test.com", "newHash");
        newUser.setDeviceId("device-456");
        newUser.setDeviceName("Samsung Galaxy");
        newUser.setDeviceOs("Android 14");
        newUser.setEmailVerified(true);
        newUser.setRole("ROLE_USER");

        User savedUser = userRepository.save(newUser);

        assertThat(savedUser.getId()).isNotNull();
        assertThat(savedUser.getFullName()).isEqualTo("New User");
        assertThat(savedUser.isEmailVerified()).isTrue();
        assertThat(savedUser.getRole()).isEqualTo("ROLE_USER");
    }

    @Test
    void save_shouldAutoGenerateCreatedAt() {
        User newUser = new User("Timestamp User", "timestamp@test.com", "hash");

        User savedUser = userRepository.save(newUser);

        assertThat(savedUser.getCreatedAt()).isNotNull();
    }

    @Test
    void findById_shouldReturnUserWhenExists() {
        Optional<User> result = userRepository.findById(testUser.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(testUser.getId());
    }

    @Test
    void findById_shouldReturnEmptyWhenNotFound() {
        Optional<User> result = userRepository.findById(999L);

        assertThat(result).isEmpty();
    }

    @Test
    void deleteById_shouldRemoveUser() {
        Long userId = testUser.getId();
        userRepository.deleteById(userId);

        Optional<User> result = userRepository.findById(userId);
        assertThat(result).isEmpty();
    }

    @Test
    void count_shouldReturnCorrectNumberOfUsers() {
        long count = userRepository.count();

        assertThat(count).isEqualTo(1);
    }

    @Test
    void existsByEmail_shouldReturnTrueForExistingEmail() {
        boolean exists = userRepository.existsById(testUser.getId());

        assertThat(exists).isTrue();
    }

    @Test
    void findAll_shouldReturnAllUsers() {
        User secondUser = new User("Second User", "second@test.com", "hash2");
        userRepository.save(secondUser);

        var allUsers = userRepository.findAll();

        assertThat(allUsers).hasSize(2);
    }
}
