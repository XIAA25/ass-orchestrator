package com.ass.security;

import com.ass.contextholder.CurrentUserContextHolder;
import com.ass.domain.user.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserContextHolderImpl implements CurrentUserContextHolder {

    @Override
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof User user) {
            return user;
        }
        // Reaching this means an endpoint calls it without requiring authentication: a programming error.
        throw new IllegalStateException("No authenticated user for this request");
    }
}
