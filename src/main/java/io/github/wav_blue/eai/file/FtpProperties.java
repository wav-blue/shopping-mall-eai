package io.github.wav_blue.eai.file;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * application.yaml의 eai.ftp 설정
 *
 * @param path CSV를 업로드할 폴더. '/'로 시작하지 않으면 로그인 직후의 폴더를 기준으로 한다.
 * @param pendingDir 전송할 CSV를 보관하는 로컬 폴더. 상대 경로는 실행 위치를 기준으로 한다.
 */
@Validated
@ConfigurationProperties("eai.ftp")
public record FtpProperties(
		@NotBlank String host,
		@Min(1) @Max(65535) int port,
		@NotBlank String username,
		@NotBlank String password,
		@NotBlank String path,
		@NotBlank String pendingDir
) {
}
