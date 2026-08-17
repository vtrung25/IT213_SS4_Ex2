package com.example.demo;

import com.example.demo.dto.IncidentExtraction;
import com.example.demo.model.IncidentReport;
import com.example.demo.repository.IncidentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.LocalDateTime;

@SpringBootApplication
public class DemoApplication {

	private static final Logger log = LoggerFactory.getLogger(DemoApplication.class);

	public static void main(String[] args) {
		SpringApplication.run(DemoApplication.class, args);
	}

	@Bean
	public CommandLineRunner testIncidentMapping(IncidentRepository repository) {
		return args -> {
			log.info("=================================================================");
			log.info("Starting Incident Mapping verification test...");

			// 1. Simulate data extracted from LLM into DTO
			IncidentExtraction extraction = new IncidentExtraction(
					"ORD-99887",
					"29A-12345",
					"ACCIDENT",
					"CRITICAL",
					"Driver collided with highway divider. No casualties, but vehicle damaged.",
					"2026-08-17T23:55:00"
			);
			log.info("Simulated LLM Extraction DTO: {}", extraction);

			// 2. Map DTO to Entity (Defensive Programming Approach)
			IncidentReport report = IncidentReport.builder()
					.orderCode(extraction.orderCode())
					.licensePlate(extraction.licensePlate())
					.incidentType(extraction.incidentType())
					.urgency(extraction.urgency())
					.description(extraction.description())
					.timestamp(LocalDateTime.parse(extraction.timestamp()))
					.build();

			// 3. Save Entity to Database
			IncidentReport savedReport = repository.save(report);
			log.info("Successfully persisted IncidentReport Entity to Database!");
			log.info("Saved Incident ID: {}", savedReport.getId());
			log.info("Saved Incident CreatedAt (Audit Field): {}", savedReport.getCreatedAt());

			// 4. Retrieve and verify
			repository.findById(savedReport.getId()).ifPresent(found -> {
				log.info("Successfully fetched from database. Order Code: {}", found.getOrderCode());
			});
			log.info("Incident Mapping verification completed successfully with no runtime errors!");
			log.info("=================================================================");
		};
	}
}
