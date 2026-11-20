package tn.ensi.psm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import tn.ensi.psm.config.DiagnosticBaseDeDonnees;

@SpringBootApplication
public class PsmApplication {

	public static void main(String[] args) {
		// En production : écrit dans les logs si la base MySQL est joignable (et sinon pourquoi)
		DiagnosticBaseDeDonnees.verifier();
		SpringApplication.run(PsmApplication.class, args);
	}

}
