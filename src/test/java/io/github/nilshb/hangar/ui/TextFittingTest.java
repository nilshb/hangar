package io.github.nilshb.hangar.ui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextFittingTest {

    @Test
    void wrapsOnWordBoundaries() {
        assertEquals(List.of("en to", "tre fire"), TextFitting.wrap("en to tre fire", 8, 3));
    }

    @Test
    void marksTheLastKeptLineWhenTextIsCut() {
        assertEquals(List.of("en to", "tre fir…"), TextFitting.wrap("en to tre fire fem", 8, 2));
    }

    @Test
    void wordsLongerThanTheLineAreShortened() {
        assertEquals(List.of("kort", "ekstrem…", "slutt"), TextFitting.wrap("kort ekstremtlangtord slutt", 8, 3));
    }

    @Test
    void emptyTextGivesNoLines() {
        assertEquals(List.of(), TextFitting.wrap("   ", 8, 3));
    }
}
