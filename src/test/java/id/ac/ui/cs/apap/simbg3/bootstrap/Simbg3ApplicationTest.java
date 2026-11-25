package id.ac.ui.cs.apap.simbg3.bootstrap;

import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

class Simbg3ApplicationTest {
    @Test
    void delegatesStartupToSpringBoot() {
        String[] args={"--spring.main.web-application-type=none"};
        try (MockedStatic<SpringApplication> spring=mockStatic(SpringApplication.class)) {
            Simbg3Application.main(args);
            spring.verify(() -> SpringApplication.run(Simbg3Application.class,args));
        }
    }
}
