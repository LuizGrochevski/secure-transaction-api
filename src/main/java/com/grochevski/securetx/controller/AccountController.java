package com.grochevski.securetx.controller;

import com.grochevski.securetx.dto.AccountDtos.AccountResponse;
import com.grochevski.securetx.security.JwtAuthFilter.AuthUser;
import com.grochevski.securetx.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @GetMapping("/me")
    public ResponseEntity<AccountResponse> me(@AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(accountService.getMyAccount(user.id()));
    }
}
