package io.github.wav_blue.eai.file;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import io.github.wav_blue.eai.EaiProperties;
import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.exception.EaiException;
import io.github.wav_blue.eai.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 주문을 CSV 파일로 만들어 전송 대기 폴더에 넣고, 주문이 커밋되면 바로 전송한다. 실패한 파일은 {@link FtpSendBatch}가 다시 시도한다.
 * - 전송된 파일은 회계팀에서 사용한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderFileService {

	private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmssSSS");

	private final OrderCsvWriter csvWriter;
	private final PendingFileStore pendingFileStore;
	private final PendingFileSender pendingFileSender;
	private final EaiProperties properties;

	/**
	 * 주문을 저장하는 트랜잭션 안에서 호출한다. 커밋되면 전송을 시작하고, 롤백되면 파일을 지운다.
	 * @throws EaiException 파일을 만들지 못한 경우. 회계 데이터가 누락되지 않도록 주문 저장도 롤백한다.
	 */
	public void prepare(List<Order> orders) {
		String fileName = "%s_%s.csv".formatted(properties.applicantName(), LocalDateTime.now().format(TIMESTAMP));
		try {
			pendingFileStore.write(fileName, csvWriter.write(orders));
		}
		catch (IOException e) {
			throw new EaiException(ErrorCode.FILE_SAVE_FAILED, e);
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				complete(fileName, status);
			}
		});
	}

	/** 트랜잭션이 이미 끝났으므로 실패해도 예외를 던지지 않고 로그만 남긴다. */
	private void complete(String fileName, int status) {
		try {
			switch (status) {
				case TransactionSynchronization.STATUS_COMMITTED -> {
					pendingFileStore.confirm(fileName);
					pendingFileSender.sendAsync(fileName);
				}
				case TransactionSynchronization.STATUS_ROLLED_BACK -> pendingFileStore.discard(fileName);
				default -> log.error("주문 저장 여부를 알 수 없어 CSV를 전송하지 않습니다: {}.tmp", fileName);
			}
		}
		catch (IOException | RuntimeException e) {
			log.error("CSV 대기 파일 처리 또는 전송 시작 실패: {}, 트랜잭션 상태={}", fileName, status, e);
		}
	}
}
