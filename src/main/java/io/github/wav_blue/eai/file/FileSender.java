package io.github.wav_blue.eai.file;

import java.io.IOException;

/**
 * 파일을 내보낸다. 내보내는 방식이 바뀌면 구현체를 교체한다.
 */
public interface FileSender {

	/** 폴더가 없으면 만들지 않는다. 이름이 같은 파일은 덮어쓰지 않으며, 내용이 같으면 이미 보낸 것으로 보고 다르면 실패한다. */
	void send(String fileName, byte[] content) throws IOException;
}
