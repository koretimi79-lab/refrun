package com.refrun;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "RefRun", version = "1.0",
        description = "Intramural league manager: schedules, officials, scores, and standings"))
public class RefRunApplication {
    public static void main(String[] args) {
        SpringApplication.run(RefRunApplication.class, args);
    }
}
