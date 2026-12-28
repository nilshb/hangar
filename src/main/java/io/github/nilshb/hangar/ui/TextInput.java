package io.github.nilshb.hangar.ui;

final class TextInput {

    private static final int MAX_LENGTH = 100;

    private final StringBuilder text = new StringBuilder();

    TextInput() {
    }

    TextInput(String initialText) {
        initialText.chars().forEach(character -> type((char) character));
    }

    void type(char character) {
        if (text.length() < MAX_LENGTH && !Character.isISOControl(character)) {
            text.append(character);
        }
    }

    void deleteLastCharacter() {
        if (!text.isEmpty()) {
            text.setLength(text.offsetByCodePoints(text.length(), -1));
        }
    }

    String text() {
        return text.toString();
    }
}
