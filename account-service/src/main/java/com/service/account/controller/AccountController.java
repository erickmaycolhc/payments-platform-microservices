package com.service.account.controller;

import com.service.account.dto.account.AccountRequest;
import com.service.account.dto.account.AccountResponse;
import com.service.account.dto.account.DepositRequest;
import com.service.account.dto.accountMovement.AccountMovementResponse;
import com.service.account.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AccountRequest request){
        return accountService.createAccount(jwt.getSubject(), request);
    }

    @GetMapping("/{accountNumber}")
    public AccountResponse getByNumber(@AuthenticationPrincipal Jwt jwt, @PathVariable String accountNumber){
        return accountService.getByNumber(jwt.getSubject(), accountNumber);
    }

    @PostMapping("/deposit/{accountNumber}")
    public AccountMovementResponse deposit(@AuthenticationPrincipal Jwt jwt, @Valid @PathVariable String accountNumber, @RequestBody DepositRequest request){
        return accountService.deposit(jwt.getSubject(), accountNumber, request);
    }

    @GetMapping("/movements/{accountNumber}")
    public Page<AccountMovementResponse> getMovements(@AuthenticationPrincipal Jwt jwt, @PathVariable String accountNumber, Pageable pageable){
        return accountService.getMovements(jwt.getSubject(), accountNumber, pageable);
    }
}
