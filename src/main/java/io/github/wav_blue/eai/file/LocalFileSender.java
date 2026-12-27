package io.github.wav_blue.eai.file;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * FTP 연동 전에 파일 내용을 확인할 수 있도록 로컬 폴더에 저장한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LocalFileSender implements FileSender {

	private final FileProperties properties;

	@Override
	public void send(String fileName, byte[] content) throws IOException {
		Path file = Files.write(properties.outputDir().resolve(fileName), content, StandardOpenOption.CREATE_NEW,
				StandardOpenOption.WRITE);
		log.info("CSV 저장: {}", file.toAbsolutePath());
	}
}
