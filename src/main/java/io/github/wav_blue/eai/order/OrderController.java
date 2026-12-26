package io.github.wav_blue.eai.order;

import java.io.IOException;
import java.util.List;

import io.github.wav_blue.eai.order.parser.OrderLine;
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

	@PostMapping(path = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public List<OrderLine> upload(@RequestPart("file") MultipartFile file) throws IOException {
		return orderXmlParser.parse(file.getBytes());
	}
}
