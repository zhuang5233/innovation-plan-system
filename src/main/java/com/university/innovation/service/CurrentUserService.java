package com.university.innovation.service;

import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.university.innovation.config.AppUserPrincipal;
import com.university.innovation.domain.UserAccount;

@Service
public class CurrentUserService {

    public Optional<UserAccount> findCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AppUserPrincipal principal)) {
            return Optional.empty();
        }
        return Optional.of(principal.getUser());
    }

    public UserAccount getCurrentUser() {
        return findCurrentUser().orElseThrow(() -> new IllegalStateException("当前用户未登录"));
    }
}
