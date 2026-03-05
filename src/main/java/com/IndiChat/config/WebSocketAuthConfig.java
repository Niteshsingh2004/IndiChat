package com.IndiChat.config;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import com.IndiChat.Service.UserDetailService;
import com.IndiChat.util.JwtUtil;

@Configuration
@Order(Ordered.HIGHEST_PRECEDENCE + 99)
public class WebSocketAuthConfig implements WebSocketMessageBrokerConfigurer {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserDetailService userDetailService;
    
    // Track connected users: sessionId -> phoneNumber
    private static final Map<String, String> connectedUsers = new ConcurrentHashMap<>();

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                
                if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
                    // Get token from STOMP headers
                    String authHeader = accessor.getFirstNativeHeader("Authorization");
                    
                    System.out.println("🔐 WebSocket CONNECT - Auth Header: " + (authHeader != null ? "Present" : "Missing"));
                    
                    if (authHeader != null && authHeader.startsWith("Bearer ")) {
                        String token = authHeader.substring(7);
                        
                        try {
                            String phoneNumber = jwtUtil.extractUsername(token);
                            System.out.println("📱 Extracted Phone from JWT: " + phoneNumber);
                            
                            if (phoneNumber != null && jwtUtil.validateToken(token, phoneNumber)) {
                                UserDetails userDetails = userDetailService.loadUserByUsername(phoneNumber);
                                
                                UsernamePasswordAuthenticationToken authentication = 
                                    new UsernamePasswordAuthenticationToken(
                                        userDetails, 
                                        null, 
                                        userDetails.getAuthorities()
                                    );
                                
                                SecurityContextHolder.getContext().setAuthentication(authentication);
                                accessor.setUser(authentication);
                                
                                // Store session mapping
                                String sessionId = accessor.getSessionId();
                                connectedUsers.put(sessionId, phoneNumber);
                                
                                System.out.println("✅ WebSocket User Authenticated: " + phoneNumber);
                                System.out.println("📍 Session ID: " + sessionId);
                                System.out.println("👥 Total Connected Users: " + connectedUsers.size());
                                System.out.println("👥 Connected Users: " + connectedUsers.values());
                            }
                        } catch (Exception e) {
                            System.out.println("❌ WebSocket Auth Error: " + e.getMessage());
                            e.printStackTrace();
                        }
                    } else {
                        System.out.println("⚠️ No Authorization header in WebSocket CONNECT");
                    }
                }
                
                return message;
            }
        });
    }
    
    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) {
        System.out.println("🔗 WebSocket Session Connected: " + event.getUser());
    }
    
    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        String phone = connectedUsers.remove(sessionId);
        System.out.println("🔌 WebSocket Session Disconnected: " + phone + " (Session: " + sessionId + ")");
        System.out.println("👥 Remaining Connected Users: " + connectedUsers.values());
    }
    
    public static Map<String, String> getConnectedUsers() {
        return connectedUsers;
    }
}
