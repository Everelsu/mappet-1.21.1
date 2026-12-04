package mchorse.mappet.api.utils;

public enum ComparisonMode {
    LESS("<"),
    LESS_THAN("<="),
    EQUALS("=="),
    GREATER_THAN(">="),
    GREATER(">"),
    IS_TRUE("true"),
    IS_FALSE("false"),
    CONTAINS("contains"),
    EXPRESSION("expr");

    public final String symbol;

    ComparisonMode(String symbol) {
        this.symbol = symbol;
    }

    public boolean compare(double a, double b) {
        return switch (this) {
            case LESS -> a < b;
            case LESS_THAN -> a <= b;
            case EQUALS -> Math.abs(a - b) < 1e-6;
            case GREATER_THAN -> a >= b;
            case GREATER -> a > b;
            case IS_TRUE -> a != 0;
            case IS_FALSE -> a == 0;
            default -> false;
        };
    }

    public boolean compareString(String a, String b) {
        String sa = a == null ? "" : a;
        String sb = b == null ? "" : b;
        return switch (this) {
            case EQUALS -> sa.equals(sb);
            case CONTAINS -> sa.contains(sb);
            case IS_TRUE -> !sa.isEmpty() && !sa.equalsIgnoreCase("false") && !sa.equals("0");
            case IS_FALSE -> sa.isEmpty() || sa.equalsIgnoreCase("false") || sa.equals("0");
            default -> false;
        };
    }
}
