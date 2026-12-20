package me.app.fermatax.auto;

/**
 * Stateful-free helper for 2-bulsik Hangul Jamo syllable composition and decomposition.
 */
final class HangulComposer {
	private static final int HANGUL_BASE = 0xAC00;
	private static final int HANGUL_END = 0xD7A3;
	private static final int JUNG_COUNT = 21;
	private static final int JONG_COUNT = 28;

	private static final char[] CHOSEONG = {
			'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ', 'ㅅ',
			'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
	};
	private static final char[] JUNGSEONG = {
			'ㅏ', 'ㅐ', 'ㅑ', 'ㅒ', 'ㅓ', 'ㅔ', 'ㅕ', 'ㅖ', 'ㅗ', 'ㅘ',
			'ㅙ', 'ㅚ', 'ㅛ', 'ㅜ', 'ㅝ', 'ㅞ', 'ㅟ', 'ㅠ', 'ㅡ', 'ㅢ', 'ㅣ'
	};
	private static final char[] JONGSEONG = {
			'\0', 'ㄱ', 'ㄲ', 'ㄳ', 'ㄴ', 'ㄵ', 'ㄶ', 'ㄷ', 'ㄹ', 'ㄺ',
			'ㄻ', 'ㄼ', 'ㄽ', 'ㄾ', 'ㄿ', 'ㅀ', 'ㅁ', 'ㅂ', 'ㅄ', 'ㅅ',
			'ㅆ', 'ㅇ', 'ㅈ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
	};

	static final class Step {
		final int replaceStart;
		final int replaceEnd;
		final String replacement;
		final int cursor;
		final boolean composing;

		Step(int replaceStart, int replaceEnd, String replacement, int cursor, boolean composing) {
			this.replaceStart = replaceStart;
			this.replaceEnd = replaceEnd;
			this.replacement = replacement;
			this.cursor = cursor;
			this.composing = composing;
		}
	}

	private HangulComposer() {
	}

	static boolean isHangulJamo(char ch) {
		return (ch >= 'ㄱ') && (ch <= 'ㅣ');
	}

	static boolean isConsonant(char ch) {
		return indexOf(CHOSEONG, ch) >= 0;
	}

	static boolean isVowel(char ch) {
		return indexOf(JUNGSEONG, ch) >= 0;
	}

	static Step insertJamo(CharSequence text, int selectionStart, int selectionEnd,
			boolean composing, char jamo) {
		int length = text.length();
		int start = normalize(selectionStart, length);
		int end = normalize(selectionEnd, length);
		if (start > end) {
			int swap = start;
			start = end;
			end = swap;
		}

		if ((start != end) || !composing || (start == 0)) {
			String s = String.valueOf(jamo);
			return new Step(start, end, s, start + 1, isHangulJamo(jamo));
		}

		char prev = text.charAt(start - 1);

		if (isConsonant(prev)) {
			int cho = indexOf(CHOSEONG, prev);
			int jung = indexOf(JUNGSEONG, jamo);
			if ((cho >= 0) && (jung >= 0)) {
				String combined = String.valueOf(compose(cho, jung, 0));
				return new Step(start - 1, start, combined, start, true);
			}
			String s = String.valueOf(jamo);
			return new Step(start, start, s, start + 1, isHangulJamo(jamo));
		}

		if (isSyllable(prev)) {
			int code = prev - HANGUL_BASE;
			int cho = code / (JUNG_COUNT * JONG_COUNT);
			int jung = (code / JONG_COUNT) % JUNG_COUNT;
			int jong = code % JONG_COUNT;

			if (jong == 0) {
				int nextJung = indexOf(JUNGSEONG, jamo);
				if (nextJung >= 0) {
					int combinedJung = combineJung(jung, nextJung);
					if (combinedJung >= 0) {
						String combined = String.valueOf(compose(cho, combinedJung, 0));
						return new Step(start - 1, start, combined, start, true);
					}
					String s = String.valueOf(jamo);
					return new Step(start, start, s, start + 1, true);
				}

				int nextJong = indexOfJong(jamo);
				if (nextJong > 0) {
					String combined = String.valueOf(compose(cho, jung, nextJong));
					return new Step(start - 1, start, combined, start, true);
				}
				String s = String.valueOf(jamo);
				return new Step(start, start, s, start + 1, isHangulJamo(jamo));
			}

			// Existing syllable already has a final consonant (jong != 0).
			int nextJung = indexOf(JUNGSEONG, jamo);
			if (nextJung >= 0) {
				int[] split = splitJong(jong);
				int remainJong = (split != null) ? split[0] : 0;
				char movedConsonant = (split != null) ? (char) split[1] : JONGSEONG[jong];
				int nextCho = indexOf(CHOSEONG, movedConsonant);
				if (nextCho >= 0) {
					String replacement = String.valueOf(compose(cho, jung, remainJong)) +
							compose(nextCho, nextJung, 0);
					return new Step(start - 1, start, replacement, start + 1, true);
				}
			}

			if (isConsonant(jamo)) {
				int combinedJong = combineJong(jong, jamo);
				if (combinedJong > 0) {
					String combined = String.valueOf(compose(cho, jung, combinedJong));
					return new Step(start - 1, start, combined, start, true);
				}
			}

			String s = String.valueOf(jamo);
			return new Step(start, start, s, start + 1, isHangulJamo(jamo));
		}

		String s = String.valueOf(jamo);
		return new Step(start, start, s, start + 1, isHangulJamo(jamo));
	}

	static Step deleteBackward(CharSequence text, int selectionStart, int selectionEnd,
			boolean composing) {
		int length = text.length();
		int start = normalize(selectionStart, length);
		int end = normalize(selectionEnd, length);
		if (start > end) {
			int swap = start;
			start = end;
			end = swap;
		}
		if (start != end) {
			return new Step(start, end, "", start, false);
		}
		if (start == 0) {
			return new Step(0, 0, "", 0, false);
		}

		if (composing) {
			char prev = text.charAt(start - 1);
			if (isSyllable(prev)) {
				int code = prev - HANGUL_BASE;
				int cho = code / (JUNG_COUNT * JONG_COUNT);
				int jung = (code / JONG_COUNT) % JUNG_COUNT;
				int jong = code % JONG_COUNT;

				if (jong > 0) {
					int[] split = splitJong(jong);
					int nextJong = (split != null) ? split[0] : 0;
					String replacement = String.valueOf(compose(cho, jung, nextJong));
					return new Step(start - 1, start, replacement, start, true);
				}

				int baseJung = splitJung(jung);
				if (baseJung >= 0) {
					String replacement = String.valueOf(compose(cho, baseJung, 0));
					return new Step(start - 1, start, replacement, start, true);
				}

				String replacement = String.valueOf(CHOSEONG[cho]);
				return new Step(start - 1, start, replacement, start, true);
			}
			if (isHangulJamo(prev)) {
				return new Step(start - 1, start, "", start - 1, false);
			}
		}

		int previous = CarKeyboardModel.previousCodePointStart(text, start);
		return new Step(previous, start, "", previous, false);
	}

	private static boolean isSyllable(char ch) {
		return (ch >= HANGUL_BASE) && (ch <= HANGUL_END);
	}

	private static char compose(int cho, int jung, int jong) {
		return (char) (HANGUL_BASE + ((cho * JUNG_COUNT) + jung) * JONG_COUNT + jong);
	}

	private static int indexOf(char[] table, char target) {
		for (int i = 0; i < table.length; i++) {
			if (table[i] == target) return i;
		}
		return -1;
	}

	private static int indexOfJong(char target) {
		for (int i = 1; i < JONGSEONG.length; i++) {
			if (JONGSEONG[i] == target) return i;
		}
		return -1;
	}

	private static int combineJung(int first, int second) {
		if (first == 8) { // ㅗ
			if (second == 0) return 9;  // ㅘ
			if (second == 1) return 10; // ㅙ
			if (second == 20) return 11; // ㅚ
		} else if (first == 13) { // ㅜ
			if (second == 4) return 14; // ㅝ
			if (second == 5) return 15; // ㅞ
			if (second == 20) return 16; // ㅟ
		} else if (first == 18) { // ㅡ
			if (second == 20) return 19; // ㅢ
		}
		return -1;
	}

	private static int splitJung(int jung) {
		return switch (jung) {
			case 9, 10, 11 -> 8;
			case 14, 15, 16 -> 13;
			case 19 -> 18;
			default -> -1;
		};
	}

	private static int combineJong(int jong, char second) {
		return switch (jong) {
			case 1 -> (second == 'ㅅ') ? 3 : -1; // ㄱ+ㅅ -> ㄳ
			case 4 -> (second == 'ㅈ') ? 5 : ((second == 'ㅎ') ? 6 : -1); // ㄴ+ㅈ, ㄴ+ㅎ
			case 8 -> switch (second) {
				case 'ㄱ' -> 9;
				case 'ㅁ' -> 10;
				case 'ㅂ' -> 11;
				case 'ㅅ' -> 12;
				case 'ㅌ' -> 13;
				case 'ㅍ' -> 14;
				case 'ㅎ' -> 15;
				default -> -1;
			};
			case 17 -> (second == 'ㅅ') ? 18 : -1; // ㅂ+ㅅ -> ㅄ
			default -> -1;
		};
	}

	private static int[] splitJong(int jong) {
		return switch (jong) {
			case 3 -> new int[] {1, 'ㅅ'};
			case 5 -> new int[] {4, 'ㅈ'};
			case 6 -> new int[] {4, 'ㅎ'};
			case 9 -> new int[] {8, 'ㄱ'};
			case 10 -> new int[] {8, 'ㅁ'};
			case 11 -> new int[] {8, 'ㅂ'};
			case 12 -> new int[] {8, 'ㅅ'};
			case 13 -> new int[] {8, 'ㅌ'};
			case 14 -> new int[] {8, 'ㅍ'};
			case 15 -> new int[] {8, 'ㅎ'};
			case 18 -> new int[] {17, 'ㅅ'};
			default -> null;
		};
	}

	private static int normalize(int selection, int length) {
		return (selection < 0) ? length : Math.min(selection, length);
	}
}
