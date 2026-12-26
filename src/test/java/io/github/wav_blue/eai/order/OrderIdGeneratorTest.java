package io.github.wav_blue.eai.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.wav_blue.eai.exception.EaiException;
import org.junit.jupiter.api.Test;

class OrderIdGeneratorTest {

	private final OrderIdGenerator generator = new OrderIdGenerator();

	@Test
	void 마지막_ID_다음부터_발급한다() {
		assertThat(generator.nextIds(null, 2)).containsExactly("A001", "A002");
		assertThat(generator.nextIds("A998", 3)).containsExactly("A999", "B000", "B001");
		assertThat(generator.nextIds("Z998", 1)).containsExactly("Z999");
	}

	@Test
	void ID가_부족하면_실패한다() {
		assertThatThrownBy(() -> generator.nextIds("Z998", 2)).isInstanceOf(EaiException.class);
	}
}
