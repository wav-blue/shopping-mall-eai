package io.github.wav_blue.eai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ShoppingMallEaiApplication {

	public static void main(String[] args) {
		SpringApplication.run(ShoppingMallEaiApplication.class, args);
	}

}
