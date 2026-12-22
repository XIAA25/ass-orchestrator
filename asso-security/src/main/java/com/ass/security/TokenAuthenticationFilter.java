package com.ass.security;

import com.ass.domain.user.User;
import com.ass.genericrepositories.TokenManager;
import com.ass.services.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates a request from its access-token cookie. The user is loaded from the database on
 * every request (the role is not in the token), so banning a user or changing a role takes effect
 * immediately. A missing or invalid token leaves the request anonymous; each endpoint's
 * {@code @PreAuthorize} then decides.
 */
@Component
public class TokenAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private AuthenticationCookieManagerImpl authenticationCookieManagerImpl;

    @Autowired
    private TokenManager tokenManager;

    @Autowired
    private UserService userService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Optional<User> user = authenticationCookieManagerImpl
                .readAccessToken(request)
                .flatMap(tokenManager::resolveAccessToken)
                .flatMap(userService::findById)
                .filter(found -> !found.isBanned());
        user.ifPresent(found -> {
            authenticate(found);
            userService.recordSeen(found);
        });
        filterChain.doFilter(request, response);
    }

    private static void authenticate(User user) {
        UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken.authenticated(
                user,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name())));
        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(authentication);
        SecurityContextHolder.setContext(securityContext);
    }
}
