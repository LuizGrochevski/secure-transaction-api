package com.grochevski.securetx.controller;

import com.grochevski.securetx.dto.MfaDtos.*;
import com.grochevski.securetx.security.JwtAuthFilter.AuthUser;
import com.grochevski.securetx.service.MfaEnrollmentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/mfa")
@RequiredArgsConstructor
public class MfaController {

    private final MfaEnrollmentService enrollmentService;

    @PostMapping("/setup")
    public ResponseEntity<MfaSetupResponse> setup(
            @AuthenticationPrincipal AuthUser user, HttpServletRequest request) {
        return ResponseEntity.ok(enrollmentService.setup(user.id(), request.getRemoteAddr()));
    }

    @PostMapping("/enable")
    public ResponseEntity<MfaStatusResponse> enable(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody MfaEnableRequest req,
            HttpServletRequest request) {
        enrollmentService.enable(user.id(), req.code(), request.getRemoteAddr());
        return ResponseEntity.ok(new MfaStatusResponse(true));
    }
}
