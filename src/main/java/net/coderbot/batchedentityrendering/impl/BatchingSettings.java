package net.coderbot.batchedentityrendering.impl;

import java.util.function.BooleanSupplier;

/** What another mod, such as Cornea, can change about the batching. */
public class BatchingSettings {
	private static BooleanSupplier separateDraws = () -> false;
	private static BooleanSupplier debug = () -> false;
	private static BooleanSupplier required = () -> false;

	/** Whether opaque entities are drawn before translucent blocks, and the others after them. Shader packs need that. */
	public static boolean shouldSeparateDraws() {
		return separateDraws.getAsBoolean();
	}

	/** Whether the debug screen shows details. */
	public static boolean isDebugEnabled() {
		return debug.getAsBoolean();
	}

	/** Whether something depends on the batching, so that it can't be paused. */
	public static boolean isRequired() {
		return required.getAsBoolean();
	}

	public static void set(BooleanSupplier separateDraws, BooleanSupplier debug, BooleanSupplier required) {
		BatchingSettings.separateDraws = separateDraws;
		BatchingSettings.debug = debug;
		BatchingSettings.required = required;
	}
}
