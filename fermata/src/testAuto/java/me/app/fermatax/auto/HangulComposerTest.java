package me.app.fermatax.auto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class HangulComposerTest {
	@Test
	public void composesBasicCompoundVowelsAndFinalConsonants() {
		assertEquals("한글", typeSequence("ㅎㅏㄴㄱㅡㄹ"));
		assertEquals("괜찮아", typeSequence("ㄱㅗㅐㄴㅊㅏㄴㅎㅇㅏ"));
		assertEquals("원", typeSequence("ㅇㅜㅓㄴ"));
		assertEquals("의", typeSequence("ㅇㅡㅣ"));
		assertEquals("닭", typeSequence("ㄷㅏㄹㄱ"));
		assertEquals("갔어", typeSequence("ㄱㅏㅆㅇㅓ"));
	}

	@Test
	public void splitsFinalConsonantsOnFollowingVowel() {
		assertEquals("가나", typeSequence("ㄱㅏㄴㅏ"));
		assertEquals("달가", typeSequence("ㄷㅏㄹㄱㅏ"));
		assertEquals("갑시", typeSequence("ㄱㅏㅂㅅㅣ"));
		assertEquals("가써", typeSequence("ㄱㅏㅆㅓ"));
	}

	@Test
	public void nonJongseongDoubleConsonantsStartNextSyllable() {
		assertEquals("가빠", typeSequence("ㄱㅏㅃㅏ"));
		assertEquals("나따", typeSequence("ㄴㅏㄸㅏ"));
		assertEquals("다짜", typeSequence("ㄷㅏㅉㅏ"));
	}

	@Test
	public void backspaceDecomposesComposingSyllableStepByStep() {
		StringBuilder sb = new StringBuilder();
		boolean composing = false;
		int cursor = 0;

		for (char jamo : "ㄷㅏㄹㄱ".toCharArray()) {
			HangulComposer.Step step = HangulComposer.insertJamo(sb, cursor, cursor, composing, jamo);
			sb.replace(step.replaceStart, step.replaceEnd, step.replacement);
			cursor = step.cursor;
			composing = step.composing;
		}
		assertEquals("닭", sb.toString());
		assertTrue(composing);

		HangulComposer.Step s1 = HangulComposer.deleteBackward(sb, cursor, cursor, composing);
		sb.replace(s1.replaceStart, s1.replaceEnd, s1.replacement);
		cursor = s1.cursor;
		composing = s1.composing;
		assertEquals("달", sb.toString());
		assertTrue(composing);

		HangulComposer.Step s2 = HangulComposer.deleteBackward(sb, cursor, cursor, composing);
		sb.replace(s2.replaceStart, s2.replaceEnd, s2.replacement);
		cursor = s2.cursor;
		composing = s2.composing;
		assertEquals("다", sb.toString());
		assertTrue(composing);

		HangulComposer.Step s3 = HangulComposer.deleteBackward(sb, cursor, cursor, composing);
		sb.replace(s3.replaceStart, s3.replaceEnd, s3.replacement);
		cursor = s3.cursor;
		composing = s3.composing;
		assertEquals("ㄷ", sb.toString());
		assertTrue(composing);

		HangulComposer.Step s4 = HangulComposer.deleteBackward(sb, cursor, cursor, composing);
		sb.replace(s4.replaceStart, s4.replaceEnd, s4.replacement);
		assertEquals("", sb.toString());
		assertFalse(s4.composing);
	}

	@Test
	public void backspaceDeletesWholeSyllableWhenNotComposing() {
		StringBuilder sb = new StringBuilder("안녕");
		HangulComposer.Step step = HangulComposer.deleteBackward(sb, 2, 2, false);
		sb.replace(step.replaceStart, step.replaceEnd, step.replacement);
		assertEquals("안", sb.toString());
		assertEquals(1, step.cursor);
		assertFalse(step.composing);
	}

	private static String typeSequence(String jamos) {
		StringBuilder sb = new StringBuilder();
		boolean composing = false;
		int cursor = 0;
		for (int i = 0; i < jamos.length(); i++) {
			HangulComposer.Step step = HangulComposer.insertJamo(
					sb, cursor, cursor, composing, jamos.charAt(i));
			sb.replace(step.replaceStart, step.replaceEnd, step.replacement);
			cursor = step.cursor;
			composing = step.composing;
		}
		return sb.toString();
	}
}
