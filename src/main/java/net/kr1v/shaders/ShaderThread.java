package net.kr1v.shaders;

import java.io.IOException;
import java.nio.file.*;

public class ShaderThread extends Thread {
	private final WatchService watchService;

	public ShaderThread() {
		super("Shader Thread");
		setDaemon(true);
		try {
			this.watchService = FileSystems.getDefault().newWatchService();
			Main.SHADER_PATH.getParent().register(watchService, StandardWatchEventKinds.ENTRY_MODIFY);
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	@SuppressWarnings("InfiniteLoopStatement")
	@Override
	public void run() {
		try {
			while (true) {
				WatchKey key = watchService.take();
				rebuildShader();
				key.reset();
			}
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
	}

	private void rebuildShader() {
		Main.INSTANCE.shader.set(Main.INSTANCE.loadShader(Main.SHADER_PATH.toString()));
	}
}
