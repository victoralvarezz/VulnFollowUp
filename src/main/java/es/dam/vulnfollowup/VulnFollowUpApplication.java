package es.dam.vulnfollowup;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class VulnFollowUpApplication {

    public static void main(String[] args) {
        if (args.length > 0 && InformeCsv.ARGUMENTO_CSV.equals(args[0])) {
            InformeCsv.escribir(args);
            return;
        }
        SpringApplication.run(VulnFollowUpApplication.class, args);
    }
}
