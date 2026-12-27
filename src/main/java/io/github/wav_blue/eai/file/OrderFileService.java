package io.github.wav_blue.eai.file;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import io.github.wav_blue.eai.EaiProperties;
import io.github.wav_blue.eai.entity.Order;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 주문을 CSV 파일로 내보낸다.
 * - 저장된 파일은 회계팀에서 사용한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderFileService {

	private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmssSSS");

	private final OrderCsvWriter csvWriter;
	private final FileSender fileSender;
	private final EaiProperties properties;

	/** 저장된 주문을 CSV 파일 하나로 내보낸다. 실패해도 주문과 운송 등록에 영향을 주지 않도록 로그만 남긴다. */
	public void send(List<Order> orders) {
		String fileName = "%s_%s.csv".formatted(properties.applicantName(), LocalDateTime.now().format(TIMESTAMP));
		try {
			fileSender.send(fileName, csvWriter.write(orders));
		}
		catch (IOException | RuntimeException e) {
			log.error("CSV 전송 실패: {}, 주문 {}건", fileName, orders.size(), e);
		}
	}
}
