package io.github.wav_blue.eai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.scheduling.config.CronTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;

@SpringBootTest
class ShoppingMallEaiApplicationTests {

	@Autowired
	private ScheduledTaskHolder scheduledTaskHolder;

	@Test
	void contextLoads() {
	}

	@Test
	void 운송_등록_배치가_설정한_주기로_등록된다(@Value("${eai.shipment.batch-cron}") String batchCron) {
		assertThat(scheduledTaskHolder.getScheduledTasks()).singleElement()
				.satisfies(scheduled -> assertThat(scheduled.getTask()).isInstanceOfSatisfying(CronTask.class,
						task -> assertThat(task.getExpression()).isEqualTo(batchCron)));
	}

}
