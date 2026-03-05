package com.IndiChat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class IndiChatApplication {

	public static void main(String[] args) {
		SpringApplication.run(IndiChatApplication.class, args);
	}

}
