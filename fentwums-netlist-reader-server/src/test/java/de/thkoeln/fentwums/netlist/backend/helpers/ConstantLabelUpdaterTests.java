package de.thkoeln.fentwums.netlist.backend.helpers;

import de.thkoeln.fentwums.netlist.backend.datatypes.LabelFormat;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class ConstantLabelUpdaterTests {
    private static Stream<Arguments> provideTestCasesForConversion() {
        List<Arguments> arguments = new ArrayList<>();

        arguments.add(Arguments.of("1", LabelFormat.Verilog, "1"));
        arguments.add(Arguments.of("0", LabelFormat.Verilog, "0"));
        arguments.add(Arguments.of("11111111", LabelFormat.Verilog, "'1"));
        arguments.add(Arguments.of("xxxxxxxx", LabelFormat.Verilog, "8'hx"));
        arguments.add(Arguments.of("00000001", LabelFormat.Verilog, "8'h01"));
        arguments.add(Arguments.of("10000000000000000", LabelFormat.Verilog, "17'h1_00_00"));
        arguments.add(Arguments.of("00000000000000010", LabelFormat.Verilog, "17'h02"));

        return  arguments.stream();
    }

    @ParameterizedTest
    @MethodSource("provideTestCasesForConversion")
    void testLabelContentConversion(String input, LabelFormat labelFormat, String expectedOutput) {
        assertEquals(expectedOutput, ConstantLabelUpdater.formatLabelContents(input, labelFormat));
    }

    @RepeatedTest(100)
    void testLabelContentConversionWithOnes(RepetitionInfo repetitionInfo) {
        StringBuilder sb =  new StringBuilder();
        int currentRepetition = repetitionInfo.getCurrentRepetition() + 3;
        sb.repeat("1", currentRepetition);

        String expected = "'1";

        assertEquals(expected, ConstantLabelUpdater.formatLabelContents(sb.toString(), LabelFormat.Verilog));
    }

    @RepeatedTest(100)
    void testLabelContentConversionWithZeros(RepetitionInfo repetitionInfo) {
        StringBuilder sb =  new StringBuilder();
        int currentRepetition = repetitionInfo.getCurrentRepetition() + 3;
        sb.repeat("0", currentRepetition);

        String expected = "'0";

        assertEquals(expected, ConstantLabelUpdater.formatLabelContents(sb.toString(), LabelFormat.Verilog));
    }

    @RepeatedTest(100)
    void testLabelContentConversionWithUnknowns(RepetitionInfo repetitionInfo) {
        StringBuilder sb =  new StringBuilder();
        int currentRepetition = repetitionInfo.getCurrentRepetition();
        sb.repeat("x", currentRepetition);

        String expected = currentRepetition + "'hx";

        assertEquals(expected, ConstantLabelUpdater.formatLabelContents(sb.toString(), LabelFormat.Verilog));
    }

    @RepeatedTest(100)
    void testLabelContentConversionWithHighImpedance(RepetitionInfo repetitionInfo) {
        StringBuilder sb =  new StringBuilder();
        int currentRepetition = repetitionInfo.getCurrentRepetition();
        sb.repeat("z", currentRepetition);

        String expected = currentRepetition + "'hz";

        assertEquals(expected, ConstantLabelUpdater.formatLabelContents(sb.toString(), LabelFormat.Verilog));
    }
}
