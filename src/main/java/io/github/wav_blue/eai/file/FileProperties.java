package io.github.wav_blue.eai.file;

import java.nio.file.Path;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * application.yaml의 eai.file 설정
 *
 * @param outputDir CSV를 저장할 폴더
 */
@Validated
@ConfigurationProperties("eai.file")
public record FileProperties(
		@NotNull Path outputDir
) {
}
