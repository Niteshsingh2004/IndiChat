package com.IndiChat.Repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional; 

import com.IndiChat.Entity.Message;
import com.IndiChat.Entity.User;

public interface MessageRepository extends JpaRepository<Message, Long> {
    @Query("SELECT m FROM Message m WHERE (m.sender = :user1 AND m.recipient = :user2) " +
           "OR (m.sender = :user2 AND m.recipient = :user1) ORDER BY m.timestamp ASC")
    List<Message> findChatHistory(@Param("user1") User user1, @Param("user2") User user2);

    List<Message> findBySenderOrRecipientOrderByTimestampDesc(User sender, User recipient);

    // ✅ Ab ye Spring Transaction ke through chalega aur data delete karega
    @Transactional 
    void deleteByTimestampBefore(LocalDateTime expiryDate);
    
    // ✅ Count unread messages from a specific sender to recipient
    @Query("SELECT COUNT(m) FROM Message m WHERE m.sender = :sender AND m.recipient = :recipient AND m.isRead = false")
    int countUnreadMessages(@Param("sender") User sender, @Param("recipient") User recipient);
    
    // ✅ Mark all messages as read between two users (when recipient opens chat)
    @Transactional
    @org.springframework.data.jpa.repository.Modifying
    @Query("UPDATE Message m SET m.isRead = true WHERE m.sender = :sender AND m.recipient = :recipient AND m.isRead = false")
    void markMessagesAsRead(@Param("sender") User sender, @Param("recipient") User recipient);
}