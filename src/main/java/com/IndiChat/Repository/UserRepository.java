package com.IndiChat.Repository;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.IndiChat.Entity.User;


public interface  UserRepository extends JpaRepository< User, Long> {
    Optional<User> findByPhoneNumber( String phoneNumber);

    List<User> findByPhoneNumberIn(List<String> phoneNumbers);
}
