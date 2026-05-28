package com.university.innovation.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.university.innovation.domain.UserAccount;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByUsername(String username);
}
