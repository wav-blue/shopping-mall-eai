package io.github.wav_blue.eai;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * application.yaml의 eai 설정. 값이 잘못되면 기동에 실패한다.
 */
@Validated
@ConfigurationProperties("eai")
public record EaiProperties(
		@NotBlank String applicantKey,
		@NotBlank String applicantName
) {
}
