package io.github.wav_blue.eai.file;

import java.io.IOException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 보관 중인 파일을 전송하고, 성공하면 지운다. 실패한 파일은 남겨 두어 {@link FtpSendBatch}가 다시 시도하게 한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PendingFileSender {

	private final PendingFileStore pendingFileStore;
	private final FileSender fileSender;

	/** 전송이 끝나기를 기다리지 않는다. */
	@Async("applicationTaskExecutor")
	public void sendAsync(String fileName) {
		send(fileName);
	}

	/** 즉시 전송과 배치가 같은 파일을 동시에 보내지 않도록 한 번에 하나씩 전송한다. */
	public synchronized void send(String fileName) {
		// 기다리는 동안 다른 쪽에서 이미 전송한 파일
		if (!pendingFileStore.exists(fileName)) {
			return;
		}
		try {
			fileSender.send(fileName, pendingFileStore.read(fileName));
			pendingFileStore.delete(fileName);
		}
		catch (IOException | RuntimeException e) {
			log.error("CSV 전송 실패: {}. 배치가 다시 시도합니다.", fileName, e);
		}
	}
}
