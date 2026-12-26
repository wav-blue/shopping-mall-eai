package io.github.wav_blue.eai.order.parser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import io.github.wav_blue.eai.exception.EaiException;
import io.github.wav_blue.eai.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;

class FlatOrderXmlParserTest {

	private static final String ORDER = """
			<ITEM><USER_ID>U1</USER_ID><ITEM_ID>I1</ITEM_ID><ITEM_NAME>우산</ITEM_NAME><PRICE>100</PRICE></ITEM>
			<HEADER><USER_ID>U1</USER_ID><NAME>김철수</NAME><ADDRESS>서울</ADDRESS></HEADER>
			""";

	private final FlatOrderXmlParser parser = new FlatOrderXmlParser();

	@Test
	void 샘플_파일을_USER_ID로_연결해_읽는다() throws IOException {
		List<OrderLine> lines = parser.parse(new ClassPathResource("xml_data.xml").getContentAsByteArray());

		assertThat(lines).containsExactly(
				new OrderLine("USER02", "이영희", "서울특별시 서초구", "ITEM01", "우산", "19000"),
				new OrderLine("USER03", null, null, "ITEM02", "양말", "4500"),
				new OrderLine("USER01", "홍길동", "서울특별시 강남구", "ITEM03", "벨트", "15000"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "\uFEFF", "<?xml version=\"1.0\" encoding=\"UTF-8\"?>",
			"\uFEFF<?xml version=\"1.0\"?>" })
	void UTF8과_BOM과_XML_선언을_지원한다(String prefix) {
		assertThat(parse(prefix + ORDER)).containsExactly(new OrderLine("U1", "김철수", "서울", "I1", "우산", "100"));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			INVALID_XML_FORMAT | <ITEM><USER_ID>U1</USER_ID>
			INVALID_XML_FORMAT | 그냥 텍스트 <
			INVALID_XML_FORMAT | <!DOCTYPE a [<!ENTITY x SYSTEM "file:///etc/passwd">]><ITEM><USER_ID>&x;</USER_ID></ITEM>
			UNKNOWN_XML_TAG    | <OTHER/>
			DUPLICATE_HEADER   | <HEADER><USER_ID>U1</USER_ID><NAME>A</NAME></HEADER><HEADER><USER_ID>U1</USER_ID><NAME>B</NAME></HEADER>
			""")
	void 지원하지_않는_형식은_거부한다(ErrorCode expected, String xml) {
		assertErrorCode(expected, xml.getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void UTF8도_EUC_KR도_아니면_거부한다() {
		assertErrorCode(ErrorCode.UNSUPPORTED_ENCODING, new byte[] { (byte) 0xFF });
	}

	@Test
	void 문제가_된_값을_메시지에_담는다() {
		assertThatThrownBy(() -> parse("<OTHER/>")).hasMessage("알 수 없는 태그가 있습니다. (OTHER)");
	}

	private void assertErrorCode(ErrorCode expected, byte[] xml) {
		assertThatThrownBy(() -> parser.parse(xml))
				.isInstanceOfSatisfying(EaiException.class, e -> assertThat(e.getErrorCode()).isEqualTo(expected));
	}

	private List<OrderLine> parse(String xml) {
		return parser.parse(xml.getBytes(StandardCharsets.UTF_8));
	}
}
