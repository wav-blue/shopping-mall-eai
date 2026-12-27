package io.github.wav_blue.eai.file;

import java.io.IOException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * CSV 전송 배치. 주기는 application.yaml의 eai.ftp.batch-cron으로 정한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FtpSendBatch {

	private final PendingFileStore pendingFileStore;
	private final FileSender fileSender;

	/** 대기 중인 파일을 오래된 순으로 전송한다. 실패한 파일은 남겨 두고 다음 주기에 다시 시도한다. */
	@Scheduled(cron = "${eai.ftp.batch-cron}")
	public void run() {
		try {
			pendingFileStore.findAll().forEach(this::send);
		}
		catch (IOException | RuntimeException e) {
			log.error("전송할 CSV 목록을 읽지 못했습니다.", e);
		}
	}

	private void send(String fileName) {
		try {
			fileSender.send(fileName, pendingFileStore.read(fileName));
			pendingFileStore.delete(fileName);
		}
		catch (IOException | RuntimeException e) {
			log.error("CSV 전송 실패: {}. 다음 주기에 다시 시도합니다.", fileName, e);
		}
	}
}
