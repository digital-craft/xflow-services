package map.service.xflow_map_service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import map.service.xflow_map_service.repositories.PlanRepository;

// import java.util.UUID;

@SpringBootApplication
public class XflowMapServiceApplication {
	// private static final UUID DEFAULT_TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000000");

	public static void main(String[] args) {
		SpringApplication.run(XflowMapServiceApplication.class, args);
	}

	@Bean
	CommandLineRunner initDatabase(PlanRepository repository) {
		return args -> {
			System.out.println("🚀 XFlow Map Service launched !!!");
		};
	}

}
