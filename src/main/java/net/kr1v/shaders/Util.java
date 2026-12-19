package net.kr1v.shaders;

import java.util.function.Supplier;

public class Util {
	@SuppressWarnings("TrivialFunctionalExpressionUsage")
	public static <T> T blackBox(T t) {
        return ((Supplier<T>) () -> t).get();
	}
}
