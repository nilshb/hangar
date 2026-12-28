package io.github.nilshb.hangar.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextInputTest {

    @Test
    void typesAndDeletesWholeCharacters() {
        TextInput input = new TextInput();
        "blåbær".chars().forEach(c -> input.type((char) c));
        input.type('\t');

        input.deleteLastCharacter();

        assertEquals("blåbæ", input.text());
    }

    @Test
    void deletingFromEmptyInputIsHarmless() {
        TextInput input = new TextInput();

        input.deleteLastCharacter();

        assertEquals("", input.text());
    }
}
