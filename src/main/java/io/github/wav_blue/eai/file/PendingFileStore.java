package io.github.wav_blue.eai.file;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.stream.Stream;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 전송할 파일을 로컬 폴더에 보관한다. 폴더에 남아 있는 파일이 아직 전송하지 못한 목록이다.
 * 주문이 커밋되기 전에는 이름 뒤에 .tmp를 붙여 전송 대상에서 제외한다.
 */
@Slf4j
@Component
public class PendingFileStore {

	private static final String TEMP_SUFFIX = ".tmp";

	private final Path folder;

	public PendingFileStore(FtpProperties properties) {
		this.folder = Path.of(properties.pendingDir());
	}

	/** 이전 실행이 커밋 전후에 중단되어 남은 파일은 주문이 저장됐는지 알 수 없으므로 전송하지 않고 알린다. */
	@PostConstruct
	void initialize() throws IOException {
		Files.createDirectories(folder);
		list(TEMP_SUFFIX).forEach(fileName -> log.warn(
				"주문 저장 여부를 알 수 없는 파일: {}. 주문이 DB에 있으면 이름에서 .tmp를 지워 전송하고, 없으면 파일을 삭제하세요.",
				folder.resolve(fileName).toAbsolutePath()));
	}

	/** 전송 대상이 아닌 임시 파일로 저장한다. {@link #confirm}을 호출해야 전송 대상이 된다. */
	public void write(String fileName, byte[] content) throws IOException {
		if (Files.exists(folder.resolve(fileName))) {
			throw new FileAlreadyExistsException(fileName);
		}
		// 다른 요청이 쓰는 파일을 덮어쓰지 않도록 새 파일일 때만 만든다.
		Path temp = Files.createFile(temp(fileName));
		try {
			// 갑자기 종료돼도 내용이 남도록 디스크에 바로 쓴다.
			Files.write(temp, content, StandardOpenOption.WRITE, StandardOpenOption.SYNC);
		}
		catch (IOException e) {
			Files.deleteIfExists(temp);
			throw e;
		}
	}

	public void confirm(String fileName) throws IOException {
		Files.move(temp(fileName), folder.resolve(fileName), StandardCopyOption.ATOMIC_MOVE);
	}

	public void discard(String fileName) throws IOException {
		Files.deleteIfExists(temp(fileName));
	}

	/** 전송 대상 파일명. 파일명에 일시가 있으므로 이름순이 오래된 순이다. */
	public List<String> findAll() throws IOException {
		return list(".csv");
	}

	public boolean exists(String fileName) {
		return Files.exists(folder.resolve(fileName));
	}

	public byte[] read(String fileName) throws IOException {
		return Files.readAllBytes(folder.resolve(fileName));
	}

	public void delete(String fileName) throws IOException {
		Files.delete(folder.resolve(fileName));
	}

	private Path temp(String fileName) {
		return folder.resolve(fileName + TEMP_SUFFIX);
	}

	private List<String> list(String suffix) throws IOException {
		try (Stream<Path> files = Files.list(folder)) {
			return files.map(file -> file.getFileName().toString())
					.filter(name -> name.endsWith(suffix))
					.sorted()
					.toList();
		}
	}
}
