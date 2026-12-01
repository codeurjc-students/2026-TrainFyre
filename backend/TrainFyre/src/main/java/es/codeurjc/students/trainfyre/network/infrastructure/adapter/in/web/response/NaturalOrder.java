package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import java.util.Comparator;

/**
 * Order of names for people: ignores case and compares the runs of digits by their numeric value, so
 * {@code "C2"} comes before {@code "C10"}.
 */
final class NaturalOrder {

    static final Comparator<String> COMPARATOR = NaturalOrder::compare;

    private NaturalOrder() {
    }

    private static int compare(String first, String second) {
        int i = 0;
        int j = 0;
        while (i < first.length() && j < second.length()) {
            int result;
            if (Character.isDigit(first.charAt(i)) && Character.isDigit(second.charAt(j))) {
                int endOfFirst = endOfDigits(first, i);
                int endOfSecond = endOfDigits(second, j);
                result = compareNumbers(first.substring(i, endOfFirst), second.substring(j, endOfSecond));
                i = endOfFirst;
                j = endOfSecond;
            } else {
                result = Character.compare(Character.toLowerCase(first.charAt(i)), Character.toLowerCase(second.charAt(j)));
                i++;
                j++;
            }
            if (result != 0) {
                return result;
            }
        }
        return Integer.compare(first.length() - i, second.length() - j);
    }

    private static int endOfDigits(String text, int start) {
        int end = start;
        while (end < text.length() && Character.isDigit(text.charAt(end))) {
            end++;
        }
        return end;
    }

    /** Compares two runs of digits of any length without parsing them. */
    private static int compareNumbers(String first, String second) {
        String firstNumber = first.replaceFirst("^0+(?=\\d)", "");
        String secondNumber = second.replaceFirst("^0+(?=\\d)", "");
        int byLength = Integer.compare(firstNumber.length(), secondNumber.length());
        return byLength != 0 ? byLength : firstNumber.compareTo(secondNumber);
    }
}
