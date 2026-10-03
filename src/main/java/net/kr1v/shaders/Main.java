package net.kr1v.shaders;

import processing.core.PApplet;
import processing.opengl.PShader;

public class Main extends PApplet {
	private PShader shader;

	public static void main(String[] args) {
		PApplet.main(Main.class);
	}

	@Override
	public void settings() {
		size(800, 600, P2D);
	}

	@Override
	public void setup() {
		shader = loadShader("shader.frag");
	}

	@Override
	public void draw() {
		shader.set("time", millis() / 1000.0f);
		shader.set("resolution", (float) width, (float) height);
		shader.set("mouse", (float) mouseX, (float) mouseY);

		shader(shader);
		rect(0, 0, width, height);
	}
}