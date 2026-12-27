package io.github.wav_blue.eai.order.parser;

import java.io.IOException;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import io.github.wav_blue.eai.exception.EaiException;
import io.github.wav_blue.eai.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/**
 * 루트 태그 없이 HEADER(주문자)와 ITEM(상품)이 나열된 형식.
 * ITEM의 주문자는 위치가 아니라 USER_ID가 같은 HEADER로 찾는다.
 */
@Slf4j
@Component
public class FlatOrderXmlParser implements OrderXmlParser {

	private static final Charset MS949 = Charset.forName("MS949");

	private record Header(String name, String address) {
	}

	@Override
	public List<OrderLine> parse(byte[] xml) {
		Map<String, Header> headers = new LinkedHashMap<>();
		List<Element> items = new ArrayList<>();

		for (Element element : children(readRoot(decode(xml)))) {
			switch (element.getTagName()) {
				case "HEADER" -> addHeader(headers, element);
				case "ITEM" -> items.add(element);
				default -> throw new EaiException(ErrorCode.UNKNOWN_XML_TAG, element.getTagName());
			}
		}
		logHeadersWithoutItem(headers, items);
		return items.stream().map(item -> toOrderLine(item, headers)).toList();
	}

	/** ITEM이 없는 HEADER는 결과에 포함되지 않으므로 여기서 기록한다. */
	private void logHeadersWithoutItem(Map<String, Header> headers, List<Element> items) {
		Set<String> itemUserIds = items.stream().map(item -> text(item, "USER_ID")).collect(Collectors.toSet());
		headers.keySet().stream()
				.filter(userId -> !itemUserIds.contains(userId))
				.forEach(userId -> log.warn("상품 정보가 없는 고객 : USER_ID={}", userId));
	}

	private void addHeader(Map<String, Header> headers, Element element) {
		String userId = text(element, "USER_ID");
		Header header = new Header(text(element, "NAME"), text(element, "ADDRESS"));
		Header previous = headers.putIfAbsent(userId, header);
		if (previous != null && !previous.equals(header)) {
			throw new EaiException(ErrorCode.DUPLICATE_HEADER, userId);
		}
	}

	private OrderLine toOrderLine(Element item, Map<String, Header> headers) {
		String userId = text(item, "USER_ID");
		Header header = userId == null ? null : headers.get(userId);
		return new OrderLine(
				userId,
				header == null ? null : header.name(),
				header == null ? null : header.address(),
				text(item, "ITEM_ID"),
				text(item, "ITEM_NAME"),
				text(item, "PRICE"));
	}

	/** 이 형식에는 루트 태그가 없으므로 임시 루트로 감싸서 읽는다. */
	private Element readRoot(String content) {
		String body = content.replaceFirst("^\\uFEFF?\\s*<\\?xml[^>]*\\?>", "").replaceFirst("^\\uFEFF", "");
		try {
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			// 외부 엔티티 공격(XXE) 방지
			factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
			DocumentBuilder builder = factory.newDocumentBuilder();
			builder.setErrorHandler(new DefaultHandler());
			return builder.parse(new InputSource(new StringReader("<ORDERS>" + body + "</ORDERS>")))
					.getDocumentElement();
		} catch (SAXException e) {
			throw new EaiException(ErrorCode.INVALID_XML_FORMAT, e);
		} catch (ParserConfigurationException | IOException e) {
			throw new IllegalStateException("XML 파서를 사용할 수 없습니다.", e);
		}
	}

	private String decode(byte[] xml) {
		try {
			return decode(xml, StandardCharsets.UTF_8);
		} catch (CharacterCodingException notUtf8) {
			try {
				return decode(xml, MS949);
			} catch (CharacterCodingException e) {
				throw new EaiException(ErrorCode.UNSUPPORTED_ENCODING, e);
			}
		}
	}

	private String decode(byte[] xml, Charset charset) throws CharacterCodingException {
		// newDecoder()는 잘못된 바이트를 치환하지 않고 예외를 던진다.
		return charset.newDecoder().decode(ByteBuffer.wrap(xml)).toString();
	}

	private static String text(Element parent, String tag) {
		return children(parent).stream()
				.filter(child -> child.getTagName().equals(tag))
				.map(child -> child.getTextContent().strip())
				.filter(value -> !value.isEmpty())
				.findFirst()
				.orElse(null);
	}

	private static List<Element> children(Element parent) {
		List<Element> result = new ArrayList<>();
		for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
			if (node instanceof Element element) {
				result.add(element);
			}
		}
		return result;
	}
}
