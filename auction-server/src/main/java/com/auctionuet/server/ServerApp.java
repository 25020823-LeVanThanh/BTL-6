package com.auctionuet.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Spring ghép bean, timer và JPA. Không mở HTTP.
 * Socket 3307 do {@code SocketLifecycle} mở.
 * Hibernate ddl-auto update tạo bảng; repository nghiệp vụ chỉ ghi MySQL (DataGrip).
 */
@SpringBootApplication
@EnableScheduling
public class  ServerApp {
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(ServerApp.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.run(args);
    }
}
