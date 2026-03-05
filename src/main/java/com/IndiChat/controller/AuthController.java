package com.IndiChat.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.IndiChat.DTO.AuthResponse;
import com.IndiChat.DTO.RefreshTokenRequest;
import com.IndiChat.DTO.SendOtpRequest;
import com.IndiChat.DTO.VerifyOtpRequest;
import com.IndiChat.Entity.RefreshToken;
import com.IndiChat.Service.AuthService;
import com.IndiChat.Service.RefreshTokenService;
import com.IndiChat.util.JwtUtil;



@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/send-otp")
    public ResponseEntity<String> sendOtp(@RequestBody SendOtpRequest request) {
        String response = authService.sendOtp(request.getPhoneNumber());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@RequestBody VerifyOtpRequest request) {
        try{
        AuthResponse response = authService.verifyOtp(request.getPhoneNumber(), request.getOtp());
        return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

@PostMapping("/refresh-token")
public ResponseEntity<?> refreshToken(
        @RequestBody RefreshTokenRequest request) {

    RefreshToken oldToken =
            refreshTokenService.findByToken(request.getRefreshToken());

    RefreshToken newToken =
            refreshTokenService.rotateRefreshToken(oldToken);

    String newAccessToken =
            jwtUtil.generateToken(newToken.getUser().getPhoneNumber());

    return ResponseEntity.ok(
        new AuthResponse(
            newAccessToken,
            newToken.getToken(),
            "Token refreshed"
        )
    );
}
    
    
}
