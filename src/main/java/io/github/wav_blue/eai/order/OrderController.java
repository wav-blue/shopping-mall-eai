package io.github.wav_blue.eai.order;

import java.io.IOException;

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

	@PostMapping(path = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public void upload(@RequestPart("file") MultipartFile file) throws IOException {
		orderService.save(orderXmlParser.parse(file.getBytes()));
	}
}
