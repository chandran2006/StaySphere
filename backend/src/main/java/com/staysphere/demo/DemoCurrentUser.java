package com.staysphere.demo;

import com.staysphere.entity.User;
import com.staysphere.enums.Role;
import com.staysphere.repository.UserRepository;
import com.staysphere.security.CurrentUser;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * Demo-profile CurrentUser: resolves identity from the SecurityContext and
 * DemoUserStore only — no database access.
 */
@Component
@Profile("demo")
@Primary
public class DemoCurrentUser extends CurrentUser {

    public DemoCurrentUser() {
        super((UserRepository) null);
    }

    @Override
    public String username() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return "anonymous";
        String name = auth.getName();
        return name == null || "anonymousUser".equals(name) ? "anonymous" : name;
    }

    @Override
    public User entity() {
        String uname = username();
        return DemoUserStore.findByUsername(uname)
                .map(du -> {
                    com.staysphere.entity.RoleEntity re = new com.staysphere.entity.RoleEntity();
                    re.setRoleName(du.role());
                    Set<com.staysphere.entity.RoleEntity> roles = new HashSet<>();
                    roles.add(re);
                    User u = new User();
                    u.setUsername(du.username());
                    u.setEmail(du.email());
                    u.setFullName(du.fullName());
                    u.setActive(true);
                    // Use reflection-free builder approach via setter
                    roles.forEach(r -> u.getRoles().add(r));
                    return u;
                })
                .orElseThrow(() -> new com.staysphere.exception.ResourceNotFoundException(
                        "Demo user not found: " + uname));
    }

    @Override
    public Long idOrNull() {
        String uname = username();
        return DemoUserStore.findByUsername(uname).map(DemoUserStore.DemoUser::id).orElse(null);
    }
}
