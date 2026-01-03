package com.credit.limit_management;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class LimitManagementApplication {

	public static void main(String[] args) {
		SpringApplication.run(LimitManagementApplication.class, args);
	}

}
