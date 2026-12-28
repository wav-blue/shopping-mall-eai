package io.github.wav_blue.eai.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.io.IOException;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InOrder;

class FtpSendBatchTest {

	@TempDir
	private Path folder;

	private final FileSender fileSender = mock();
	private PendingFileStore store;
	private FtpSendBatch batch;

	@BeforeEach
	void setUp() {
		store = new PendingFileStore(new FtpProperties("host", 21, "user", "password", "path", folder.toString()));
		batch = new FtpSendBatch(store, new PendingFileSender(store, fileSender));
	}

	@Test
	void 오래된_순으로_전송하고_파일을_지운다() throws IOException {
		givenPending("NAME_2.csv");
		givenPending("NAME_1.csv");

		batch.run();

		InOrder order = inOrder(fileSender);
		order.verify(fileSender).send("NAME_1.csv", "NAME_1.csv".getBytes());
		order.verify(fileSender).send("NAME_2.csv", "NAME_2.csv".getBytes());
		assertThat(folder).isEmptyDirectory();
	}

	@Test
	void 실패한_파일만_남겨_두고_다음_주기에_다시_전송한다() throws IOException {
		givenPending("NAME_1.csv");
		givenPending("NAME_2.csv");
		doThrow(new IOException("전송 실패")).doNothing().when(fileSender).send(eq("NAME_1.csv"), any());

		batch.run();
		assertThat(store.findAll()).containsExactly("NAME_1.csv");

		batch.run();
		assertThat(folder).isEmptyDirectory();
	}

	@Test
	void 커밋되지_않은_파일은_전송하지_않는다() throws IOException {
		store.write("NAME_1.csv", "내용".getBytes());

		batch.run();

		verifyNoInteractions(fileSender);
	}

	private void givenPending(String fileName) throws IOException {
		store.write(fileName, fileName.getBytes());
		store.confirm(fileName);
	}
}
