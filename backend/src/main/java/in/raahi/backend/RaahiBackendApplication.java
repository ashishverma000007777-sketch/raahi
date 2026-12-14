package in.raahi.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class RaahiBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(RaahiBackendApplication.class, args);
    }
}
