package com.cyepro.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

@SpringBootApplication
public class NotificationEngineSpringApplication {
	public static void main(String[] args) {
		SpringApplication.run(NotificationEngineSpringApplication.class, args);
	}

	@EventListener(ApplicationReadyEvent.class)
	public void onApplicationReady() {
		System.out.println("✅ Application is ready to accept requests!");
	}
}