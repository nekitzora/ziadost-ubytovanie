package sk.euba.ubyt;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class UbytApplication {
    public static void main(String[] args) {
        SpringApplication.run(UbytApplication.class, args);
    }
}
