package io.github.wav_blue.eai.order.parser;

import java.util.List;

import io.github.wav_blue.eai.exception.EaiException;

/**
 * 주문 XML을 읽는다. XML 형식이 바뀌면 구현체를 교체한다.
 */
public interface OrderXmlParser {

	/**
	 * @throws EaiException 구현체가 지원하는 형식이 아닌 경우
	 */
	List<OrderLine> parse(byte[] xml);
}
