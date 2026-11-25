package id.ac.ui.cs.apap.simbg3.dapur;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DapurSeeder implements CommandLineRunner {
    private final DapurRepository repository;
    public DapurSeeder(DapurRepository repository) { this.repository = repository; }

    @Override
    public void run(String... args) {
        if (!repository.existsById("DPR0001")) {
            repository.save(new Dapur("DPR0001", "SPPG Beji", "Kota Depok", 1000));
        }
    }
}
