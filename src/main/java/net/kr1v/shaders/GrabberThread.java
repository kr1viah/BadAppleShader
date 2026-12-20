package net.kr1v.shaders;

import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;

import java.util.LinkedList;

public class GrabberThread extends Thread {
	public static final GrabberThread INSTANCE = new GrabberThread();
	public static final LinkedList<Frame> BUFFER = new LinkedList<>();
	public static boolean done = false;

	public GrabberThread() {

	}

	@Override
	public void run() {
		try {
			IO.println("Video parsing started at " + ((System.nanoTime()-Main.INSTANCE.startTime) / 1_000_000_000.0) + " seconds");
			long start = System.nanoTime();
			Frame frame;
			while (true) {
				frame = Main.grabber.grab();
				if (frame == null) {
					break;
				}

				if (frame.samples != null && Main.MODE == Main.PLAYBACK) {
					if (Main.audioThread != null) {
						Main.audioThread.submit(frame.clone());
					}
				} else {
					BUFFER.add(frame.clone());
				}
			}
			done = true;
			long end = System.nanoTime();
			IO.println("Video parsed in " + ((end-start) / 1_000_000.0) + "ms");
		} catch (FFmpegFrameGrabber.Exception e) {
			throw new RuntimeException(e);
		}
	}

	public Frame nextFrame() {
		if (done && BUFFER.isEmpty()) return null;
		if (BUFFER.isEmpty()) {
			// wait until filled
			System.out.println("waiting for it to be done");
			try {
				Thread.sleep(16);
			} catch (InterruptedException e) {
				throw new RuntimeException(e);
			}
		}
	    return BUFFER.isEmpty() ? null : BUFFER.removeFirst();
	}
}
