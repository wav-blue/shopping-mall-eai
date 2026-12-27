package io.github.wav_blue.eai.file;

import java.io.IOException;

/**
 * 파일을 내보낸다. 내보내는 방식이 바뀌면 구현체를 교체한다.
 */
public interface FileSender {

	/** 폴더가 없으면 만들지 않고, 이름이 같은 파일이 있으면 덮어쓰지 않고 실패한다. */
	void send(String fileName, byte[] content) throws IOException;
}
