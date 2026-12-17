package mchorse.mappet.api.expressions;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.states.States;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.capabilities.MappetAttachments;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Lightweight math & logic expression evaluator replacing McLib MathBuilder for 1.21.1.
 * Supports +, -, *, /, %, ^, ==, !=, <, <=, >, >=, &&, ||, !, parentheses, string literals,
 * variables, and built-in Mappet functions (state, world_time, world_is_day, etc.).
 */
public class ExpressionManager {
    private final Map<String, BiFunction<DataContext, List<Object>, Object>> functions = new HashMap<>();

    public ExpressionManager() {
        this.registerDefaults();
    }

    private void registerDefaults() {
        this.register("state", (ctx, args) -> {
            if (args.isEmpty()) return 0.0;
            String key = String.valueOf(args.get(0));
            States states = Mappet.states;
            if (args.size() >= 2 && ctx != null) {
                String target = String.valueOf(args.get(1));
                if ("@s".equals(target) && ctx.subject != null) {
                    states = MappetAttachments.getStates(ctx.subject);
                } else if ("@p".equals(target) && ctx.getPlayer() != null) {
                    states = MappetAttachments.getStates(ctx.getPlayer());
                } else if (!"~".equals(target)) {
                    Entity e = ctx.resolveSelector(target);
                    if (e != null) states = MappetAttachments.getStates(e);
                }
            }
            if (states == null) return 0.0;
            if (states.isString(key)) return states.getString(key);
            if (states.isBoolean(key)) return states.getBoolean(key) ? 1.0 : 0.0;
            return states.getNumber(key);
        });

        this.register("world_time", (ctx, args) ->
                ctx != null && ctx.world != null ? (double) (ctx.world.getDayTime() % 24000L) : 0.0);
        this.register("world_total_time", (ctx, args) ->
                ctx != null && ctx.world != null ? (double) ctx.world.getGameTime() : 0.0);
        this.register("world_is_day", (ctx, args) ->
                ctx != null && ctx.world != null && ctx.world.isDay() ? 1.0 : 0.0);
        this.register("world_is_night", (ctx, args) ->
                ctx != null && ctx.world != null && ctx.world.isNight() ? 1.0 : 0.0);
        this.register("player_is_alive", (ctx, args) ->
                ctx != null && ctx.getPlayer() != null && ctx.getPlayer().isAlive() ? 1.0 : 0.0);
        this.register("abs", (ctx, args) -> args.isEmpty() ? 0.0 : Math.abs(toDouble(args.get(0))));
        this.register("floor", (ctx, args) -> args.isEmpty() ? 0.0 : Math.floor(toDouble(args.get(0))));
        this.register("ceil", (ctx, args) -> args.isEmpty() ? 0.0 : Math.ceil(toDouble(args.get(0))));
        this.register("round", (ctx, args) -> args.isEmpty() ? 0.0 : (double) Math.round(toDouble(args.get(0))));
        this.register("min", (ctx, args) -> args.size() < 2 ? 0.0 : Math.min(toDouble(args.get(0)), toDouble(args.get(1))));
        this.register("max", (ctx, args) -> args.size() < 2 ? 0.0 : Math.max(toDouble(args.get(0)), toDouble(args.get(1))));
        this.register("random", (ctx, args) -> {
            if (args.size() >= 2) {
                double a = toDouble(args.get(0));
                double b = toDouble(args.get(1));
                return a + Math.random() * (b - a);
            }
            if (args.size() == 1) {
                return Math.random() * toDouble(args.get(0));
            }
            return Math.random();
        });
    }

    public void register(String name, BiFunction<DataContext, List<Object>, Object> fn) {
        this.functions.put(name, fn);
    }

    public double evalDouble(String expression, DataContext context) {
        return toDouble(this.eval(expression, context));
    }

    public boolean evalBoolean(String expression, DataContext context) {
        return toBoolean(this.eval(expression, context));
    }

    public Object eval(String expression, DataContext context) {
        return this.eval(expression, context, 0.0);
    }

    public Object eval(String expression, DataContext context, Object fallback) {
        if (expression == null || expression.isBlank()) {
            return fallback;
        }
        try {
            Parser parser = new Parser(expression, context, this.functions);
            return parser.parseExpression();
        } catch (Exception e) {
            Mappet.LOGGER.warn("Failed to evaluate expression '{}': {}", expression, e.getMessage());
            return fallback;
        }
    }

    public static double toDouble(Object o) {
        if (o instanceof Number n) return n.doubleValue();
        if (o instanceof Boolean b) return b ? 1.0 : 0.0;
        if (o instanceof String s) {
            try {
                return Double.parseDouble(s);
            } catch (NumberFormatException ignored) {
                return s.isEmpty() ? 0.0 : 1.0;
            }
        }
        return 0.0;
    }

    public static boolean toBoolean(Object o) {
        if (o instanceof Boolean b) return b;
        if (o instanceof Number n) return n.doubleValue() != 0.0;
        if (o instanceof String s) return !s.isEmpty() && !s.equalsIgnoreCase("false") && !s.equals("0");
        return o != null;
    }

    private static class Parser {
        private final String input;
        private final DataContext context;
        private final Map<String, BiFunction<DataContext, List<Object>, Object>> functions;
        private int pos = 0;

        Parser(String input, DataContext context, Map<String, BiFunction<DataContext, List<Object>, Object>> functions) {
            this.input = input;
            this.context = context;
            this.functions = functions;
        }

        private void skipWhitespace() {
            while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) {
                pos++;
            }
        }

        private boolean match(String token) {
            skipWhitespace();
            if (input.startsWith(token, pos)) {
                pos += token.length();
                return true;
            }
            return false;
        }

        Object parseExpression() {
            return parseOr();
        }

        private Object parseOr() {
            Object left = parseAnd();
            while (match("||")) {
                Object right = parseAnd();
                left = (toBoolean(left) || toBoolean(right)) ? 1.0 : 0.0;
            }
            return left;
        }

        private Object parseAnd() {
            Object left = parseEquality();
            while (match("&&")) {
                Object right = parseEquality();
                left = (toBoolean(left) && toBoolean(right)) ? 1.0 : 0.0;
            }
            return left;
        }

        private Object parseEquality() {
            Object left = parseComparison();
            while (true) {
                if (match("==")) {
                    Object right = parseComparison();
                    left = areEqual(left, right) ? 1.0 : 0.0;
                } else if (match("!=")) {
                    Object right = parseComparison();
                    left = !areEqual(left, right) ? 1.0 : 0.0;
                } else {
                    break;
                }
            }
            return left;
        }

        private boolean areEqual(Object a, Object b) {
            if (a instanceof String sa || b instanceof String sb) {
                return String.valueOf(a).equals(String.valueOf(b));
            }
            return Math.abs(toDouble(a) - toDouble(b)) < 1e-6;
        }

        private Object parseComparison() {
            Object left = parseAddSub();
            while (true) {
                if (match("<=")) {
                    left = toDouble(left) <= toDouble(parseAddSub()) ? 1.0 : 0.0;
                } else if (match(">=")) {
                    left = toDouble(left) >= toDouble(parseAddSub()) ? 1.0 : 0.0;
                } else if (match("<")) {
                    left = toDouble(left) < toDouble(parseAddSub()) ? 1.0 : 0.0;
                } else if (match(">")) {
                    left = toDouble(left) > toDouble(parseAddSub()) ? 1.0 : 0.0;
                } else {
                    break;
                }
            }
            return left;
        }

        private Object parseAddSub() {
            Object left = parseMulDiv();
            while (true) {
                if (match("+")) {
                    Object right = parseMulDiv();
                    if (left instanceof String || right instanceof String) {
                        left = String.valueOf(left) + right;
                    } else {
                        left = toDouble(left) + toDouble(right);
                    }
                } else if (match("-")) {
                    left = toDouble(left) - toDouble(parseMulDiv());
                } else {
                    break;
                }
            }
            return left;
        }

        private Object parseMulDiv() {
            Object left = parseUnary();
            while (true) {
                if (match("*")) {
                    left = toDouble(left) * toDouble(parseUnary());
                } else if (match("/")) {
                    double r = toDouble(parseUnary());
                    left = r == 0 ? 0.0 : toDouble(left) / r;
                } else if (match("%")) {
                    double r = toDouble(parseUnary());
                    left = r == 0 ? 0.0 : toDouble(left) % r;
                } else if (match("^")) {
                    left = Math.pow(toDouble(left), toDouble(parseUnary()));
                } else {
                    break;
                }
            }
            return left;
        }

        private Object parseUnary() {
            if (match("!")) {
                return toBoolean(parseUnary()) ? 0.0 : 1.0;
            }
            if (match("-")) {
                return -toDouble(parseUnary());
            }
            if (match("+")) {
                return toDouble(parseUnary());
            }
            return parsePrimary();
        }

        private Object parsePrimary() {
            skipWhitespace();
            if (pos >= input.length()) {
                return 0.0;
            }
            char c = input.charAt(pos);
            if (c == '(') {
                pos++;
                Object val = parseExpression();
                match(")");
                return val;
            }
            if (c == '"' || c == '\'') {
                char quote = c;
                pos++;
                StringBuilder sb = new StringBuilder();
                while (pos < input.length() && input.charAt(pos) != quote) {
                    if (input.charAt(pos) == '\\' && pos + 1 < input.length()) {
                        pos++;
                    }
                    sb.append(input.charAt(pos++));
                }
                if (pos < input.length()) pos++;
                return sb.toString();
            }
            if (Character.isDigit(c) || c == '.') {
                int start = pos;
                while (pos < input.length() && (Character.isDigit(input.charAt(pos)) || input.charAt(pos) == '.')) {
                    pos++;
                }
                return Double.parseDouble(input.substring(start, pos));
            }
            if (Character.isLetter(c) || c == '_') {
                int start = pos;
                while (pos < input.length() && (Character.isLetterOrDigit(input.charAt(pos)) || input.charAt(pos) == '_' || input.charAt(pos) == '.')) {
                    pos++;
                }
                String ident = input.substring(start, pos);
                if (match("(")) {
                    List<Object> args = new ArrayList<>();
                    if (!match(")")) {
                        do {
                            args.add(parseExpression());
                        } while (match(","));
                        match(")");
                    }
                    BiFunction<DataContext, List<Object>, Object> fn = functions.get(ident);
                    return fn != null ? fn.apply(context, args) : 0.0;
                }
                if ("true".equals(ident)) return 1.0;
                if ("false".equals(ident)) return 0.0;
                if ("PI".equals(ident)) return Math.PI;
                if (context != null && context.getValue(ident) != null) {
                    return context.getValue(ident);
                }
                if (Mappet.states != null && Mappet.states.has(ident)) {
                    return Mappet.states.isString(ident) ? Mappet.states.getString(ident) : Mappet.states.getNumber(ident);
                }
                return 0.0;
            }
            pos++;
            return 0.0;
        }
    }
}
