package io.github.wav_blue.eai.common;

import java.util.ArrayList;
import java.util.List;

import io.github.wav_blue.eai.exception.EaiException;
import io.github.wav_blue.eai.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * ORDER_ID, SHIPMENT_ID에 쓰는 ID(대문자 1자 + 숫자 3자리)를 순서대로 만든다. A001 ... A999, B001 ... Z999
 */
@Slf4j
@Component
public class SequentialIdGenerator implements IdGenerator {

	private static final String FIRST_ID = "A001";

	/** 숫자의 최대 자릿수. 늘리려면 DB 컬럼 길이와 Repository의 마지막 ID 조회 SQL도 함께 바꿔야 한다. */
	private static final int MAX_DIGITS = 3;

	@Override
	public List<String> nextIds(String idName, String lastId, int count) {
		List<String> ids = new ArrayList<>(count);
		String last = lastId;
		for (int i = 0; i < count; i++) {
			String id = last == null ? FIRST_ID : next(last);
			if (last != null && id.charAt(0) != last.charAt(0)) {
				log.warn("{}의 대문자가 바뀌었습니다: {} -> {}", idName, last, id);
			}
			ids.add(id);
			last = id;
		}
		return ids;
	}

	private String next(String id) {
		char letter = id.charAt(0);
		String digits = id.substring(1);
		if (!digits.matches("9+")) {
			return toId(letter, Long.parseLong(digits) + 1, digits.length());
		}
		if (letter != 'Z') {
			return toId((char) (letter + 1), 1, digits.length());
		}
		if (digits.length() >= MAX_DIGITS) {
			throw new EaiException(ErrorCode.SEQUENTIAL_ID_EXHAUSTED);
		}
		return toId('A', 1, digits.length() + 1);
	}

	private String toId(char letter, long number, int length) {
		return letter + ("%0" + length + "d").formatted(number);
	}
}
