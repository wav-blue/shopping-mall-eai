package io.github.wav_blue.eai.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import javax.sql.DataSource;

import io.github.wav_blue.eai.EaiProperties;
import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.entity.OrderStatus;
import io.github.wav_blue.eai.exception.EaiException;
import io.github.wav_blue.eai.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class OrderFileServiceTest {

	private static final List<Order> ORDERS = List.of(
			new Order("A001", "KEY", "U1", "I1", "홍길동", "서울", "우산", "100", OrderStatus.ORDER_SAVED));

	@TempDir
	private Path folder;

	private final Connection connection = mock();
	private final PendingFileSender sender = mock();
	private final OrderCsvWriter csvWriter = new OrderCsvWriter();
	private PendingFileStore store;
	private OrderFileService service;
	private TransactionTemplate transaction;

	@BeforeEach
	void setUp() throws SQLException {
		DataSource dataSource = mock();
		when(dataSource.getConnection()).thenReturn(connection);
		transaction = new TransactionTemplate(new JdbcTransactionManager(dataSource));
		store = new PendingFileStore(new FtpProperties("host", 21, "user", "password", "path", folder.toString()));
		service = new OrderFileService(csvWriter, store, sender, new EaiProperties("KEY", "NAME"));
	}

	@Test
	void 커밋된_뒤에만_전송한다() throws IOException {
		transaction.executeWithoutResult(status -> {
			service.prepare(ORDERS);
			assertThat(pendingFiles()).isEmpty();
			verifyNoInteractions(sender);
		});

		assertThat(pendingFiles()).singleElement().satisfies(fileName -> {
			assertThat(fileName).matches("NAME_\\d{8}_\\d{9}\\.csv");
			assertThat(folder.resolve(fileName)).hasBinaryContent(csvWriter.write(ORDERS));
			verify(sender).sendAsync(fileName);
		});
		assertThat(fileCount()).isEqualTo(1);
	}

	@Test
	void 롤백되면_파일을_지운다() throws IOException {
		transaction.executeWithoutResult(status -> {
			service.prepare(ORDERS);
			status.setRollbackOnly();
		});

		assertThat(folder).isEmptyDirectory();
		verifyNoInteractions(sender);
	}

	@Test
	void 커밋_결과를_알_수_없으면_전송하지_않고_남겨_둔다() throws Exception {
		doThrow(new SQLException("연결 끊김")).when(connection).commit();

		assertThatThrownBy(() -> transaction.executeWithoutResult(status -> service.prepare(ORDERS)))
				.isInstanceOf(RuntimeException.class);

		assertThat(pendingFiles()).isEmpty();
		verifyNoInteractions(sender);
		assertThat(fileCount()).isEqualTo(1);
	}

	@Test
	void 파일을_저장하지_못하면_주문도_롤백한다() throws Exception {
		PendingFileStore failing = mock();
		doThrow(new IOException("디스크 부족")).when(failing).write(any(), any());
		OrderFileService failingService = new OrderFileService(csvWriter, failing, sender,
				new EaiProperties("KEY", "NAME"));

		assertThatThrownBy(() -> transaction.executeWithoutResult(status -> failingService.prepare(ORDERS)))
				.isInstanceOfSatisfying(EaiException.class,
						e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.FILE_SAVE_FAILED));

		verify(connection).rollback();
	}

	private List<String> pendingFiles() {
		try {
			return store.findAll();
		}
		catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	private long fileCount() throws IOException {
		try (var files = Files.list(folder)) {
			return files.count();
		}
	}
}
