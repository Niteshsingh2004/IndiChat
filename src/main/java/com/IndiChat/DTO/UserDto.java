package com.IndiChat.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor 
@NoArgsConstructor
public class UserDto {
    private Long id;
    private String phoneNumber;
    private String name;
    private String profilePic;
    private String bio; 
}