package com.tempertime.tempertime_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class TempertimeApiApplication {

	public static void main(String[] args) {
		// The JDBC driver sends the JVM zone to Postgres, which rejects legacy IDs like America/Buenos_Aires.
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
		SpringApplication.run(TempertimeApiApplication.class, args);
	}

}
