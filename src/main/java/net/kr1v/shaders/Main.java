package net.kr1v.shaders;

import processing.core.PApplet;
import processing.core.PGraphics;
import processing.opengl.PShader;

public class Main extends PApplet {
	PShader shader;
	PGraphics buffer;

	public static void main(String[] args) {
		PApplet.main(Main.class);
	}

	@Override
	public void settings() {
		size(800, 600, P2D);
	}

	@Override
	public void setup() {
		frameRate(1000);

		shader = loadShader("shader.frag");
		buffer = createGraphics(800, 600, P2D);
	}

	long lastNanos = millis();
	int count = 0;

	@Override
	public void draw() {
		count++;
		buffer.beginDraw();

		if (count % 1000 == 0)
			println("Frame time: " + ((System.nanoTime() - lastNanos) / 1000) + "qs");
		lastNanos = System.nanoTime();

		shader.set("time", millis() / 1000.0f);
		shader.set("resolution", (float) width, (float) height);
		shader.set("mouse", (float) mouseX, (float) mouseY);
		buffer.shader(shader);

		buffer.rect(0, 0, buffer.width, buffer.height);
		buffer.endDraw();

		image(buffer, 0, 0);

		buffer.loadPixels();
	}
}