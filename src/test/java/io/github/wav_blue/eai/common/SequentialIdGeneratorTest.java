package io.github.wav_blue.eai.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import io.github.wav_blue.eai.exception.EaiException;
import io.github.wav_blue.eai.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class SequentialIdGeneratorTest {

	private final SequentialIdGenerator generator = new SequentialIdGenerator();

	@Test
	void 마지막_ID_다음부터_발급한다() {
		assertThat(nextIds(null, 2)).containsExactly("A001", "A002");
		assertThat(nextIds("A998", 3)).containsExactly("A999", "B001", "B002");
		assertThat(nextIds("B000", 1)).containsExactly("B001");
	}

	@Test
	void ID가_부족하면_실패한다() {
		assertThat(nextIds("Z998", 1)).containsExactly("Z999");
		assertThatThrownBy(() -> nextIds("Z998", 2)).isInstanceOfSatisfying(EaiException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.SEQUENTIAL_ID_EXHAUSTED));
	}

	@Test
	void 대문자가_바뀔_때마다_WARN_로그를_남긴다(CapturedOutput output) {
		nextIds("A998", 1001);

		assertThat(output.getOut().lines().filter(line -> line.contains("WARN"))).satisfiesExactly(
				line -> assertThat(line).contains("ORDER_ID", "A999 -> B001"),
				line -> assertThat(line).contains("ORDER_ID", "B999 -> C001"));
	}

	@Test
	void 대문자가_바뀌지_않으면_WARN_로그를_남기지_않는다(CapturedOutput output) {
		nextIds(null, 2);
		nextIds("B001", 1);

		assertThat(output.getOut()).doesNotContain("WARN");
	}

	private List<String> nextIds(String lastId, int count) {
		return generator.nextIds("ORDER_ID", lastId, count);
	}
}
