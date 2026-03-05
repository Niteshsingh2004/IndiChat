package com.IndiChat.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.IndiChat.DTO.ChatListDto;
import com.IndiChat.DTO.MessageDto;
import com.IndiChat.Entity.Message;
import com.IndiChat.Entity.User;
import com.IndiChat.Repository.MessageRepository;
import com.IndiChat.Repository.UserRepository;

@Service
public class ChatService {

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private UserRepository userRepository;

    // ✅ 1. WebSocket Template Inject kiya (Live Message ke liye)
    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    // 1. Message Send Karna (Updated with WebSocket)
    public MessageDto sendMessage(String senderPhoneNumber, Long recipientId, String content) {
        // Sender dhundo
        User sender = userRepository.findByPhoneNumber(senderPhoneNumber)
                .orElseThrow(() -> new RuntimeException("Sender not found"));

        // Recipient dhundo
        User recipient = userRepository.findById(recipientId)
                .orElseThrow(() -> new RuntimeException("Recipient not found"));

        // Message object banao aur DB me save karo
        Message message = new Message();
        message.setSender(sender);
        message.setRecipient(recipient);
        message.setContent(content);
        message.setTimestamp(LocalDateTime.now());

        Message savedMessage = messageRepository.save(message);

        // ---------------------------------------------------------
        // ✅ WEBSOCKET PUSH LOGIC (Naya Code)
        // ---------------------------------------------------------
        
        // Hum recipient ko bata rahe hain ki "Tumhe message aaya hai"
        // Isliye 'isMe' false hoga (kyunki recipient ke liye ye incoming hai)
        MessageDto websocketMessage = new MessageDto(
            savedMessage.getId(),
            sender.getPhoneNumber(),
            savedMessage.getContent(),
            savedMessage.getTimestamp(),
            false 
        );

        System.out.println("🚀 Sending WS Message to: " + recipient.getPhoneNumber());

        // Recipient ke private queue par message bhejo
        // Path: /user/{recipientPhoneNumber}/queue/messages
        messagingTemplate.convertAndSendToUser(
            recipient.getPhoneNumber(), // Kisko bhejna hai
            "/queue/messages",          // Kis raste par bhejna hai
            websocketMessage            // Kya bhejna hai
        );

        // Sender ke liye DTO banao (isSentByMe = true)
        MessageDto senderMessage = new MessageDto(
            savedMessage.getId(),
            sender.getPhoneNumber(),
            savedMessage.getContent(),
            savedMessage.getTimestamp(),
            true
        );
        messagingTemplate.convertAndSendToUser(
            sender.getPhoneNumber(),
            "/queue/messages",
            senderMessage
        );
        return senderMessage;
    }

    // 2. Chat History Nikalna
    public List<MessageDto> getChatHistory(String myPhoneNumber, Long otherUserId) {
        User me = userRepository.findByPhoneNumber(myPhoneNumber)
                .orElseThrow(() -> new RuntimeException("My user not found"));

        User otherUser = userRepository.findById(otherUserId)
                .orElseThrow(() -> new RuntimeException("Other user not found"));

        List<Message> messages = messageRepository.findChatHistory(me, otherUser);

        return messages.stream().map(msg -> new MessageDto(
                msg.getId(),
                msg.getSender().getPhoneNumber(),
                msg.getContent(),
                msg.getTimestamp(),
                msg.getSender().getId().equals(me.getId()) 
        )).collect(Collectors.toList());
    }

    // 3. Recent Chat List (with unread count)
    public List<ChatListDto> getRecentChats(String myPhoneNumber) {
        User me = userRepository.findByPhoneNumber(myPhoneNumber)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Message> messages = messageRepository.findBySenderOrRecipientOrderByTimestampDesc(me, me);

        List<ChatListDto> chatList = new ArrayList<>();
        Set<Long> usersAdded = new HashSet<>();

        for (Message msg : messages) {
            User partner;
            // ✅ BUG FIX: '==' ki jagah '.equals()'
            if (msg.getSender().getId().equals(me.getId())) {
                partner = msg.getRecipient(); 
            } else {
                partner = msg.getSender();    
            }

            if (!usersAdded.contains(partner.getId())) {
                // ✅ Count unread messages from this partner
                int unreadCount = messageRepository.countUnreadMessages(partner, me);
                
                chatList.add(new ChatListDto(
                    partner.getId(),
                    partner.getPhoneNumber(),
                    msg.getContent(),   
                    msg.getTimestamp(),
                    unreadCount  // ✅ Add unread count
                ));
                usersAdded.add(partner.getId()); 
            }
        }

        return chatList;
    }
    
    // ✅ 3.1 Mark messages as read when user opens a chat
    public void markMessagesAsRead(String myPhoneNumber, Long otherUserId) {
        User me = userRepository.findByPhoneNumber(myPhoneNumber)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        User otherUser = userRepository.findById(otherUserId)
                .orElseThrow(() -> new RuntimeException("Other user not found"));
        
        // Mark all messages from otherUser to me as read
        messageRepository.markMessagesAsRead(otherUser, me);
        System.out.println("✅ Marked messages as read from " + otherUser.getPhoneNumber() + " to " + me.getPhoneNumber());
    }

    // ✅ 4. Broadcast Message to Both Users in Chat Room
    // Yeh method WebSocket ke through aata hai
    @Transactional
    public void broadcastMessage(String senderPhoneNumber, Long recipientId, String content) {
        // Sender dhundo
        User sender = userRepository.findByPhoneNumber(senderPhoneNumber)
                .orElseThrow(() -> new RuntimeException("Sender not found"));

        // Recipient dhundo
        User recipient = userRepository.findById(recipientId)
                .orElseThrow(() -> new RuntimeException("Recipient not found"));

        // Message object banao aur DB me save karo
        Message message = new Message();
        message.setSender(sender);
        message.setRecipient(recipient);
        message.setContent(content);
        message.setTimestamp(LocalDateTime.now());
        message.setRead(false);  // ✅ Explicitly set as unread

        // ✅ saveAndFlush ensures message is persisted immediately before count query
        Message savedMessage = messageRepository.saveAndFlush(message);
        
        System.out.println("💾 Message saved with ID: " + savedMessage.getId() + ", isRead: " + savedMessage.isRead());

        // ---------------------------------------------------------
        // ✅ WEBSOCKET BROADCAST LOGIC (Both Users ko bhejo)
        // ---------------------------------------------------------
        
        // Sender ko bhejna (isMe = true, kyunki wo sahi user hai)
        MessageDto senderMessage = new MessageDto(
            savedMessage.getId(),
            sender.getPhoneNumber(),
            savedMessage.getContent(),
            savedMessage.getTimestamp(),
            true  // ✅ Sender ke liye isMe = true
        );

        // Recipient ko bhejna (isMe = false, kyunki ye incoming hai)
        MessageDto recipientMessage = new MessageDto(
            savedMessage.getId(),
            sender.getPhoneNumber(),
            savedMessage.getContent(),
            savedMessage.getTimestamp(),
            false  // ✅ Recipient ke liye isMe = false
        );

        // Normalize phone numbers (remove +91, spaces, etc.)
        String senderPhone = normalizePhoneNumber(sender.getPhoneNumber());
        String recipientPhone = normalizePhoneNumber(recipient.getPhoneNumber());
        
        System.out.println("🚀 Broadcasting Message:");
        System.out.println("  📱 Original Sender Phone: " + sender.getPhoneNumber());
        System.out.println("  📱 Normalized Sender Phone: " + senderPhone);
        System.out.println("  📱 Original Recipient Phone: " + recipient.getPhoneNumber());
        System.out.println("  📱 Normalized Recipient Phone: " + recipientPhone);
        System.out.println("📦 Sender Message DTO: " + senderMessage);
        System.out.println("📦 Recipient Message DTO: " + recipientMessage);

        // ✅ Shared Chat Room par message bhejo (dono users ko dikhega)
        String chatRoomId = generateChatRoomId(sender.getId(), recipient.getId());
        
        // Dono users ko same room par message bhejo
        messagingTemplate.convertAndSend(
            "/topic/chat/" + chatRoomId,
            senderMessage
        );
        messagingTemplate.convertAndSend(
            "/topic/chat/" + chatRoomId,
            recipientMessage
        );

        // ✅ Try multiple phone formats for recipient
        System.out.println("📬 Sending to recipient with ORIGINAL phone: " + recipient.getPhoneNumber());
        messagingTemplate.convertAndSendToUser(
            recipient.getPhoneNumber(),
            "/queue/messages",
            recipientMessage
        );
        
        // Also try normalized format
        if (!recipientPhone.equals(recipient.getPhoneNumber())) {
            System.out.println("📬 Sending to recipient with NORMALIZED phone: " + recipientPhone);
            messagingTemplate.convertAndSendToUser(
                recipientPhone,
                "/queue/messages",
                recipientMessage
            );
        }

        // ✅ Sender ko bhi private queue par bhejo
        System.out.println("📬 Sending to sender with ORIGINAL phone: " + sender.getPhoneNumber());
        messagingTemplate.convertAndSendToUser(
            sender.getPhoneNumber(),
            "/queue/messages",
            senderMessage
        );
        
        // Also try normalized format for sender
        if (!senderPhone.equals(sender.getPhoneNumber())) {
            System.out.println("📬 Sending to sender with NORMALIZED phone: " + senderPhone);
            messagingTemplate.convertAndSendToUser(
                senderPhone,
                "/queue/messages",
                senderMessage
            );
        }
        
        // ═══════════════════════════════════════════════════════════════════
        // ✅ CHAT LIST UPDATE NOTIFICATION (Recent Chats refresh ke liye)
        // ═══════════════════════════════════════════════════════════════════
        
        // Count unread messages for recipient (messages from sender that are unread)
        // This runs AFTER saveAndFlush, so the new message is definitely included
        int unreadCountForRecipient = messageRepository.countUnreadMessages(sender, recipient);
        
        // Count unread messages for sender (messages from recipient that sender hasn't read)
        int unreadCountForSender = messageRepository.countUnreadMessages(recipient, sender);
        
        System.out.println("📊 Unread Count Calculation:");
        System.out.println("  Sender: " + sender.getPhoneNumber() + " (ID: " + sender.getId() + ")");
        System.out.println("  Recipient: " + recipient.getPhoneNumber() + " (ID: " + recipient.getId() + ")");
        System.out.println("  Unread Count for Recipient: " + unreadCountForRecipient);
        System.out.println("  Unread Count for Sender: " + unreadCountForSender);
        
        // Recipient ke liye chat list update
        ChatListDto recipientChatUpdate = new ChatListDto(
            sender.getId(),
            sender.getPhoneNumber(),
            savedMessage.getContent(),
            savedMessage.getTimestamp(),
            unreadCountForRecipient  // ✅ Messages from sender that recipient hasn't read
        );
        
        // Sender ke liye chat list update
        ChatListDto senderChatUpdate = new ChatListDto(
            recipient.getId(),
            recipient.getPhoneNumber(),
            savedMessage.getContent(),
            savedMessage.getTimestamp(),
            unreadCountForSender  // ✅ Messages from recipient that sender hasn't read
        );
        
        System.out.println("📋 Sending Chat List Update to recipient: " + recipient.getPhoneNumber() + " (unread: " + unreadCountForRecipient + ")");
        messagingTemplate.convertAndSendToUser(
            recipient.getPhoneNumber(),
            "/queue/chat-list",
            recipientChatUpdate
        );
        
        System.out.println("📋 Sending Chat List Update to sender: " + sender.getPhoneNumber() + " (unread: " + unreadCountForSender + ")");
        messagingTemplate.convertAndSendToUser(
            sender.getPhoneNumber(),
            "/queue/chat-list",
            senderChatUpdate
        );
    }
    
    // ✅ Helper Method: Normalize Phone Number
    private String normalizePhoneNumber(String phone) {
        if (phone == null) return null;
        // Remove +, spaces, dashes
        String normalized = phone.replaceAll("[+\\s-]", "");
        // Remove country code if present (91 for India)
        if (normalized.startsWith("91") && normalized.length() > 10) {
            normalized = normalized.substring(2);
        }
        return normalized;
    }
    private String generateChatRoomId(Long userId1, Long userId2) {
        if (userId1 < userId2) {
            return userId1 + "_" + userId2;
        } else {
            return userId2 + "_" + userId1;
        }
    }
}