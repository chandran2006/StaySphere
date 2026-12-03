package com.staysphere.security;

import com.staysphere.entity.User;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Resolves the authenticated account from the security context. */
@Component
@Profile("!demo")
@RequiredArgsConstructor
public class CurrentUser {

    private final UserRepository userRepository;

    protected CurrentUser(Void ignored) {
        this.userRepository = null;
    }

    public String username() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
            return "anonymous";
        }
        return auth.getName();
    }

    public User entity() {
        return userRepository.findByUsername(username())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    public Long idOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return null;
        }
        return userRepository.findByUsername(auth.getName()).map(User::getId).orElse(null);
    }
}
