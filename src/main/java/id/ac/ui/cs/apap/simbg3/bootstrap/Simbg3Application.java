package id.ac.ui.cs.apap.simbg3.bootstrap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = {
        "id.ac.ui.cs.apap.simbg3.config",
        "id.ac.ui.cs.apap.simbg3.controller",
        "id.ac.ui.cs.apap.simbg3.dto",
        "id.ac.ui.cs.apap.simbg3.exception",
        "id.ac.ui.cs.apap.simbg3.model",
        "id.ac.ui.cs.apap.simbg3.repository",
        "id.ac.ui.cs.apap.simbg3.service",
        "id.ac.ui.cs.apap.simbg3.security",
        "id.ac.ui.cs.apap.simbg3.client"
})
@AutoConfigurationPackage(basePackages = "id.ac.ui.cs.apap.simbg3.model")
@EnableJpaRepositories("id.ac.ui.cs.apap.simbg3.repository")
@EnableScheduling
public class Simbg3Application {
    public static void main(String[] args) {
        SpringApplication.run(Simbg3Application.class, args);
    }
}
