package nimmerland.clientperformance.cobblemon;

import com.bedrockk.molang.Expression;
import com.bedrockk.molang.ast.BinaryOpExpression;
import com.bedrockk.molang.ast.BooleanExpression;
import com.bedrockk.molang.ast.BooleanNotExpression;
import com.bedrockk.molang.ast.FuncCallExpression;
import com.bedrockk.molang.ast.NameExpression;
import com.bedrockk.molang.ast.NumberExpression;
import com.bedrockk.molang.ast.StringExpression;
import com.bedrockk.molang.ast.TernaryExpression;
import com.bedrockk.molang.ast.UnaryMinusExpression;
import com.bedrockk.molang.ast.UnaryPlusExpression;
import com.bedrockk.molang.ast.binaryop.BooleanAndExpression;
import com.bedrockk.molang.ast.binaryop.BooleanOrExpression;
import com.bedrockk.molang.ast.binaryop.DivideExpression;
import com.bedrockk.molang.ast.binaryop.EqualExpression;
import com.bedrockk.molang.ast.binaryop.GreaterExpression;
import com.bedrockk.molang.ast.binaryop.GreaterOrEqualExpression;
import com.bedrockk.molang.ast.binaryop.MinusExpression;
import com.bedrockk.molang.ast.binaryop.NotEqualExpression;
import com.bedrockk.molang.ast.binaryop.PlusExpression;
import com.bedrockk.molang.ast.binaryop.PowExpression;
import com.bedrockk.molang.ast.binaryop.SmallerExpression;
import com.bedrockk.molang.ast.binaryop.SmallerOrEqualExpression;
import com.bedrockk.molang.runtime.MoLangEnvironment;
import com.bedrockk.molang.runtime.MoLangMath;
import com.bedrockk.molang.runtime.MoLangRuntime;
import com.bedrockk.molang.runtime.MoParams;
import com.bedrockk.molang.runtime.struct.ArrayStruct;
import com.bedrockk.molang.runtime.struct.ContextStruct;
import com.bedrockk.molang.runtime.struct.MoStruct;
import com.bedrockk.molang.runtime.struct.QueryStruct;
import com.bedrockk.molang.runtime.struct.VariableStruct;
import com.bedrockk.molang.runtime.value.DoubleValue;
import com.bedrockk.molang.runtime.value.MoValue;
import com.bedrockk.molang.runtime.value.StringValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Works out the formulas of animations with plain numbers. The library makes new objects and lists for each number and
 * each name in a formula, every time. Here a formula that has run a few times is taken apart once into {@link Part}s.
 * They ask for the same values and functions in the same order and calculate the same with them. A formula with
 * anything else in it, such as a loop or an assignment, stays with the library.
 */
public final class QuickFormulas {
    /** What an expression remembers about itself. */
    public interface Holder {
        /** The part, {@link #LEFT} if the library works it out, null or an {@link Asked} before that is known. */
        Part nimmerland$part();

        void nimmerland$part(Part part);
    }

    /** So often a formula runs in the library first. While the game starts, each of the many formulas is tried once. */
    private static final int ENOUGH = 20;

    /** Stands for a formula that the library works out. */
    public static final Part LEFT = new Value(DoubleValue.ZERO);

    private static final Asked[] COUNT = new Asked[ENOUGH];

    /** The functions of numbers that {@link Maths} works out, by their place in this list. */
    private static final List<String> KNOWN_MATHS = List.of("sin", "cos", "abs", "min", "max", "clamp", "pow", "sqrt",
            "floor", "ceil", "round", "mod", "lerp");

    static {
        for (int i = 0; i < ENOUGH; i++) COUNT[i] = new Asked(i);
    }

    private QuickFormulas() { }

    /** In place of MoLangRuntime.execute(formula, context): does the same steps around the formula itself. */
    public static MoValue execute(MoLangRuntime runtime, Expression formula, Map<String, MoValue> context,
            Operation<MoValue> library) {
        if (!(formula instanceof Holder holder) || runtime.getClass() != MoLangRuntime.class) {
            return library.call(runtime, formula, context);
        }
        var part = holder.nimmerland$part();
        if (part == null || part.getClass() == Asked.class) {
            int asked = part == null ? 1 : ((Asked) part).times + 1;
            if (asked < ENOUGH) {
                holder.nimmerland$part(COUNT[asked]);
                return library.call(runtime, formula, context);
            }
            try {
                part = take(formula);
            } catch (RuntimeException e) {
                part = LEFT;
            }
            holder.nimmerland$part(part);
        }

        if (part == LEFT) return library.call(runtime, formula, context);
        try {
            var environment = runtime.getEnvironment();
            if (!context.isEmpty()) environment.context = new ContextStruct(context);
            var result = part.value(environment);
            environment.temp.clear();
            environment.context = null;
            return result;
        } catch (RuntimeException e) {
            // A wrong formula fails in the library too, and Cobblemon reports it then. From now on it stays there. If it
            // has already played a sound, for example, that happens a second time, this once.
            holder.nimmerland$part(LEFT);
            return library.call(runtime, formula, context);
        }
    }

    /** Returns LEFT if there is something in it that is not known here. */
    static Part take(Expression e) {
        var kind = e.getClass();
        if (kind == NumberExpression.class || kind == BooleanExpression.class) {
            return e.evaluate(null, null) instanceof DoubleValue number ? new Value(number) : LEFT;
        }
        if (kind == StringExpression.class) return new Text(((StringExpression) e).getString());
        if (kind == NameExpression.class) return new Name(((NameExpression) e).getNames());
        if (kind == FuncCallExpression.class) return call((FuncCallExpression) e);
        if (kind == UnaryPlusExpression.class) return take(((UnaryPlusExpression) e).getExpression());
        if (kind == UnaryMinusExpression.class) {
            return with(take(((UnaryMinusExpression) e).getExpression()), Negative::new);
        }
        if (kind == BooleanNotExpression.class) return with(take(((BooleanNotExpression) e).getExpression()), Not::new);
        if (kind == TernaryExpression.class) {
            var choice = (TernaryExpression) e;
            var when = take(choice.getCondition());
            var then = choice.getThenExpr() == null ? when : take(choice.getThenExpr());
            var other = choice.getElseExpr() == null ? new Value(DoubleValue.ZERO) : take(choice.getElseExpr());
            return when == LEFT || then == LEFT || other == LEFT ? LEFT : new Choice(when, then, other);
        }

        if (e instanceof BinaryOpExpression two) {
            var left = take(two.getLeft());
            var right = left == LEFT ? LEFT : take(two.getRight());
            if (right == LEFT) return LEFT;
            if (kind == PowExpression.class) return new Times(left, right); // its sign is *
            if (kind == PlusExpression.class) {
                return left.plain() && right.plain() ? new Plus(left, right) : new Joined(left, right);
            }
            if (kind == MinusExpression.class) return new Minus(left, right);
            if (kind == DivideExpression.class) return new Divided(left, right);
            if (kind == BooleanAndExpression.class) return new And(left, right);
            if (kind == BooleanOrExpression.class) return new Or(left, right);
            if (kind == EqualExpression.class) return new Same(left, right, true);
            if (kind == NotEqualExpression.class) return new Same(left, right, false);
            if (kind == GreaterExpression.class) return new Compare(left, right, 0);
            if (kind == GreaterOrEqualExpression.class) return new Compare(left, right, 1);
            if (kind == SmallerExpression.class) return new Compare(left, right, 2);
            if (kind == SmallerOrEqualExpression.class) return new Compare(left, right, 3);
        }
        return LEFT;
    }

    private static Part with(Part inside, Function<Part, Part> make) {
        return inside == LEFT ? LEFT : make.apply(inside);
    }

    private static Part call(FuncCallExpression e) {
        if (e.getName().getClass() != NameExpression.class) return LEFT;
        var names = ((NameExpression) e.getName()).getNames();
        var from = e.getArgs();
        var given = new Part[from.length];
        for (int i = 0; i < from.length; i++) {
            given[i] = take(from[i]);
            if (given[i] == LEFT) return LEFT;
        }
        if (names.size() == 2 && names.get(0).equals("math")) {
            int which = KNOWN_MATHS.indexOf(names.get(1));
            int needs = switch (which) {
                case 5, 12 -> 3;
                case 3, 4, 6, 11 -> 2;
                default -> 1;
            };
            var own = MoLangMath.LIBRARY.functions.get(names.get(1));
            // Only the library's own function, and only if it gets all it needs.
            boolean isOwn = own != null && own.getClass().getName().startsWith(MoLangMath.class.getName() + "$");
            if (which >= 0 && isOwn && given.length >= needs && given.length <= 3) {
                return new Maths(names, given, which, own);
            }
        }

        return new Call(names, given);
    }

    /** One piece of a formula. */
    public abstract static class Part {
        /** The number in {@link #value}, as asDouble() gives it. */
        abstract double number(MoLangEnvironment from);

        /** The value as the library would make it. */
        MoValue value(MoLangEnvironment from) {
            return new DoubleValue(number(from));
        }

        /** True if the value is always a DoubleValue, so the number says everything about it. */
        boolean plain() {
            return true;
        }

        /** The same as value.equals(DoubleValue.ZERO) or value.equals(DoubleValue.ONE). */
        final boolean is(MoLangEnvironment from, DoubleValue what) {
            return plain() ? number(from) == what.value : value(from).equals(what);
        }
    }

    /** Not a piece of a formula: counts how often it was asked for. So one field in each expression is enough. */
    private static final class Asked extends Part {
        private final int times;

        Asked(int times) {
            this.times = times;
        }

        @Override
        double number(MoLangEnvironment from) {
            throw new IllegalStateException();
        }
    }

    private static final class Value extends Part {
        private final DoubleValue value;

        Value(DoubleValue value) {
            this.value = value;
        }

        @Override
        double number(MoLangEnvironment from) {
            return value.value;
        }

        @Override
        MoValue value(MoLangEnvironment from) {
            return value;
        }
    }

    private static final class Text extends Part {
        private final StringValue text;

        Text(StringValue text) {
            this.text = text;
        }

        @Override
        double number(MoLangEnvironment from) {
            return text.asDouble();
        }

        @Override
        MoValue value(MoLangEnvironment from) {
            return text;
        }

        @Override
        boolean plain() {
            return false;
        }
    }

    private static final class Negative extends Part {
        private final Part inside;

        Negative(Part inside) {
            this.inside = inside;
        }

        @Override
        double number(MoLangEnvironment from) {
            return -inside.number(from);
        }
    }

    private static final class Not extends Part {
        private final Part inside;

        Not(Part inside) {
            this.inside = inside;
        }

        @Override
        double number(MoLangEnvironment from) {
            return inside.is(from, DoubleValue.ONE) ? 0.0 : 1.0;
        }

        @Override
        MoValue value(MoLangEnvironment from) {
            return inside.is(from, DoubleValue.ONE) ? DoubleValue.ZERO : DoubleValue.ONE;
        }
    }

    private static final class Choice extends Part {
        private final Part when;
        private final Part then;
        private final Part other;
        private final boolean plain;

        Choice(Part when, Part then, Part other) {
            this.when = when;
            this.then = then;
            this.other = other;
            plain = then.plain() && other.plain();
        }

        private Part chosen(MoLangEnvironment from) {
            return when.is(from, DoubleValue.ONE) ? then : other;
        }

        @Override
        double number(MoLangEnvironment from) {
            return chosen(from).number(from);
        }

        @Override
        MoValue value(MoLangEnvironment from) {
            return chosen(from).value(from);
        }

        @Override
        boolean plain() {
            return plain;
        }
    }

    private abstract static class Two extends Part {
        final Part left;
        final Part right;

        Two(Part left, Part right) {
            this.left = left;
            this.right = right;
        }
    }

    private static final class Times extends Two {
        Times(Part left, Part right) {
            super(left, right);
        }

        @Override
        double number(MoLangEnvironment from) {
            return left.number(from) * right.number(from);
        }
    }

    private static final class Minus extends Two {
        Minus(Part left, Part right) {
            super(left, right);
        }

        @Override
        double number(MoLangEnvironment from) {
            return left.number(from) - right.number(from);
        }
    }

    private static final class Divided extends Two {
        Divided(Part left, Part right) {
            super(left, right);
        }

        @Override
        double number(MoLangEnvironment from) {
            return left.number(from) / right.number(from);
        }
    }

    private static final class Plus extends Two {
        Plus(Part left, Part right) {
            super(left, right);
        }

        @Override
        double number(MoLangEnvironment from) {
            return left.number(from) + right.number(from);
        }
    }

    /** A plus with a value that can be a text. */
    private static final class Joined extends Two {
        Joined(Part left, Part right) {
            super(left, right);
        }

        @Override
        double number(MoLangEnvironment from) {
            return value(from).asDouble();
        }

        @Override
        MoValue value(MoLangEnvironment from) {
            var a = left.value(from);
            var b = right.value(from);
            boolean isText = a instanceof StringValue || b instanceof StringValue;
            return isText ? new StringValue(a.asString() + b.asString()) : new DoubleValue(a.asDouble() + b.asDouble());
        }

        @Override
        boolean plain() {
            return false;
        }
    }

    private static final class And extends Two {
        And(Part left, Part right) {
            super(left, right);
        }

        @Override
        double number(MoLangEnvironment from) {
            return !left.is(from, DoubleValue.ZERO) && !right.is(from, DoubleValue.ZERO) ? 1.0 : 0.0;
        }
    }

    private static final class Or extends Two {
        Or(Part left, Part right) {
            super(left, right);
        }

        @Override
        double number(MoLangEnvironment from) {
            return !left.is(from, DoubleValue.ZERO) || !right.is(from, DoubleValue.ZERO) ? 1.0 : 0.0;
        }
    }

    private static final class Same extends Two {
        private final boolean wanted;

        Same(Part left, Part right, boolean wanted) {
            super(left, right);
            this.wanted = wanted;
        }

        @Override
        double number(MoLangEnvironment from) {
            boolean same = left.plain() && right.plain() ? left.number(from) == right.number(from)
                    : left.value(from).equals(right.value(from));
            return same == wanted ? 1.0 : 0.0;
        }
    }

    private static final class Compare extends Two {
        private final int how;

        Compare(Part left, Part right, int how) {
            super(left, right);
            this.how = how;
        }

        @Override
        double number(MoLangEnvironment from) {
            double a = left.number(from);
            double b = right.number(from);
            boolean result = switch (how) {
                case 0 -> a > b;
                case 1 -> a >= b;
                case 2 -> a < b;
                default -> a <= b;
            };
            return result ? 1.0 : 0.0;
        }
    }

    /** Something that a name such as query.anim_time stands for. */
    private static class Name extends Part {
        final ArrayList<String> names;
        final String first;
        final String second;

        Name(ArrayList<String> names) {
            this.names = names;
            boolean two = names.size() == 2 && names.get(1) != null;
            first = two ? names.get(0) : "";
            second = two ? names.get(1) : null;
        }

        @Override
        double number(MoLangEnvironment from) {
            return number(find(from, MoParams.EMPTY));
        }

        @Override
        MoValue value(MoLangEnvironment from) {
            return MoValue.of(find(from, MoParams.EMPTY));
        }

        @Override
        boolean plain() {
            return false;
        }

        static double number(Object found) {
            if (found instanceof MoValue value) return value.asDouble();
            return found instanceof Double number ? number : MoValue.of(found).asDouble();
        }

        /** What MoLangEnvironment.getValue finds, before MoValue.of, which leaves a MoValue as it is. */
        final Object find(MoLangEnvironment from, MoParams given) {
            if (second != null) {
                MoStruct struct = switch (first) {
                    case "query" -> from.query;
                    case "variable" -> from.variable;
                    case "math" -> from.math;
                    case "temp" -> from.temp;
                    case "context" -> from.context;
                    case "array" -> from.array;
                    default -> null;
                };
                if (struct == null) return new DoubleValue(0.0);
                var kind = struct.getClass();
                if (kind == QueryStruct.class) {
                    var function = ((QueryStruct) struct).functions.get(second);
                    if (function == null) return DoubleValue.ZERO;
                    var found = function.apply(given);
                    return found == null ? DoubleValue.ONE : found; // MoValue.of(null) is 1
                }
                if (kind == VariableStruct.class || kind == ContextStruct.class || kind == ArrayStruct.class) {
                    var map = ((VariableStruct) struct).getMap();
                    var value = map.get(second);
                    if (value != null || map.containsKey(second)) return Objects.requireNonNull(value);
                    return new DoubleValue(0.0);
                }
            }
            return Objects.requireNonNull(from.getValue(names.iterator(), given));
        }
    }

    /** A function with what is given to it. */
    private static class Call extends Name {
        final Part[] given;

        Call(ArrayList<String> names, Part[] given) {
            super(names);
            this.given = given;
        }

        @Override
        double number(MoLangEnvironment from) {
            return number(find(from, give(from)));
        }

        @Override
        MoValue value(MoLangEnvironment from) {
            return MoValue.of(find(from, give(from)));
        }

        private MoParams give(MoLangEnvironment from) {
            var values = new ArrayList<MoValue>(given.length);
            for (var part : given) values.add(part.value(from));
            return new MoParams(from, values);
        }
    }

    /** One of the library's own functions of numbers. */
    private static final class Maths extends Call {
        private final int which;
        private final Function<MoParams, Object> own;

        Maths(ArrayList<String> names, Part[] given, int which, Function<MoParams, Object> own) {
            super(names, given);
            this.which = which;
            this.own = own;
        }

        @Override
        boolean plain() {
            return true;
        }

        @Override
        MoValue value(MoLangEnvironment from) {
            return new DoubleValue(number(from));
        }

        @Override
        double number(MoLangEnvironment from) {
            if (from.math != MoLangMath.LIBRARY || from.math.functions.get(second) != own) {
                throw new IllegalStateException("math." + second + " is not the library's own any more");
            }
            double a = number(given[0], from);
            double b = given.length > 1 ? number(given[1], from) : 0.0;
            double c = given.length > 2 ? number(given[2], from) : 0.0;
            return switch (which) {
                case 0 -> Math.sin(a * Math.PI / 180.0);
                case 1 -> Math.cos(a * Math.PI / 180.0);
                case 2 -> Math.abs(a);
                case 3 -> Math.min(a, b);
                case 4 -> Math.max(a, b);
                case 5 -> Math.min(c, Math.max(a, b));
                case 6 -> Math.pow(a, b);
                case 7 -> Math.sqrt(a);
                case 8 -> Math.floor(a);
                case 9 -> Math.ceil(a);
                case 10 -> Math.round(a);
                case 11 -> a % b;
                default -> MoLangMath.lerp(a, b, c);
            };
        }

        /** The library's functions take nothing but numbers. A text ends in an error there as well. */
        private static double number(Part part, MoLangEnvironment from) {
            return part.plain() ? part.number(from) : ((DoubleValue) part.value(from)).value;
        }
    }
}
