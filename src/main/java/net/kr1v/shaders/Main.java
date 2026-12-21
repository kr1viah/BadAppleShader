package net.kr1v.shaders;

import com.jogamp.opengl.GLCapabilities;
import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.javacv.*;
import processing.core.PApplet;
import processing.core.PGraphics;
import processing.core.PSurface;
import processing.opengl.PGL;
import processing.opengl.PShader;

import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.opencv.opencv_core.Mat;

import javax.imageio.ImageIO;
import javax.sound.sampled.SourceDataLine;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.file.*;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;

import org.bytedeco.javacv.FrameGrabber;
import processing.opengl.PSurfaceJOGL;

public class Main extends PApplet {
	public static final Path SHADER_PATH = Path.of("./src/main/resources/shader.frag");
	public static Main INSTANCE;
	public long startTime;

	AtomicReference<PShader> shader = new AtomicReference<>(null);
	PGraphics previous;
	PGraphics current;
	PGraphics original;

	static OpenCVFrameConverter.ToMat converter;
	static FFmpegFrameRecorder recorder;
	static FFmpegFrameGrabber grabber;
	static SourceDataLine audioLine;
	static AudioThread audioThread;
	static double fps;
	static int originalWidth;
	static int originalHeight;
	static Mat previousMat;
	static int[] dst;
	static int frames;
	static long frameTimestamp;

	static final int PLAYBACK = 0;
	static final int EXPORT = 1;
	static final int MODE = Util.blackBox(PLAYBACK);

	static boolean fillNextFramePixels() {
		try {
			while (true) {
				Frame frame = GrabberThread.INSTANCE.nextFrame();
				if (frame == null) {
					return false;
				}

				if (frame.image != null) {
					frameTimestamp = frame.timestamp;
					previousMat = converter.convert(frame);

					IntBuffer src = previousMat.<ByteBuffer>createBuffer()
							.order(ByteOrder.nativeOrder())
							.asIntBuffer();

					src.get(dst);
					return true;
				} else if (frame.samples != null) {
					if (MODE == EXPORT) {
						recorder.recordSamples(frame.sampleRate, frame.audioChannels, frame.samples);
					}
				}
			}
		} catch (FFmpegFrameRecorder.Exception e) {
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
		Thread.currentThread().setName("Main Thread");
		try {
			// watcher
			ShaderThread shaderThread = new ShaderThread();
			shaderThread.start();

			// grabber
			grabber = new FFmpegFrameGrabber("bad_apple.mp4");
			grabber.setPixelFormat(avutil.AV_PIX_FMT_BGRA);
			grabber.setSampleMode(FrameGrabber.SampleMode.SHORT);
			grabber.start();

			if (MODE == PLAYBACK) {
				if (grabber.getAudioChannels() > 0) {
					AudioFormat format = new AudioFormat(
							grabber.getSampleRate(),
							16,
							grabber.getAudioChannels(),
							true,
							ByteOrder.nativeOrder() == ByteOrder.BIG_ENDIAN
					);

					audioLine = AudioSystem.getSourceDataLine(format);
					audioLine.open(format);
					audioLine.start();

					audioThread = new AudioThread(audioLine);
					audioThread.start();
				}
			}

			originalWidth = grabber.getImageWidth();
			originalHeight = grabber.getImageHeight();
			dst = new int[originalWidth * originalHeight];
			fps = grabber.getFrameRate();
			frames = grabber.getLengthInVideoFrames();


			// recorder
			if (MODE == EXPORT) {
				recorder = new FFmpegFrameRecorder("bad_apple_better.mp4", originalWidth, originalHeight);

				recorder.setFormat("mp4");
				recorder.setFrameRate(fps);
				recorder.setAudioChannels(grabber.getAudioChannels());
				recorder.setAudioBitrate(grabber.getAudioBitrate());
				recorder.setVideoCodec(avcodec.AV_CODEC_ID_H264);
				recorder.setVideoBitrate(1_000_000 * 100); // 100 Mbps
				recorder.setVideoQuality(0);
				recorder.start();
			}

			converter = new OpenCVFrameConverter.ToMat();

			Main sketch = new Main();
			sketch.startTime = System.nanoTime();
			INSTANCE = sketch;

			GrabberThread.INSTANCE.start();
			PApplet.runSketch(new String[] {"Main"}, sketch);

			while (!sketch.finished) {
				//noinspection BusyWait
				Thread.sleep(1L);
			}

			long end = System.nanoTime();

			double totalSeconds = (end - sketch.startTime) / 1_000_000_000.0;
			double totalFrames = grabber.getLengthInVideoFrames();
			double fps = totalFrames / totalSeconds;

			println("Total time: " + totalSeconds + "s");
			println("Average FPS: " + fps);
			println("Frames: " + totalFrames);

			if (recorder != null) {
				recorder.close();
				recorder.stop();
			}

			grabber.stop();
			converter.close();

			if (audioThread != null) {
				audioThread.inputDone = true;
				audioThread.join();
			}
		} catch (InterruptedException | LineUnavailableException | IOException e) {
			throw new RuntimeException(e);
		}
	}

	@Override
	protected PSurface initSurface() {
		g = createPrimaryGraphics();

		surface = new PSurfaceJOGL(g) {
			@Override
			protected void initGL() {
				super.initGL();

				GLCapabilities caps = new GLCapabilities(PSurfaceJOGL.profile);

				caps.setAlphaBits(8);
				caps.setDepthBits(PGL.REQUESTED_DEPTH_BITS);
				caps.setStencilBits(PGL.REQUESTED_STENCIL_BITS);
				caps.setSampleBuffers(true);
				caps.setNumSamples(PGL.smoothToSamples(graphics.smooth));

				caps.setBackgroundOpaque(false);
				caps.setOnscreen(true);

				pgl.setCaps(caps);
			}
		};

		if (g.displayable()) {
			surface.initFrame(this);
			surface.setTitle(getClass().getSimpleName());
		} else {
			surface.initOffscreen(this);
		}

		return surface;
	}

	@Override
	public void settings() {
		size(originalWidth, originalHeight, P2D);
		pixelDensity(1);
	}

	@Override
	public void setup() {
		Thread.currentThread().setName("Render Thread");
		if (MODE == EXPORT) {
			frameRate(1000f);
		} else {
			frameRate(420f);
//			frameRate((float) grabber.getVideoFrameRate());
		}

		shader.set(loadShader("shader.frag"));
		current = createGraphics(width, height, P2D);
		previous = createGraphics(width, height, P2D);
		original = createGraphics(width, height, P2D);
	}

	boolean firstFrame = true;
	static final CountDownLatch videoReady = new CountDownLatch(1);

	@Override
	public void draw() {
		if (!fillNextFramePixels()) {
			exit();
			return;
		}

		if (firstFrame) {
			firstFrame = false;
			videoReady.countDown();
		}

		if (MODE == PLAYBACK && audioLine != null) {
			while (audioLine.getMicrosecondPosition() < frameTimestamp) {
				LockSupport.parkNanos(500_000);
			}
		}

		original.loadPixels();
		System.arraycopy(dst, 0, original.pixels, 0, dst.length);
		original.updatePixels();
		var shader1 = shader.updateAndGet(s -> {
			s.set("previous", previous);
			s.set("original", original);
			s.set("resolution", (float) width, (float) height);
			s.set("frame", frameCount);
			return s;
		});

		background(0, 0);
		current.beginDraw();
		current.clear();
		current.shader(shader1);

		current.rect(0, 0, current.width, current.height);
		current.endDraw();

		image(current, 0, 0);

		current.loadPixels();

		if (MODE == EXPORT) {
			setFramePixels(current.pixels);

			if (frameCount == 245) outputThumbnail(current.pixels);
		}

		//swap
		PGraphics temp = previous;
		previous = current;
		current = temp;
	}

	@Override
	public void exitActual() {
	}
}