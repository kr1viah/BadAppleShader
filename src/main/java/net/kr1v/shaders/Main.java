package net.kr1v.shaders;

import org.bytedeco.javacv.*;
import processing.core.PApplet;
import processing.core.PGraphics;
import processing.opengl.PShader;

import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.opencv.opencv_core.Mat;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;

public class Main extends PApplet {
	PShader shader;
	PGraphics previous;
	PGraphics current;
	PGraphics badApple;

	static OpenCVFrameConverter.ToMat converter;
	static FFmpegFrameRecorder recorder;
	static FFmpegFrameGrabber grabber;
	static double fps;
	static int originalWidth;
	static int originalHeight;
	static Mat previousMat;
	static int[] dst;
	static int frames;

	static boolean fillNextFramePixels() {
		try {
			while (true) {
				var frame = grabber.grab();
				if (frame == null) {
					return false;
				}

				if (frame.image != null) {
					previousMat = converter.convert(frame);

					IntBuffer src = previousMat.<ByteBuffer>createBuffer()
							.order(ByteOrder.nativeOrder())
							.asIntBuffer();

					src.get(dst);
					return true;
				} else if (frame.samples != null) {
					for (var sample : frame.samples) {
						if (sample != null) {
							recorder.recordSamples(sample);
						}
					}
				}
			}
		} catch (FFmpegFrameGrabber.Exception | FFmpegFrameRecorder.Exception e) {
			throw new RuntimeException(e);
		}
	}

	static void setFramePixels(int[] pixels) {
		try {
			previousMat.<ByteBuffer>createBuffer()
					.order(ByteOrder.nativeOrder())
					.asIntBuffer()
					.put(pixels);

			recorder.record(converter.convert(previousMat));
		} catch (FFmpegFrameRecorder.Exception e) {
			throw new RuntimeException(e);
		}
	}

	public static void main(String[] args) {
		try {
			// grabber
			grabber = new FFmpegFrameGrabber("bad_apple.mp4");
			grabber.setPixelFormat(avutil.AV_PIX_FMT_BGRA);
			grabber.start();

			originalWidth = grabber.getImageWidth();
			originalHeight = grabber.getImageHeight();
			dst = new int[originalWidth * originalHeight];
			fps = grabber.getFrameRate();
			frames = grabber.getLengthInVideoFrames();

			// recorder
			recorder = new FFmpegFrameRecorder("bad_apple_better.mp4", originalWidth, originalHeight);

			recorder.setFormat("mp4");
			recorder.setFrameRate(fps);
			recorder.setAudioChannels(grabber.getAudioChannels());
			recorder.setAudioBitrate(grabber.getAudioBitrate());
			recorder.start();

			converter = new OpenCVFrameConverter.ToMat();

			long start = System.nanoTime();
			Main sketch = new Main();
			PApplet.runSketch(new String[] {"Main"}, sketch);

			while (!sketch.finished) {
				//noinspection BusyWait
				Thread.sleep(1L);
			}

			long end = System.nanoTime();

			double totalSeconds = (end - start) / 1_000_000_000.0;
			double totalFrames = grabber.getLengthInVideoFrames();
			double fps = totalFrames / totalSeconds;

			println("Total time: " + totalSeconds + "s");
			println("Average FPS: " + fps);
			println("Frames: " + totalFrames);

			recorder.close();
			recorder.stop();
			grabber.stop();
			converter.close();
		} catch (FrameGrabber.Exception | FrameRecorder.Exception | InterruptedException e) {
			throw new RuntimeException(e);
		}
	}

	@Override
	public void settings() {
		size(originalWidth, originalHeight, P2D);
		pixelDensity(1);
	}

	@Override
	public void setup() {
//		frameRate((float) fps);
		frameRate(1000f);

		shader = loadShader("shader.frag");
		current = createGraphics(width, height, P2D);
		previous = createGraphics(width, height, P2D);
		badApple = createGraphics(width, height, P2D);
	}

	long lastNanos = System.nanoTime();

	@Override
	public void draw() {
		if (!fillNextFramePixels()) {
			exit();
			return;
		}
		lastNanos = System.nanoTime();

		badApple.loadPixels();
		System.arraycopy(dst, 0, badApple.pixels, 0, dst.length);
		badApple.updatePixels();
		shader.set("previous", previous);
		shader.set("original", badApple);
		shader.set("resolution", (float) width, (float) height);
		shader.set("frame", frameCount);

		current.beginDraw();
		current.shader(shader);

		current.rect(0, 0, current.width, current.height);
		current.endDraw();

		image(current, 0, 0);

		current.loadPixels();
		setFramePixels(current.pixels);

		//swap
		PGraphics temp = previous;
		previous = current;
		current = temp;
	}
}