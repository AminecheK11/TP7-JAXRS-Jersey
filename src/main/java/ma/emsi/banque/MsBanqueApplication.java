package ma.emsi.banque;

import java.util.Date;
import java.util.TimeZone;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class MsBanqueApplication {
    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(MsBanqueApplication.class, args);
    }

    @Bean
    CommandLineRunner start(CompteRepository comptes) {
        return args -> {
            for (TypeCompte type : new TypeCompte[]{
                    TypeCompte.EPARGNE, TypeCompte.COURANT, TypeCompte.EPARGNE}) {
                double solde = Math.floor(Math.random() * 900000) / 100;
                comptes.save(new Compte(null, solde, new Date(), type));
            }
            comptes.findAll().forEach(System.out::println);
        };
    }
}
