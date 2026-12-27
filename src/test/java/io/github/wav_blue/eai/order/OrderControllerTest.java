package io.github.wav_blue.eai.order;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.entity.OrderStatus;
import io.github.wav_blue.eai.file.OrderFileService;
import io.github.wav_blue.eai.order.parser.FlatOrderXmlParser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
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

	@MockitoBean
	private OrderFileService orderFileService;

	@Test
	void 변환한_주문을_저장하고_CSV로_내보낸_뒤_본문_없이_200() throws Exception {
		List<Order> saved = List.of(
				new Order("A001", "KEY", "U1", "I1", "홍길동", "서울", "우산", "100", OrderStatus.ORDER_SAVED));
		when(orderService.save(any())).thenReturn(saved);
		byte[] sample = new ClassPathResource("xml_data.xml").getContentAsByteArray();

		mockMvc.perform(multipart("/order/upload").file("file", sample))
				.andExpect(status().isOk())
				.andExpect(content().string(""));

		verify(orderService).save(argThat(lines -> lines.size() == 3 && lines.getFirst().name().equals("이영희")));
		verify(orderFileService).send(saved);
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
		doThrow(new CannotCreateTransactionException("연결"), new DataIntegrityViolationException("제약"))
				.when(orderService).save(any());

		mockMvc.perform(multipart("/order/upload").file("file", sample))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.code").value("DB_CONNECTION_FAILED"));
		mockMvc.perform(multipart("/order/upload").file("file", sample))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("DB_CONSTRAINT_VIOLATION"));

		verifyNoInteractions(orderFileService);
	}
}
