package com.university.innovation.config;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.university.innovation.domain.UserAccount;
import com.university.innovation.repository.UserAccountRepository;
import com.university.innovation.service.CurrentUserService;

@ControllerAdvice(annotations = Controller.class)
public class GlobalControllerAdvice {

    private final CurrentUserService currentUserService;
    private final UserAccountRepository userAccountRepository;

    public GlobalControllerAdvice(CurrentUserService currentUserService,
                                  UserAccountRepository userAccountRepository) {
        this.currentUserService = currentUserService;
        this.userAccountRepository = userAccountRepository;
    }

    @ModelAttribute("currentUser")
    @Transactional(readOnly = true)
    public UserAccount currentUser() {
        return currentUserService.findCurrentUser()
            .map(user -> userAccountRepository.findById(user.getId()).orElse(user))
            .orElse(null);
    }
}
