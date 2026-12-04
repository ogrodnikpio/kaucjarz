package pl.kaucjarz;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Punkt startowy aplikacji. Uruchom: ./mvnw spring-boot:run, potem http://localhost:8080 */
@SpringBootApplication
public class KaucjarzApplication {

    public static void main(String[] args) {
        SpringApplication.run(KaucjarzApplication.class, args);
    }
}
