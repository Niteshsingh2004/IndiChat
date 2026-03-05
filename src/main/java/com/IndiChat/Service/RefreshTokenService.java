package com.IndiChat.Service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.IndiChat.Entity.RefreshToken;
import com.IndiChat.Entity.User;
import com.IndiChat.Repository.RefreshTokenRepository;
import com.IndiChat.Repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import jakarta.transaction.Transactional;

@Service

public class RefreshTokenService {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public RefreshToken createRefreshToken(String phoneNumber) {

        User user = userRepository
                .findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        RefreshToken refreshToken = refreshTokenRepository.findByUser(user)
                .orElse(new RefreshToken()); 
        refreshToken.setUser(user);
        refreshToken.setExpiryDate(
                Instant.now().plusMillis(1000L * 60 * 60 * 24 * 30)
        );
        refreshToken.setToken(UUID.randomUUID().toString()); 
        return refreshTokenRepository.save(refreshToken);
    }

    @Transactional
    public RefreshToken verifyExpiration(RefreshToken token) {

        if (token.getExpiryDate().compareTo(Instant.now()) < 0) {
            refreshTokenRepository.delete(token);
            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "Refresh token was expired. Please login again"
            );
        }

        token.setExpiryDate(
                Instant.now().plusMillis(1000L * 60 * 60 * 24 * 30)
        );

        return refreshTokenRepository.save(token);
    }

    @Transactional
    public RefreshToken rotateRefreshToken(RefreshToken token) {

        token.setToken(UUID.randomUUID().toString()); 
        token.setExpiryDate(
                Instant.now().plusMillis(1000L * 60 * 60 * 24 * 30)
        );

        return refreshTokenRepository.save(token);
    }

    public RefreshToken findByToken(String token) {
        return refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Refresh token not found"));
    }
}
