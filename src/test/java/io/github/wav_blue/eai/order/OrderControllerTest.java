package io.github.wav_blue.eai.order;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.wav_blue.eai.order.parser.FlatOrderXmlParser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.CannotCreateTransactionException;

@WebMvcTest(OrderController.class)
@Import(FlatOrderXmlParser.class)
class OrderControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OrderService orderService;

	@Test
	void 변환한_주문을_저장하고_본문_없이_200() throws Exception {
		byte[] sample = new ClassPathResource("xml_data.xml").getContentAsByteArray();

		mockMvc.perform(multipart("/order/upload").file("file", sample))
				.andExpect(status().isOk())
				.andExpect(content().string(""));

		verify(orderService).save(argThat(lines -> lines.size() == 3 && lines.getFirst().name().equals("이영희")));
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

		verifyNoInteractions(orderService);
	}

	@Test
	void DB_오류를_에러_코드로_응답한다() throws Exception {
		byte[] sample = new ClassPathResource("xml_data.xml").getContentAsByteArray();
		doThrow(new CannotCreateTransactionException("연결"), new DataIntegrityViolationException("제약"),
				new DuplicateKeyException("중복"))
				.when(orderService).save(any());

		mockMvc.perform(multipart("/order/upload").file("file", sample))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.code").value("DB_CONNECTION_FAILED"));
		mockMvc.perform(multipart("/order/upload").file("file", sample))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("DB_CONSTRAINT_VIOLATION"));
		mockMvc.perform(multipart("/order/upload").file("file", sample))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("ORDER_ID_CONFLICT"));
	}
}
