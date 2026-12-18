package com.davidparry.factory.specmcp.project;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Where each line of a text starts, so an offset is turned into a line number and a line number into its text. */
final class Lines {

    private final String text;

    private final int[] starts;

    private Lines(String text, int[] starts) {
        this.text = text;
        this.starts = starts;
    }

    static Lines of(String text) {
        List<Integer> starts = new ArrayList<>(List.of(0));
        for (int at = text.indexOf('\n'); at >= 0; at = text.indexOf('\n', at + 1)) {
            starts.add(at + 1);
        }
        starts.add(text.length() + 1);
        return new Lines(text, starts.stream().mapToInt(Integer::intValue).toArray());
    }

    /** The line, counting from 1, that {@code offset} is on. */
    int at(int offset) {
        int found = Arrays.binarySearch(this.starts, offset);
        return found >= 0 ? found + 1 : -found - 1;
    }

    /** The text of line {@code line}, without its line break. */
    String text(int line) {
        return this.text.substring(this.starts[line - 1], this.starts[line] - 1);
    }
}
