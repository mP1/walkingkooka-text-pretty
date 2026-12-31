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

import org.junit.jupiter.api.Test;
import walkingkooka.ToStringTesting;
import walkingkooka.collect.list.Lists;
import walkingkooka.text.LineEnding;
import walkingkooka.util.FunctionTesting2;

import java.util.List;
import java.util.function.IntUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertThrows;

public final class RowColumnsToLineCharSequenceFunctionTest extends TextPrettyTestCase<RowColumnsToLineCharSequenceFunction>
    implements FunctionTesting2<RowColumnsToLineCharSequenceFunction, List<CharSequence>, CharSequence>,
    ToStringTesting {

    private final static LineEnding LINE_ENDING = LineEnding.NL;

    @Test
    public void testWithNullRightPaddingsFails() {
        assertThrows(
            NullPointerException.class,
            () -> RowColumnsToLineCharSequenceFunction.with(
                null,
                LINE_ENDING
            )
        );
    }

    @Test
    public void testWithNullLineEndingFails() {
        assertThrows(
            NullPointerException.class,
            () -> RowColumnsToLineCharSequenceFunction.with(
                this.rightPaddings(),
                null
            )
        );
    }

    @Test
    public void testApplyNullFails() {
        assertThrows(
            NullPointerException.class,
            () -> this.createFunction()
                .apply(null)
        );
    }

    @Test
    public void testEmptyColumns() {
        this.applyAndCheck2(
            Lists.of("", "", ""),
            ""
        );
    }

    @Test
    public void testOneLineColumns() {
        this.applyAndCheck2(
            Lists.of("a1", "b2", "c3"),
            "a1 b2  c3\n"
        );
    }

    @Test
    public void testApplyOneLineColumnsIncludesEmptyColumn() {
        this.applyAndCheck2(
            Lists.of("", "b2", "c3"),
            " b2  c3\n"
        );
    }

    @Test
    public void testApplyOneLineColumnsTrailingCr() {
        this.applyAndCheck2(
            Lists.of("a1\r", "b2", "c3"),
            "a1 b2  c3\n"
        );
    }

    @Test
    public void testApplyOneLineColumnsTrailingNl() {
        this.applyAndCheck2(
            Lists.of("a1\n", "b2", "c3"),
            "a1 b2  c3\n"
        );
    }

    @Test
    public void testApplyOneLineColumnsTrailingCrNl() {
        this.applyAndCheck2(
            Lists.of("a1\r\n", "b2", "c3"),
            "a1 b2  c3\n"
        );
    }

    @Test
    public void testApplyMultiLineColumnsNl() {
        this.applyAndCheck2(
            Lists.of("a1", "b2", "c3\nd4"),
            "a1 b2  c3\n" +
                "       d4\n"
        );
    }

    @Test
    public void testApplyMultiLineColumnsCr() {
        this.applyAndCheck2(
            Lists.of("a1", "b2", "c3\rd4"),
            "a1 b2  c3\n" +
                "       d4\n"
        );
    }

    @Test
    public void testApplyMultiLineColumnsCrNl() {
        this.applyAndCheck2(
            Lists.of("a1", "b2", "c3\r\nd4"),
            "a1 b2  c3\n" +
                "       d4\n"
        );
    }

    @Test
    public void testApplyMultiLineColumns2() {
        this.applyAndCheck2(
            Lists.of("a1\n\na13", "b21\nb22", "c3\nd4"),
            "a1  b21  c3\n" +
                "    b22  d4\n" +
                "a13\n"
        );
    }

    @Test
    public void testApplyMultiLineColumnsPadded() {
        this.applyAndCheck2(
            Lists.of("a11\na1", "b2", "c3\nd4"),
            "a11 b2  c3\n" +
                "a1      d4\n"
        );
    }

    @Test
    public void testApplyMultiLineLastColumnDifferentWidths() {
        this.applyAndCheck2(
            Lists.of("a1", "b2", "c33\nd4"),
            "a1 b2  c33\n" +
                "       d4\n"
        );
    }

    @Test
    public void testApplyMultiLineLastColumnDifferentWidths2() {
        this.applyAndCheck2(
            Lists.of("a1", "b2", "c3\nd4"),
            "a1 b2  c3\n" +
                "       d4\n"
        );
    }

    @Test
    public void testApplyMultiLineColumns() {
        this.applyAndCheck2(
            Lists.of("a123\n\na23", "b234\rb3\rb456", "c3"),
            "a123 b234  c3\n" +
                "     b3\n" +
                "a23  b456\n"
        );
    }

    @Test
    public void testApplyTableRowWithColSpan() {
        final Table table = TextPretty.table()
            .setRow(0, Lists.of("Victoria  ", "6000000", "$12.00"))
            .setRow(1, Lists.of("Queensland", "4000000", "$11.75"))
            .setColSpan(0, 1, 2);

        final RowColumnsToLineCharSequenceFunction function = RowColumnsToLineCharSequenceFunction.with(
            column -> 2,
            LineEnding.NL
        );
        final String first = function.apply(table.row(0)).toString();
        final String second = function.apply(table.row(1)).toString();
        this.checkEquals("Victoria    6000000  $12.00\n", first);
        this.checkEquals("Queensland           $11.75\n", second);
        this.checkEquals(first.indexOf("$12.00"), second.indexOf("$11.75"));
        this.checkEquals(false, second.contains("4000000"));
    }

    @Test
    public void testApplyTableRowWithoutColSpanMatchesList() {
        final List<CharSequence> columns = Lists.of("a11\na1", "b2", "c3\nd4");
        final Table table = TextPretty.table().setRow(0, columns);
        final RowColumnsToLineCharSequenceFunction function = this.createFunction();
        this.checkEquals("a11 b2  c3\na1      d4\n", function.apply(columns).toString());
        this.checkEquals(function.apply(columns).toString(), function.apply(table.row(0)).toString());
    }

    @Test
    public void testApplyTableRowWithColSpanAtRightEdge() {
        final Table table = TextPretty.table()
            .setRow(0, Lists.of("a", "b\nbb", "covered"))
            .setColSpan(1, 0, 2);
        final RowColumnsToLineCharSequenceFunction function = this.createFunction();
        this.checkEquals("a b\n  bb\n", function.apply(table.row(0)).toString());
        // A span starting at the last populated column grows the public table.
        final Table lastColumnSpan = table.setColSpan(1, 0, 1).setColSpan(2, 0, 2);
        this.checkEquals(
            "a b   covered\n  bb\n",
            function.apply(lastColumnSpan.row(0)).toString()
        );
        this.checkEquals(
            "a b   covered\n  bb\n",
            function.apply(lastColumnSpan.setSize(3, 1).row(0)).toString()
        );
    }

    // toString.........................................................................................................

    @Test
    public void testToString() {
        this.toStringAndCheck(
            this.createFunction(),
            "RowColumn(s)->Line"
        );
    }

    // helpers..........................................................................................................

    @Override
    public RowColumnsToLineCharSequenceFunction createFunction() {
        return RowColumnsToLineCharSequenceFunction.with(
            this.rightPaddings(),
            LINE_ENDING
        );
    }

    private IntUnaryOperator rightPaddings() {
        return (c) -> c + 1;
    }

    private void applyAndCheck2(final List<CharSequence> columns,
                                final CharSequence text) {
        this.checkEquals(
            text.toString(),
            this.createFunction().apply(columns).toString(),
            columns::toString
        );
    }

    // class............................................................................................................

    @Override
    public Class<RowColumnsToLineCharSequenceFunction> type() {
        return RowColumnsToLineCharSequenceFunction.class;
    }
}
