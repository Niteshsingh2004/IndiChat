package com.IndiChat.DTO;
import lombok.Data;

@Data
public class SendMessageRequest {
    private long recipientId;
    private String content;
}
