package com.auctionuet.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Spring chỉ để ghép bean và chạy timer. Không mở HTTP.
 * Socket 3307 do {@code SocketLifecycle} mở trên cùng các bean đó.
 * Repo ghi JSON, không có entity JPA, nên không kéo DataSource.
 */
@SpringBootApplication(exclude = {
        DataSourceAutoConfiguration.class,
        HibernateJpaAutoConfiguration.class
})
@EnableScheduling
public class ServerApp {
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(ServerApp.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.run(args);
    }
}
