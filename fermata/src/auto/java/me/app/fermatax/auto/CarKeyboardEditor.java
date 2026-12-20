package me.app.fermatax.auto;

import android.text.Editable;

final class CarKeyboardEditor {
	private CarKeyboardEditor() {
	}

	static final class EditResult {
		final int cursor;
		final boolean composing;

		EditResult(int cursor, boolean composing) {
			this.cursor = cursor;
			this.composing = composing;
		}
	}

	static int insert(Editable editable, int selectionStart, int selectionEnd,
			CharSequence value) {
		int length = editable.length();
		int start = normalize(selectionStart, length);
		int end = normalize(selectionEnd, length);
		if (start > end) {
			int swap = start;
			start = end;
			end = swap;
		}
		CharSequence insert = (value == null) ? "" : value;
		editable.replace(start, end, insert);
		return start + insert.length();
	}

	static EditResult insertHangul(Editable editable, int selectionStart, int selectionEnd,
			boolean composing, char jamo) {
		HangulComposer.Step step = HangulComposer.insertJamo(editable, selectionStart,
				selectionEnd, composing, jamo);
		editable.replace(step.replaceStart, step.replaceEnd, step.replacement);
		return new EditResult(step.cursor, step.composing);
	}

	static int deleteBackward(Editable editable, int selectionStart, int selectionEnd) {
		return deleteBackward(editable, selectionStart, selectionEnd, false).cursor;
	}

	static EditResult deleteBackward(Editable editable, int selectionStart, int selectionEnd,
			boolean composing) {
		HangulComposer.Step step = HangulComposer.deleteBackward(editable, selectionStart,
				selectionEnd, composing);
		editable.replace(step.replaceStart, step.replaceEnd, step.replacement);
		return new EditResult(step.cursor, step.composing);
	}

	private static int normalize(int selection, int length) {
		return (selection < 0) ? length : Math.min(selection, length);
	}
}
