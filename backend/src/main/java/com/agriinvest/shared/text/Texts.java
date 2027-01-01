package com.agriinvest.shared.text;

public final class Texts {

	private Texts() {
	}

	/** Retire les espaces autour du texte. Un texte vide équivaut à une information absente. */
	public static String clean(String text) {
		return text == null || text.isBlank() ? null : text.strip();
	}
}
