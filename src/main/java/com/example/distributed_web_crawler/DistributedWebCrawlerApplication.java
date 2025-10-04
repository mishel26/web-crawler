package com.example.distributed_web_crawler;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableAsync
@EnableScheduling
public class DistributedWebCrawlerApplication {

	public static void main(String[] args) {
		SpringApplication.run(DistributedWebCrawlerApplication.class, args);
	}

}
