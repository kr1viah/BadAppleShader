package net.kr1v.shaders;

import org.bytedeco.javacv.Frame;

import javax.sound.sampled.SourceDataLine;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.TimeUnit;

public class AudioThread extends Thread {
	private final SourceDataLine audioLine;
	private final LinkedBlockingDeque<Frame> queue = new LinkedBlockingDeque<>();
	public volatile boolean inputDone = false;

	public AudioThread(SourceDataLine audioLine) {
		super("Audio Thread");
		this.audioLine = audioLine;
	}

	boolean firstHandled = true;

	@Override
	public void run() {
		try {
			Main.videoReady.await();
			while (!inputDone) {
				Frame f = queue.poll(1, TimeUnit.SECONDS);
				if (f == null) continue;

				if (firstHandled) {
					IO.println("First audio frame handled at " + ((System.nanoTime()-Main.INSTANCE.startTime) / 1_000_000_000.0) + " seconds");
					firstHandled = false;
				}

				ShortBuffer samples = (ShortBuffer) f.samples[0];
				ByteBuffer pcm = ByteBuffer.allocate(samples.remaining() * Short.BYTES).order(ByteOrder.nativeOrder());
				pcm.asShortBuffer().put(samples.duplicate());
				audioLine.write(pcm.array(), 0, pcm.capacity());
			}
		} catch (InterruptedException _) {
		} finally {
			audioLine.stop();
			audioLine.close();
			IO.println("Audio done in " + ((System.nanoTime()-Main.INSTANCE.startTime) / 1_000_000_000.0) + " seconds");
		}
	}

	boolean firstSubmitted = true;

	public void submit(Frame frame) {
		if (firstSubmitted) {
			IO.println("First audio frame received at " + ((System.nanoTime()-Main.INSTANCE.startTime) / 1_000_000_000.0) + " seconds");
			firstSubmitted = false;
		}
		queue.add(frame);
	}
}
