package io.github.wav_blue.eai.file;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import io.github.wav_blue.eai.entity.Order;
import org.springframework.stereotype.Component;

/**
 * 주문을 CSV로 바꾼다. 첫 줄은 컬럼명이고, 줄바꿈은 CRLF이다.
 */
@Component
public class OrderCsvWriter {

	/** Excel이 UTF-8로 인식하도록 파일 맨 앞에 붙인다. */
	private static final String BOM = "\uFEFF";

	private static final List<String> COLUMNS = List.of("ORDER_ID", "APPLICANT_KEY", "USER_ID", "ITEM_ID", "NAME",
			"ADDRESS", "ITEM_NAME", "PRICE");

	public byte[] write(List<Order> orders) {
		return Stream.concat(Stream.of(COLUMNS), orders.stream().map(this::toRow))
				.map(this::toLine)
				.collect(Collectors.joining("", BOM, ""))
				.getBytes(StandardCharsets.UTF_8);
	}

	/** 값의 순서는 COLUMNS와 같아야 한다. */
	private List<String> toRow(Order order) {
		return List.of(order.orderId(), order.applicantKey(), order.userId(), order.itemId(), order.name(),
				order.address(), order.itemName(), order.price());
	}

	private String toLine(List<String> values) {
		return values.stream().map(this::escape).collect(Collectors.joining(",", "", "\r\n"));
	}

	private String escape(String value) {
		boolean needsQuotes = value.chars().anyMatch(c -> c == ',' || c == '"' || c == '\r' || c == '\n');
		return needsQuotes ? '"' + value.replace("\"", "\"\"") + '"' : value;
	}
}
