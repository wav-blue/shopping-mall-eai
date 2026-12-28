package io.github.wav_blue.eai.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PendingFileSenderTest {

	private static final String FILE_NAME = "NAME_1.csv";
	private static final byte[] CONTENT = "내용".getBytes();

	@TempDir
	private Path folder;

	private final FileSender fileSender = mock();
	private PendingFileStore store;
	private PendingFileSender sender;

	@BeforeEach
	void setUp() {
		store = new PendingFileStore(new FtpProperties("host", 21, "user", "password", "path", folder.toString()));
		sender = new PendingFileSender(store, fileSender);
	}

	@Test
	void 전송에_성공하면_파일을_지운다() throws IOException {
		givenPending();

		sender.send(FILE_NAME);

		verify(fileSender).send(FILE_NAME, CONTENT);
		assertThat(folder).isEmptyDirectory();
	}

	@Test
	void 전송에_실패하면_파일을_남겨_둔다() throws IOException {
		givenPending();
		doThrow(new IOException("전송 실패")).when(fileSender).send(any(), any());

		sender.send(FILE_NAME);

		assertThat(store.findAll()).containsExactly(FILE_NAME);
	}

	@Test
	void 이미_전송해_지운_파일은_다시_보내지_않는다() {
		sender.send(FILE_NAME);

		verifyNoInteractions(fileSender);
	}

	@Test
	void 동시에_요청해도_한_번만_전송한다() throws Exception {
		givenPending();
		doAnswer(invocation -> {
			// 다른 요청이 겹칠 시간을 준다.
			Thread.sleep(200);
			return null;
		}).when(fileSender).send(any(), any());

		CompletableFuture.allOf(
				CompletableFuture.runAsync(() -> sender.send(FILE_NAME), task -> new Thread(task).start()),
				CompletableFuture.runAsync(() -> sender.send(FILE_NAME), task -> new Thread(task).start()))
				.get(10, TimeUnit.SECONDS);

		verify(fileSender, times(1)).send(FILE_NAME, CONTENT);
	}

	private void givenPending() throws IOException {
		store.write(FILE_NAME, CONTENT);
		store.confirm(FILE_NAME);
	}
}
