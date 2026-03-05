package com.IndiChat.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.IndiChat.Entity.RefreshToken;
import com.IndiChat.Entity.User;




public interface RefreshTokenRepository extends JpaRepository< RefreshToken, Long> {
    Optional<RefreshToken> findByToken(String token);
    void deleteByUser(User user);

    Optional<RefreshToken> findByUser(User user);

}
