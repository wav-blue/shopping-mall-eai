package io.github.wav_blue.eai.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.apache.ftpserver.FtpServer;
import org.apache.ftpserver.FtpServerFactory;
import org.apache.ftpserver.listener.Listener;
import org.apache.ftpserver.listener.ListenerFactory;
import org.apache.ftpserver.usermanager.impl.BaseUser;
import org.apache.ftpserver.usermanager.impl.WritePermission;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FtpFileSenderTest {

	@TempDir
	private Path home;

	private FtpServer server;
	private int port;

	@BeforeEach
	void startServer() throws Exception {
		BaseUser user = new BaseUser();
		user.setName("test");
		user.setPassword("secret");
		user.setHomeDirectory(home.toString());
		user.setAuthorities(List.of(new WritePermission()));

		ListenerFactory listenerFactory = new ListenerFactory();
		listenerFactory.setServerAddress("127.0.0.1");
		listenerFactory.setPort(0);
		Listener listener = listenerFactory.createListener();

		FtpServerFactory serverFactory = new FtpServerFactory();
		serverFactory.getUserManager().save(user);
		serverFactory.addListener("default", listener);
		server = serverFactory.createServer();
		server.start();
		port = listener.getPort();
	}

	@AfterEach
	void stopServer() {
		server.stop();
	}

	@Test
	void 지정한_폴더에_한글_파일명과_내용을_그대로_업로드한다() throws IOException {
		Path folder = Files.createDirectories(home.resolve("Recruit/2026"));
		byte[] content = "\uFEFF이름\r\n홍길동\r\n".getBytes();

		sender("secret").send("홍길동.csv", content);

		assertThat(folder.resolve("홍길동.csv")).hasBinaryContent(content);
	}

	@Test
	void 폴더가_없으면_실패한다() {
		assertThatThrownBy(() -> sender("secret").send("a.csv", "내용".getBytes()))
				.isInstanceOf(IOException.class).hasMessageContaining("폴더 이동");
		assertThat(home).isEmptyDirectory();
	}

	@Test
	void 이름이_같은_파일은_덮어쓰지_않는다() throws IOException {
		Path folder = Files.createDirectories(home.resolve("Recruit/2026"));
		sender("secret").send("a.csv", "처음".getBytes());

		assertThatThrownBy(() -> sender("secret").send("a.csv", "다음".getBytes()))
				.isInstanceOf(IOException.class).hasMessageContaining("이미 있음");
		assertThat(folder.resolve("a.csv")).hasBinaryContent("처음".getBytes());
	}

	@Test
	void 로그인에_실패하면_예외를_던진다() {
		assertThatThrownBy(() -> sender("wrong").send("a.csv", "내용".getBytes()))
				.isInstanceOf(IOException.class).hasMessageContaining("로그인");
	}

	private FtpFileSender sender(String password) {
		return new FtpFileSender(new FtpProperties("127.0.0.1", port, "test", password, "Recruit/2026/"));
	}
}
