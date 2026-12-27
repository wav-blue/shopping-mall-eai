package io.github.wav_blue.eai.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalFileSenderTest {

	@TempDir
	private Path tempDir;

	@Test
	void 폴더가_없으면_만들지_않고_실패한다() {
		Path outputDir = tempDir.resolve("Recruit");
		LocalFileSender sender = new LocalFileSender(new FileProperties(outputDir));

		assertThatThrownBy(() -> sender.send("a.csv", "내용".getBytes())).isInstanceOf(NoSuchFileException.class);
		assertThat(outputDir).doesNotExist();
	}

	@Test
	void 이름이_같은_파일은_덮어쓰지_않는다() throws IOException {
		LocalFileSender sender = new LocalFileSender(new FileProperties(tempDir));
		sender.send("a.csv", "처음".getBytes());

		assertThatThrownBy(() -> sender.send("a.csv", "다음".getBytes()))
				.isInstanceOf(FileAlreadyExistsException.class);
		assertThat(tempDir.resolve("a.csv")).hasBinaryContent("처음".getBytes());
	}
}
