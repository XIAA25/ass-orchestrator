package com.ass.services;

import com.ass.domain.authentication.AuthenticationResult;
import com.ass.domain.authentication.AuthenticationResultBuilder;
import com.ass.domain.user.User;
import com.ass.domain.user.UserRegistration;
import com.ass.exceptions.InvalidCredentialsException;
import com.ass.exceptions.InvalidTokenException;
import com.ass.genericrepositories.TokenManager;
import com.ass.genericrepositories.UserCoreRepository;
import jakarta.annotation.PostConstruct;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    @Autowired
    private UserService userService;

    @Autowired
    private UserCoreRepository userCoreRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TokenManager tokenManager;

    // Compared against when the username does not exist, so an unknown username costs the same
    // hashing time as a wrong password and response times do not reveal which usernames exist.
    private String timingEqualizationHash;

    @PostConstruct
    void initTimingEqualizationHash() {
        timingEqualizationHash = passwordEncoder.encode("timing-equalization-only");
    }

    /** Registering logs the new player in, as in v2. */
    public AuthenticationResult register(UserRegistration registration) {
        return authenticated(userService.registerPlayer(registration));
    }

    public AuthenticationResult login(String username, String password) {
        Optional<User> user = userService.findByUsername(username);
        String passwordHash = user.flatMap(found -> userCoreRepository.findPasswordHashById(found.id()))
                .orElse(timingEqualizationHash);
        boolean passwordUsable = UserService.isPasswordWithinHashLimit(password);
        boolean passwordMatches = passwordEncoder.matches(passwordUsable ? password : "", passwordHash);
        if (user.isEmpty() || !passwordUsable || !passwordMatches) {
            throw new InvalidCredentialsException();
        }
        return authenticated(user.orElseThrow(InvalidCredentialsException::new));
    }

    public AuthenticationResult refresh(String refreshToken) {
        long userId = tokenManager.resolveRefreshToken(refreshToken).orElseThrow(InvalidTokenException::new);
        User user = userService.findById(userId).orElseThrow(InvalidTokenException::new);
        return authenticated(user);
    }

    private AuthenticationResult authenticated(User user) {
        return AuthenticationResultBuilder.builder()
                .user(user)
                .tokens(tokenManager.issue(user.id()))
                .build();
    }
}
