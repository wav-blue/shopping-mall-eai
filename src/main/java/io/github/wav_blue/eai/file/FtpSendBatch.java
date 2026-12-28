package io.github.wav_blue.eai.file;

import java.io.IOException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 전송하지 못한 CSV의 재시도 배치. 주기는 application.yaml의 eai.ftp.batch-cron으로 정한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FtpSendBatch {

	private final PendingFileStore pendingFileStore;
	private final PendingFileSender pendingFileSender;

	/** 남아 있는 파일을 오래된 순으로 전송한다. 또 실패한 파일은 다음 주기에 다시 시도한다. */
	@Scheduled(cron = "${eai.ftp.batch-cron}")
	public void run() {
		try {
			pendingFileStore.findAll().forEach(pendingFileSender::send);
		}
		catch (IOException | RuntimeException e) {
			log.error("전송할 CSV 목록을 읽지 못했습니다.", e);
		}
	}
}
