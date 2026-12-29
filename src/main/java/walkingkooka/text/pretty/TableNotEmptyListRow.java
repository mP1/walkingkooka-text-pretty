/*
 * Copyright 2019 Miroslav Pokorny (github.com/mP1)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package walkingkooka.text.pretty;

import java.util.List;
import java.util.Objects;

/**
 * An immutable {@link List} view of a single row, where the elements are non null {@link CharSequence}.
 */
final class TableNotEmptyListRow extends TableNotEmptyList<CharSequence> {

    static TableNotEmptyListRow alwaysEmpty() {
        return with(0);
    }

    static TableNotEmptyListRow empty() {
        return with(INITIAL_CAPACITY);
    }

    static TableNotEmptyListRow with(final int initialCapacity) {
        return new TableNotEmptyListRow(new Object[initialCapacity]);
    }

    private TableNotEmptyListRow(final Object[] elements) {
        super(elements);
    }

    @Override
    String elementLabel() {
        return "column";
    }

    @Override
    CharSequence missing() {
        return MISSING;
    }

    // @VisibleForTesting
    final static CharSequence MISSING = Table.MISSING_TEXT;

    @Override
    boolean isMissing(final CharSequence text) {
        return null == text || text.length() == 0;
    }

    @Override
    public int size() {
        return this.width;
    }

    @Override
    void setWidth(final int width) {
        this.width = width;

        final int elementCount = this.elementCount;

        // garbage collect deleted elements
        for (int c = width; c < elementCount; c++) {
            this.elements[c] = null;
        }

        this.size = Math.min(
            this.size,
            width
        );

        final int[] colSpans = this.colSpans;
        if (null != colSpans) {
            for (int c = width; c < colSpans.length; c++) {
                colSpans[c] = 0;
            }
        }
    }

    int width;

    int colSpan(final int column) {
        final int[] colSpans = this.colSpans;
        final int colSpan = null == colSpans || column >= colSpans.length ?
            0 :
            colSpans[column];

        return 0 == colSpan ? 1 : colSpan;
    }

    void setColSpan(final int column,
                    final int colSpan) {
        int[] colSpans = this.colSpans;
        if (null == colSpans || column >= colSpans.length) {
            final int[] newColSpans = new int[TableNotEmptyList.computeCapacity(column)];
            if (null != colSpans) {
                System.arraycopy(
                    colSpans,
                    0,
                    newColSpans,
                    0,
                    colSpans.length
                );
            }
            colSpans = newColSpans;
            this.colSpans = colSpans;
        }

        colSpans[column] = 1 == colSpan ?
            0 :
            colSpan;
    }

    private int[] colSpans;

    @Override
    TableNotEmptyListRow copy() {
        final int elementCount = this.elementCount;

        // GWT Object.clone() not implemented
        final Object[] elements = this.elements;
        final Object[] elementsCopy = new Object[elements.length];

        System.arraycopy(
            elements,
            0,
            elementsCopy,
            0,
            elementCount
        );

        final TableNotEmptyListRow copy = new TableNotEmptyListRow(elementsCopy);
        copy.size = this.size;
        copy.elementCount = elementCount;
        copy.width = this.width;

        final int[] colSpans = this.colSpans;
        if (null != colSpans) {
            final int[] colSpansCopy = new int[colSpans.length];
            System.arraycopy(
                colSpans,
                0,
                colSpansCopy,
                0,
                colSpans.length
            );
            copy.colSpans = colSpansCopy;
        }

        return copy;
    }

    void copy(final List<CharSequence> rowText) {
        int i = 0;

        for (final CharSequence text : rowText) {
            this.setAuto(
                i,
                text
            );
            i++;
        }
    }

    @Override
    boolean equalsTableNotEmptyListRow(final TableNotEmptyListRow other) {
        boolean equals = this.equalsTableNotEmptyList(other);

        for (int column = 0; equals && column < this.width; column++) {
            equals = this.colSpan(column) == other.colSpan(column);
        }

        return equals;
    }

    @Override
    boolean equalsTableNotEmptyListRows(final TableNotEmptyListRows other) {
        return false;
    }

    // ImmutableListDefaults............................................................................................

    @Override
    public void elementCheck(final CharSequence text) {
        Objects.requireNonNull(text, "text");
    }
}
