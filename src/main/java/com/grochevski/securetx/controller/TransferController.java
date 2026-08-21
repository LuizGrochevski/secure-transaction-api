package com.grochevski.securetx.controller;

import com.grochevski.securetx.domain.Transfer;
import com.grochevski.securetx.dto.TransferDtos.*;
import com.grochevski.securetx.security.JwtAuthFilter.AuthUser;
import com.grochevski.securetx.service.TransferService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/transfers")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

    @PostMapping
    public ResponseEntity<TransferResponse> initiate(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody TransferRequest req,
            HttpServletRequest request) {
        TransferResponse res = transferService.initiate(user.id(), req, request.getRemoteAddr());
        if ("PENDING_MFA".equals(res.status())) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(res); // 202
        }
        return ResponseEntity.ok(res);
    }

    @PostMapping("/confirm-mfa")
    public ResponseEntity<TransferResponse> confirmMfa(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody ConfirmMfaRequest req,
            HttpServletRequest request) {
        return ResponseEntity.ok(
                transferService.confirmMfa(user.id(), req, request.getRemoteAddr()));
    }

    @GetMapping
    public ResponseEntity<List<Transfer>> list(@AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(transferService.listMyTransfers(user.id()));
    }
}
