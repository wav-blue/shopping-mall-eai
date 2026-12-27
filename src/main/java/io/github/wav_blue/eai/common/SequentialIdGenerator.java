package io.github.wav_blue.eai.common;

import java.util.List;
import java.util.stream.IntStream;

import io.github.wav_blue.eai.exception.EaiException;
import io.github.wav_blue.eai.exception.ErrorCode;
import org.springframework.stereotype.Component;

/**
 * ORDER_ID, SHIPMENT_ID에 쓰는 ID(대문자 1자 + 숫자 3자리)를 순서대로 만든다. A001 ... A999, B000 ... Z999
 */
@Component
public class SequentialIdGenerator {

	private static final int NUMBERS_PER_LETTER = 1000;
	private static final int MAX_SEQUENCE = 26 * NUMBERS_PER_LETTER - 1;

	/**
	 * @param lastId 마지막으로 사용한 ID. 없으면 null
	 */
	public List<String> nextIds(String lastId, int count) {
		int last = lastId == null ? 0 : toSequence(lastId);
		if (last + count > MAX_SEQUENCE) {
			throw new EaiException(ErrorCode.SEQUENTIAL_ID_EXHAUSTED);
		}
		return IntStream.rangeClosed(last + 1, last + count).mapToObj(this::toId).toList();
	}

	private int toSequence(String id) {
		return (id.charAt(0) - 'A') * NUMBERS_PER_LETTER + Integer.parseInt(id.substring(1));
	}

	private String toId(int sequence) {
		return "%c%03d".formatted('A' + sequence / NUMBERS_PER_LETTER, sequence % NUMBERS_PER_LETTER);
	}
}
