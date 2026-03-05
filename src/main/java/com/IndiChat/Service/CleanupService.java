package com.IndiChat.Service;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.IndiChat.Repository.MessageRepository;

@Service
public class CleanupService {

    @Autowired
    private MessageRepository messageRepository;
    @Scheduled(cron = "0 0 0 * * ?") 
    public void autoDeleteMessages() {
        LocalDateTime expiryDate = LocalDateTime.now().minusDays(7);
        
        System.out.println("🧹 Cleanup Started: Deleting messages older than " + expiryDate);
        
        messageRepository.deleteByTimestampBefore(expiryDate);
        
        System.out.println("✅ Cleanup Finished: Old messages deleted form Server.");
    }
}