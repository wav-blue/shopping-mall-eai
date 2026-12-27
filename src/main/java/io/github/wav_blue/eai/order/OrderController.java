package io.github.wav_blue.eai.order;

import java.io.IOException;
import java.util.List;

import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.file.OrderFileService;
import io.github.wav_blue.eai.order.parser.OrderXmlParser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

	private final OrderXmlParser orderXmlParser;
	private final OrderService orderService;
	private final OrderFileService orderFileService;

	@PostMapping(path = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public void upload(@RequestPart("file") MultipartFile file) throws IOException {
		List<Order> savedOrders = orderService.save(orderXmlParser.parse(file.getBytes()));
		// DB에 저장된 주문을 CSV로 내보낸다.
		orderFileService.send(savedOrders);
	}
}
