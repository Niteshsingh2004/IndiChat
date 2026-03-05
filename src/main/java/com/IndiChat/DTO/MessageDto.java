package com.IndiChat.DTO;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class MessageDto {
    private Long id;
    private String senderPhone; 
    private String content;
    private LocalDateTime timestamp;
    private boolean isSentByMe; 
}

