package com.IndiChat.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.IndiChat.DTO.ChatListDto;
import com.IndiChat.DTO.MessageDto;
import com.IndiChat.DTO.SendMessageRequest;
import com.IndiChat.Service.ChatService;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    // API: Message Bhejo
    // URL: POST /api/chat/send
    @PostMapping("/send")
    public ResponseEntity<String> sendMessage(@RequestBody SendMessageRequest request, Principal principal) {
        // principal.getName() humein logged-in user ka phone number dega (Token se)
        chatService.sendMessage(principal.getName(), request.getRecipientId(), request.getContent());
        return ResponseEntity.ok("Message Sent Successfully");
    }

    @GetMapping("/history/{userId}")
    public ResponseEntity<List<MessageDto>> getChatHistory(@PathVariable Long userId, Principal principal) {
        // ✅ Jab user chat open kare, messages ko read mark kar do
        chatService.markMessagesAsRead(principal.getName(), userId);
        
        List<MessageDto> history = chatService.getChatHistory(principal.getName(), userId);
        return ResponseEntity.ok(history);
    }
    
    // ✅ Explicit endpoint to mark messages as read
    @PostMapping("/mark-read/{userId}")
    public ResponseEntity<String> markAsRead(@PathVariable Long userId, Principal principal) {
        chatService.markMessagesAsRead(principal.getName(), userId);
        return ResponseEntity.ok("Messages marked as read");
    }
    
    @GetMapping("/recent-chats")
    public ResponseEntity<List<ChatListDto>> getRecentChats(Principal principal) {
        // principal.getName() se logged-in user ka number milega
        List<ChatListDto> recentChats = chatService.getRecentChats(principal.getName());
        return ResponseEntity.ok(recentChats);
    }
}
