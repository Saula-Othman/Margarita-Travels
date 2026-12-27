package tn.esprit.mrgarita.margeritacataloge;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class MargeritaCatalogeApplication {

    public static void main(String[] args) {
        SpringApplication.run(MargeritaCatalogeApplication.class, args);
    }

}
