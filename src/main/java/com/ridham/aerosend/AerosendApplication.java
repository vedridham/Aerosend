package com.ridham.aerosend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AerosendApplication {

	public static void main(String[] args) {
		SpringApplication.run(AerosendApplication.class, args);
	}

}
