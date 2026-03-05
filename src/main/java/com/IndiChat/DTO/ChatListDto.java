package com.IndiChat.DTO;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ChatListDto {
    private Long userId;        
    private String phoneNumber; 
    private String lastMessage; 
    private LocalDateTime timestamp;
    private int unreadCount;    // ✅ Number of unread messages
}
