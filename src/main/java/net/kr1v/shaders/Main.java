package net.kr1v.shaders;

import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.javacv.*;
import processing.core.PApplet;
import processing.core.PGraphics;
import processing.opengl.PShader;

import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.opencv.opencv_core.Mat;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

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

	private void outputThumbnail(int[] pixels) {
		try {
			Path path = Path.of("./thumbnail.png");
			BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
			image.setRGB(0, 0, width, height, pixels, 0, width);

			Files.deleteIfExists(path);
			ImageIO.write(image, "png", path.toFile());
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	public static void main(String[] args) throws RuntimeException {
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
			recorder.setVideoCodec(avcodec.AV_CODEC_ID_H264);
			recorder.setVideoBitrate(1_000_000 * 100); // 100 Mbps
			recorder.setVideoQuality(0);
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

		previous.beginDraw();
		previous.background(0xFF888888);
		previous.endDraw();
	}

	int phase = 0;
	int prevPhase = 2;

	@Override
	public void draw() {
		if (!fillNextFramePixels()) {
			exit();
			return;
		}

		badApple.loadPixels();
		System.arraycopy(dst, 0, badApple.pixels, 0, dst.length);
		badApple.updatePixels();
		shader.set("previous", previous);
		shader.set("original", badApple);
		shader.set("resolution", (float) width, (float) height);
		shader.set("frame", frameCount);
		shader.set("phase", phase);
		shader.set("prevPhase", prevPhase);

		current.beginDraw();
		current.shader(shader);

		current.rect(0, 0, current.width, current.height);
		current.endDraw();

		image(current, 0, 0);

		current.loadPixels();

		boolean reachedEnd = Arrays.stream(current.pixels).parallel().anyMatch(pixel -> {
			int value = switch (phase) {
				case 0 -> (pixel >> 16) & 0xFF;
				case 1 -> (pixel >> 8) & 0xFF;
				default -> pixel & 0xFF;
			};

			return value == 0x00 || value == 0xFF;
		});

		prevPhase = phase;

		if (reachedEnd) {
			phase = (phase + 1) % 3;
		}

		setFramePixels(current.pixels);

		if (frameCount == 245) outputThumbnail(current.pixels);

		//swap
		PGraphics temp = previous;
		previous = current;
		current = temp;
	}
}