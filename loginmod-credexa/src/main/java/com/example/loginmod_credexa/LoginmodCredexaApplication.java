package com.example.loginmod_credexa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;


	

	import org.springframework.boot.SpringApplication;
	import org.springframework.boot.autoconfigure.SpringBootApplication;
	import org.springframework.cache.annotation.EnableCaching;
	import org.springframework.scheduling.annotation.EnableAsync;
	import org.springframework.scheduling.annotation.EnableScheduling;
	import org.springframework.transaction.annotation.EnableTransactionManagement;

	/**
	 * Main application class for Banking Authentication Service
	 * 
	 * This Spring Boot application provides authentication and authorization
	 * services for the banking application including:
	 * - User registration and login
	 * - JWT token management
	 * - Session tracking and timeout handling
	 * - Role-based access control
	 * - Multi-currency support
	 * - Internationalization
	 * 
	 * @author Banking Team
	 * @version 1.0.0
	 */
	@SpringBootApplication
	@EnableCaching
	@EnableAsync
	@EnableScheduling
	@EnableTransactionManagement
	
	public class LoginmodCredexaApplication {

	    public static void main(String[] args) {
	        SpringApplication.run(LoginmodCredexaApplication.class, args);
	    }
	}