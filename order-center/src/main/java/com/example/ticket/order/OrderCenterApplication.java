package com.example.ticket.order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableDiscoveryClient
@EnableScheduling  // 启用定时任务
public class OrderCenterApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(OrderCenterApplication.class, args);
    }
}
