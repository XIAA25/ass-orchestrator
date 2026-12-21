package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ass.domain.user.Role;
import com.ass.domain.user.User;
import com.ass.domain.user.UserBuilder;
import com.ass.domain.user.UserRegistrationBuilder;
import com.ass.exceptions.UsernameAlreadyTakenException;
import com.ass.genericrepositories.UserCoreRepository;
import com.ass.services.UserService;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class UserRegistrationConcurrencyIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private UserCoreRepository userCoreRepository;

    @Autowired
    private UserService userService;

    @Test
    void uniqueIndexRejectsACaseInsensitiveDuplicateAndIsTranslated() {
        // The repository does not check first, so this exercises the database safety net directly.
        userCoreRepository.create(user("Racer"), "hash");

        assertThatThrownBy(() -> userCoreRepository.create(user("racer"), "hash"))
                .isInstanceOf(UsernameAlreadyTakenException.class);
    }

    @Test
    void concurrentRegistrationsOfOneUsernameCreateExactlyOneUser() throws Exception {
        int attempts = 4;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<User>> results = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(attempts)) {
            for (int attempt = 0; attempt < attempts; attempt++) {
                String username = attempt % 2 == 0 ? "racer" : "RACER";
                Callable<User> registration = () -> {
                    start.await();
                    return userService.registerPlayer(UserRegistrationBuilder.builder()
                            .username(username)
                            .password("correct-horse")
                            .build());
                };
                results.add(executor.submit(registration));
            }
            start.countDown();

            int created = 0;
            int rejected = 0;
            for (Future<User> result : results) {
                try {
                    result.get();
                    created++;
                } catch (ExecutionException e) {
                    assertThat(e.getCause()).isInstanceOf(UsernameAlreadyTakenException.class);
                    rejected++;
                }
            }
            assertThat(created).isEqualTo(1);
            assertThat(rejected).isEqualTo(attempts - 1);
        }
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT count(*) FROM app_user WHERE lower(username) = 'racer'", Integer.class))
                .isEqualTo(1);
    }

    private static User user(String username) {
        return UserBuilder.builder().username(username).role(Role.PLAYER).build();
    }
}
