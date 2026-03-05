package com.IndiChat.Service;
import java.security.SecureRandom;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.IndiChat.DTO.AuthResponse;
import com.IndiChat.Entity.RefreshToken;
import com.IndiChat.Entity.User;
import com.IndiChat.Repository.UserRepository;
import com.IndiChat.util.JwtUtil;


@Service
public class AuthService {
    
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private RefreshTokenService refreshTokenService;

    public String sendOtp (String phoneNumber) {
        SecureRandom Random = new SecureRandom();
        String otp = String.valueOf(10000 + Random.nextInt(90000));
        
        User user = userRepository.findByPhoneNumber(phoneNumber).orElse(new User());

        user.setPhoneNumber(phoneNumber);
        user.setOtp(otp);
        user.setOtpExpiry(java.time.LocalDateTime.now().plusMinutes(5));
        if (user.getId() == null) {
    user.setVerified(false); 
}

        userRepository.save(user);

        System.out.println("OTP for " + phoneNumber + " is: " + otp);

        return "OTP sent successfully";

    }

    public AuthResponse verifyOtp(String phoneNumber, String otp) {

    User user = userRepository.findByPhoneNumber(phoneNumber)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User not found"
            ));

    if (user.getOtp() == null || user.getOtp().isEmpty()) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "OTP is not generated. Please request a new OTP."
        );
    }

    if (user.getOtpExpiry() == null) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "OTP not generated or already used."
        );
    }

    if (user.getOtpExpiry().isBefore(LocalDateTime.now())) {
        throw new ResponseStatusException(
                HttpStatus.GONE,
                "OTP has expired. Please request a new OTP."
        );
    }

    if (!user.getOtp().equals(otp)) {
        throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid OTP. Please try again."
        );
    }
    user.setVerified(true);
    user.setOtp(null);
    user.setOtpExpiry(null);
    userRepository.save(user);

    String accessToken = jwtUtil.generateToken(user.getPhoneNumber());
    RefreshToken refreshToken = refreshTokenService.createRefreshToken(phoneNumber);

    return new AuthResponse(
            accessToken,
            refreshToken.getToken(),
            "Login Successfully"
    );
}

}
