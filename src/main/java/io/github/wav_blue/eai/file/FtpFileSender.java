package io.github.wav_blue.eai.file;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPFile;
import org.apache.commons.net.ftp.FTPReply;
import org.springframework.stereotype.Component;

/**
 * FTP 서버에 파일을 업로드한다. 보낼 때마다 새로 접속한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FtpFileSender implements FileSender {

	/** 서버가 응답하지 않을 때 전송 배치가 계속 기다리지 않도록 제한한다. */
	private static final Duration TIMEOUT = Duration.ofSeconds(10);

	private final FtpProperties properties;

	@Override
	public void send(String fileName, byte[] content) throws IOException {
		FTPClient client = new FTPClient();
		try {
			connect(client);
			upload(client, fileName, content);
		}
		finally {
			disconnect(client);
		}
		log.info("CSV 업로드: {}", fileName);
	}

	private void connect(FTPClient client) throws IOException {
		// 한글 파일명이 깨지지 않도록 접속하기 전에 지정한다.
		client.setControlEncoding(StandardCharsets.UTF_8.name());
		client.setConnectTimeout((int) TIMEOUT.toMillis());
		client.setDefaultTimeout((int) TIMEOUT.toMillis());
		client.setDataTimeout(TIMEOUT);

		client.connect(properties.host(), properties.port());
		check(FTPReply.isPositiveCompletion(client.getReplyCode()), client, "접속");
		check(client.login(properties.username(), properties.password()), client, "로그인");
		client.enterLocalPassiveMode();
		check(client.setFileType(FTP.BINARY_FILE_TYPE), client, "전송 형식 설정");
	}

	private void upload(FTPClient client, String fileName, byte[] content) throws IOException {
		check(client.changeWorkingDirectory(properties.path()), client, "폴더 이동(" + properties.path() + ")");
		FTPFile existing = find(client, fileName);
		if (existing != null) {
			// 업로드는 됐지만 응답을 받지 못해 다시 보내는 경우에는 크기가 같다.
			if (existing.getSize() != content.length) {
				throw new IOException("이름이 같고 크기가 다른 파일이 이미 있음: %s (서버 %d바이트, 전송할 파일 %d바이트)"
						.formatted(fileName, existing.getSize(), content.length));
			}
			return;
		}
		check(client.storeFile(fileName, new ByteArrayInputStream(content)), client, "업로드");
	}

	/** 현재 폴더에서 이름이 같은 파일을 찾는다. 없으면 null */
	private FTPFile find(FTPClient client, String fileName) throws IOException {
		FTPFile[] files = client.listFiles();
		// 목록 조회가 거부돼도 빈 배열을 반환하므로 응답을 확인한다.
		check(FTPReply.isPositiveCompletion(client.getReplyCode()), client, "목록 조회");
		return Arrays.stream(files).filter(file -> fileName.equals(file.getName())).findFirst().orElse(null);
	}

	/** FTPClient는 서버가 요청을 거부해도 예외를 던지지 않으므로 결과를 직접 확인한다. */
	private void check(boolean success, FTPClient client, String action) throws IOException {
		if (!success) {
			throw new IOException("FTP %s 실패: %s".formatted(action, client.getReplyString()));
		}
	}

	/** 업로드 결과에 영향을 주지 않도록 종료 중 오류는 로그만 남긴다. */
	private void disconnect(FTPClient client) {
		if (!client.isConnected()) {
			return;
		}
		try {
			client.disconnect();
		}
		catch (IOException e) {
			log.warn("FTP 접속 종료 실패", e);
		}
	}
}
