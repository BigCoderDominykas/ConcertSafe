package lt.concertsafe;

import org.springframework.boot.SpringApplication;

public class TestConcertSafeApplication {

	public static void main(String[] args) {
		SpringApplication.from(ConcertSafeApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
