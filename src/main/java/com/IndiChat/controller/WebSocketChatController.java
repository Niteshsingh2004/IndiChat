package com.IndiChat.controller;

import java.security.Principal;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import com.IndiChat.Service.ChatService;
import com.IndiChat.config.WebSocketAuthConfig;

@Controller
public class WebSocketChatController {

    @Autowired
    private ChatService chatService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    @MessageMapping("/chat/send/{recipientId}")
    public void sendMessage(@DestinationVariable Long recipientId, 
                            String message, 
                            Principal principal) {
        System.out.println("═══════════════════════════════════════════════════");
        System.out.println("💬 WebSocket Message Received!");
        System.out.println("  📱 From Principal: " + (principal != null ? principal.getName() : "NULL"));
        System.out.println("  📝 Message Content: " + message);
        System.out.println("  👤 Recipient ID: " + recipientId);
        
        // Log all connected users
        Map<String, String> connectedUsers = WebSocketAuthConfig.getConnectedUsers();
        System.out.println("  👥 Currently Connected Users: " + connectedUsers.values());
        System.out.println("═══════════════════════════════════════════════════");
        
        if (principal == null) {
            System.out.println("❌ ERROR: Principal is NULL! User not authenticated.");
            return;
        }
        
        chatService.broadcastMessage(principal.getName(), recipientId, message);
    }
    
    @MessageMapping("/chat/typing/{recipientId}")
    public void sendTypingIndicator(@DestinationVariable Long recipientId, 
                                     Principal principal) {
        String senderPhone = principal.getName();
        System.out.println("⌨️ Typing Indicator from: " + senderPhone);

        // Broadcast typing status to recipient
        messagingTemplate.convertAndSendToUser(
            recipientId.toString(),
            "/queue/typing",
            senderPhone + " is typing..."
        );
    }
}
