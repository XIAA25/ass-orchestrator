package com.ass.repositories.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Auditing fills BaseEntity.created / updated.
 *
 * <p>Spring Data treats a class named {@code <Repository>Impl} as a custom implementation of that
 * repository ("fragment"). Our convention names the port implementation {@code UserRepositoryImpl}
 * next to the Spring Data {@code UserRepository}, so by default every method with the same signature
 * in both (e.g. {@code findByUsernameIgnoreCase}) is routed back into the port implementation and
 * recurses until the stack overflows. This project never uses fragments, so the postfix is set to a
 * value no class uses, which switches that detection off.
 */
@Configuration
@EnableJpaAuditing
@EnableJpaRepositories(
        basePackages = "com.ass.repositories",
        repositoryImplementationPostfix = "NoFragmentImplementations")
public class JpaConfig {}
