package io.github.wav_blue.eai.order;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.wav_blue.eai.order.parser.FlatOrderXmlParser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderController.class)
@Import(FlatOrderXmlParser.class)
class OrderControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void 샘플_파일을_변환해_응답한다() throws Exception {
		byte[] sample = new ClassPathResource("xml_data.xml").getContentAsByteArray();

		mockMvc.perform(multipart("/order/upload").file("file", sample))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(3))
				.andExpect(jsonPath("$[0].name").value("이영희"))
				.andExpect(jsonPath("$[0].itemName").value("우산"));
	}

	@Test
	void 파일이_없으면_400() throws Exception {
		mockMvc.perform(multipart("/order/upload"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("FILE_REQUIRED"));
	}

	@Test
	void 지원하지_않는_형식이면_400() throws Exception {
		mockMvc.perform(multipart("/order/upload").file("file", "<ITEM>".getBytes()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_XML_FORMAT"))
				.andExpect(jsonPath("$.message").value("지원하지 않는 XML 형식입니다."));
	}
}
