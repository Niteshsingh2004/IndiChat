package com.IndiChat.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.IndiChat.DTO.CheckContactsRequest;
import com.IndiChat.DTO.UserDto;
import com.IndiChat.Entity.User;
import com.IndiChat.Repository.UserRepository;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    @PostMapping("/check-contacts")
    public ResponseEntity<List<UserDto>> checkContacts(@RequestBody CheckContactsRequest request) {
        List<User> registeredUsers = userRepository.findByPhoneNumberIn(request.getPhoneNumbers());
        List<UserDto> result = registeredUsers.stream().map(user -> new UserDto(
            user.getId(),
            user.getPhoneNumber(),
            user.getName(),
            user.getProfilePic(),
            user.getBio()
        )).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }
}