package io.github.wav_blue.eai.common;

import java.util.List;

/**
 * ORDER_ID, SHIPMENT_ID를 발급한다. 발급 규칙을 바꾸려면 구현체를 교체한다.
 */
public interface IdGenerator {

	/**
	 * @param idName 로그에 남길 ID 이름
	 * @param lastId 마지막으로 사용한 ID. 없으면 null
	 * @return lastId 다음부터 순서대로 발급한 ID count개
	 */
	List<String> nextIds(String idName, String lastId, int count);
}
