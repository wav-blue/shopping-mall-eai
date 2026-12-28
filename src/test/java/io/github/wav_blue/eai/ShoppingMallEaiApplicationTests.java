package io.github.wav_blue.eai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import com.zaxxer.hikari.HikariDataSource;
import io.github.wav_blue.eai.file.FileSender;
import io.github.wav_blue.eai.file.PendingFileSender;
import io.github.wav_blue.eai.file.PendingFileStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.scheduling.config.CronTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class ShoppingMallEaiApplicationTests {

	@Autowired
	private ScheduledTaskHolder scheduledTaskHolder;

	@Autowired
	private PendingFileStore pendingFileStore;

	@Autowired
	private PendingFileSender pendingFileSender;

	@MockitoBean
	private FileSender fileSender;

	@Test
	void contextLoads() {
	}

	@Test
	void 배치가_설정한_주기로_등록된다(@Value("${eai.shipment.batch-cron}") String shipmentCron,
			@Value("${eai.ftp.batch-cron}") String ftpCron) {
		assertThat(scheduledTaskHolder.getScheduledTasks())
				.extracting(scheduled -> ((CronTask) scheduled.getTask()).getExpression())
				.containsExactlyInAnyOrder(shipmentCron, ftpCron);
	}

	@Test
	void 주문과_운송이_서로_다른_DB를_사용한다(@Autowired JdbcTemplate orderJdbcTemplate,
			@Autowired @Qualifier("shipment") JdbcTemplate shipmentJdbcTemplate,
			@Autowired JdbcTransactionManager transactionManager) {
		assertThat(((HikariDataSource) orderJdbcTemplate.getDataSource()).getJdbcUrl()).endsWith("/TEST");
		assertThat(((HikariDataSource) shipmentJdbcTemplate.getDataSource()).getJdbcUrl()).endsWith("/TEST_SHIPMENT");
		assertThat(transactionManager.getDataSource()).isSameAs(orderJdbcTemplate.getDataSource());
	}

	@Test
	void CSV를_다른_스레드에서_전송한다() throws Exception {
		String fileName = "async_%d.csv".formatted(System.nanoTime());
		CompletableFuture<Thread> sendingThread = new CompletableFuture<>();
		doAnswer(invocation -> sendingThread.complete(Thread.currentThread()))
				.when(fileSender).send(eq(fileName), any());
		pendingFileStore.write(fileName, "내용".getBytes());
		pendingFileStore.confirm(fileName);

		pendingFileSender.sendAsync(fileName);

		assertThat(sendingThread.get(10, TimeUnit.SECONDS)).isNotSameAs(Thread.currentThread());
	}

}
