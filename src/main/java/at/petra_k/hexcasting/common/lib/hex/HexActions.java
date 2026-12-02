package at.petra_k.hexcasting.common.lib.hex;

import at.petra_k.hexcasting.api.HexAPI;
import at.petra_k.hexcasting.api.casting.action.HexAction;
import at.petra_k.hexcasting.api.casting.action.OperationAction;
import at.petra_k.hexcasting.common.casting.ForEachAction;
import at.petra_k.hexcasting.api.casting.action.StackOperationAction;
import at.petra_k.hexcasting.api.casting.eval.CastingException;
import at.petra_k.hexcasting.api.casting.eval.CastingStack;
import at.petra_k.hexcasting.api.casting.eval.Mishap;
import at.petra_k.hexcasting.api.casting.iota.BooleanIota;
import at.petra_k.hexcasting.common.item.ItemHexFocus;
import at.petra_k.hexcasting.common.item.ItemHexStaff;
import at.petra_k.hexcasting.common.item.ItemColorizer;
import at.petra_k.hexcasting.common.item.ItemPackagedSpell;
import at.petra_k.hexcasting.common.item.ItemSpellbook;
import at.petra_k.hexcasting.common.lib.HexItems;
import at.petra_k.hexcasting.common.lib.HexAttributes;
import at.petra_k.hexcasting.common.lib.HexSounds;
import at.petra_k.hexcasting.api.casting.iota.DoubleIota;
import at.petra_k.hexcasting.api.casting.iota.EntityIota;
import at.petra_k.hexcasting.api.casting.iota.Iota;
import at.petra_k.hexcasting.api.casting.iota.ItemIota;
import at.petra_k.hexcasting.api.casting.iota.NullIota;
import at.petra_k.hexcasting.api.casting.iota.ListIota;
import at.petra_k.hexcasting.api.casting.iota.PatternIota;
import at.petra_k.hexcasting.api.casting.iota.Vec3Iota;
import at.petra_k.hexcasting.api.casting.math.HexAngle;
import at.petra_k.hexcasting.api.casting.math.HexDir;
import at.petra_k.hexcasting.api.casting.math.HexPattern;
import at.petra_k.hexcasting.common.casting.HexArithmetics;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import at.petra_k.hexcasting.api.capability.IHexCastingData;
import at.petra_k.hexcasting.api.casting.eval.vm.CastingVM;
import at.petra_k.hexcasting.api.misc.MediaConstants;
import at.petra_k.hexcasting.common.casting.MediaInventoryHelper;
import at.petra_k.hexcasting.common.casting.IotaDataHolder;
import at.petra_k.hexcasting.common.capability.HexCapabilities;
import at.petra_k.hexcasting.common.lib.HexBlocks;
import at.petra_k.hexcasting.common.world.HexEdifiedTreeGenerator;
import at.petra_k.hexcasting.common.world.SentinelData;
import at.petra_k.hexcasting.common.effect.HexPigmentSource;
import at.petra_k.hexcasting.common.config.HexConfig;
import at.petra_k.hexcasting.common.network.MsgBeepS2C;
import at.petrak.paucal.api.PaucalAPI;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.common.network.NetworkRegistry;

/**
 * First portable action slice of Hex Casting.
 *
 * <p>The action ids and registry shape are stable; more 1.20.1 actions can be
 * migrated into this table without changing the evaluator or stack API.</p>
 */
public final class HexActions {
    private static final double RAYCAST_DISTANCE = 32.0D;

    public static final ResourceLocation DUPLICATE_ID = new ResourceLocation(HexAPI.MOD_ID, "duplicate");
public static final HexPattern DUPLICATE_PATTERN =
        pattern(HexDir.EAST, "aadaa");
    public static final HexAction DUPLICATE = register(DUPLICATE_ID, DUPLICATE_PATTERN, stack ->
        stack.push(stack.peek()));

    public static final ResourceLocation SWAP_ID = new ResourceLocation(HexAPI.MOD_ID, "swap");
public static final HexPattern SWAP_PATTERN =
        pattern(HexDir.EAST, "aawdd");
    public static final HexAction SWAP = register(SWAP_ID, SWAP_PATTERN, stack -> {
        at.petra_k.hexcasting.api.casting.iota.Iota top = stack.pop();
        at.petra_k.hexcasting.api.casting.iota.Iota below = stack.pop();
        stack.push(top);
        stack.push(below);
    });

    public static final ResourceLocation ADD_ID = new ResourceLocation(HexAPI.MOD_ID, "add");
public static final HexPattern ADD_PATTERN =
        pattern(HexDir.NORTH_EAST, "waaw");
    public static final HexAction ADD = register(ADD_ID, ADD_PATTERN,
        new OperationAction(2, HexArithmetics::add));

    public static final ResourceLocation NOT_ID = new ResourceLocation(HexAPI.MOD_ID, "not");
public static final HexPattern NOT_PATTERN =
        pattern(HexDir.NORTH_WEST, "dw");
    public static final HexAction NOT = register(NOT_ID, NOT_PATTERN, stack ->
        stack.push(new BooleanIota(!stack.pop(BooleanIota.class).getValue())));

    /** Construct an empty list on the casting stack. */
    public static final ResourceLocation EMPTY_LIST_ID =
        new ResourceLocation(HexAPI.MOD_ID, "empty_list");
    public static final HexPattern EMPTY_LIST_PATTERN =
        pattern(HexDir.NORTH_EAST, "qqaeaae");
    public static final HexAction EMPTY_LIST = register(EMPTY_LIST_ID, EMPTY_LIST_PATTERN, stack ->
        stack.push(new ListIota(Collections.<Iota>emptyList())));

    /** Wrap the top stack value in a one-element list. */
    public static final ResourceLocation SINGLETON_ID =
        new ResourceLocation(HexAPI.MOD_ID, "singleton");
    public static final HexPattern SINGLETON_PATTERN =
        pattern(HexDir.EAST, "adeeed");
    public static final HexAction SINGLETON = register(SINGLETON_ID, SINGLETON_PATTERN, stack -> {
        Iota value = stack.pop();
        stack.push(new ListIota(Collections.singletonList(value)));
    });

    /** Expand the top list back onto the casting stack in list order. */
    public static final ResourceLocation SPLAT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "splat");
    public static final HexPattern SPLAT_PATTERN =
        pattern(HexDir.NORTH_WEST, "qwaeawq");
    public static final HexAction SPLAT = register(SPLAT_ID, SPLAT_PATTERN, stack -> {
        for (Iota value : stack.pop(ListIota.class).getItems()) {
            stack.push(value);
        }
    });

    /** Compare two stack values using their Iota value semantics. */
    public static final ResourceLocation EQUALITY_ID = new ResourceLocation(HexAPI.MOD_ID, "equals");
public static final HexPattern EQUALITY_PATTERN =
        pattern(HexDir.EAST, "ad");
    public static final HexAction EQUALITY = register(EQUALITY_ID, EQUALITY_PATTERN, stack -> {
        Iota right = stack.pop();
        Iota left = stack.pop();
        stack.push(new BooleanIota(Iota.tolerates(left, right)));
    });

    /** Tolerant value inequality, complementary to equals. */
    public static final ResourceLocation NOT_EQUALS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "not_equals");
    public static final HexPattern NOT_EQUALS_PATTERN =
        pattern(HexDir.EAST, "da");
    public static final HexAction NOT_EQUALS = register(NOT_EQUALS_ID, NOT_EQUALS_PATTERN, stack -> {
        Iota right = stack.pop();
        Iota left = stack.pop();
        stack.push(new BooleanIota(!Iota.tolerates(left, right)));
    });

    /** Compare only the kinds of two stack values, ignoring their payloads. */
    public static final ResourceLocation TYPE_EQUALITY_ID = new ResourceLocation(HexAPI.MOD_ID, "type_equals");
public static final HexPattern TYPE_EQUALITY_PATTERN =
        pattern(HexDir.EAST, "wawdw");
    public static final HexAction TYPE_EQUALITY = register(TYPE_EQUALITY_ID, TYPE_EQUALITY_PATTERN, stack -> {
        Iota right = stack.pop();
        Iota left = stack.pop();
        stack.push(new BooleanIota(left.getType() == right.getType()));
    });

    /** Inequality of Iota kinds, ignoring payloads. */
    public static final ResourceLocation TYPE_NOT_EQUALS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "type_not_equals");
    public static final HexPattern TYPE_NOT_EQUALS_PATTERN =
        pattern(HexDir.EAST, "wdwaw");
    public static final HexAction TYPE_NOT_EQUALS = register(
        TYPE_NOT_EQUALS_ID, TYPE_NOT_EQUALS_PATTERN, stack -> {
            Iota right = stack.pop();
            Iota left = stack.pop();
            stack.push(new BooleanIota(left.getType() != right.getType()));
        });

    /** Convert any Iota's truthiness to an explicit Boolean Iota. */
    public static final ResourceLocation COERCE_TO_BOOL_ID = new ResourceLocation(HexAPI.MOD_ID, "bool_coerce");
public static final HexPattern COERCE_TO_BOOL_PATTERN =
        pattern(HexDir.NORTH_EAST, "aw");
    public static final HexAction COERCE_TO_BOOL = register(COERCE_TO_BOOL_ID, COERCE_TO_BOOL_PATTERN, stack ->
        stack.push(new BooleanIota(stack.pop().isTruthy())));

    /** Select the true or false branch; stack order is condition, true value, false value. */
    public static final ResourceLocation BOOL_IF_ID = new ResourceLocation(HexAPI.MOD_ID, "if");
public static final HexPattern BOOL_IF_PATTERN =
        pattern(HexDir.SOUTH_EAST, "awdd");
    public static final HexAction BOOL_IF = register(BOOL_IF_ID, BOOL_IF_PATTERN,
        new at.petra_k.hexcasting.common.casting.BranchAction());

    /** Push a uniformly distributed double in the half-open interval [0, 1). */
    public static final ResourceLocation RANDOM_ID =
        new ResourceLocation(HexAPI.MOD_ID, "random");
    public static final HexPattern RANDOM_PATTERN =
        pattern(HexDir.NORTH_WEST, "eqqq");
    public static final HexAction RANDOM = register(RANDOM_ID, RANDOM_PATTERN,
        stack -> stack.push(new DoubleIota(Math.random())));

    /** Print the top Iota without consuming it. */
    public static final ResourceLocation PRINT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "print");
    public static final HexPattern PRINT_PATTERN =
        pattern(HexDir.NORTH_EAST, "de");
    public static final HexAction PRINT = register(PRINT_ID, PRINT_PATTERN,
        new at.petra_k.hexcasting.common.casting.PrintAction());

    /** Numeric comparison actions copied from the 1.20.1 pure stack semantics. */
    public static final ResourceLocation GREATER_ID =
        new ResourceLocation(HexAPI.MOD_ID, "greater");
    public static final HexPattern GREATER_PATTERN =
        pattern(HexDir.SOUTH_EAST, "e");
    public static final HexAction GREATER = register(GREATER_ID, GREATER_PATTERN,
        new OperationAction(2, at.petra_k.hexcasting.common.casting.IotaArithmetics::greater));

    public static final ResourceLocation LESS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "less");
    public static final HexPattern LESS_PATTERN =
        pattern(HexDir.SOUTH_WEST, "q");
    public static final HexAction LESS = register(LESS_ID, LESS_PATTERN,
        new OperationAction(2, at.petra_k.hexcasting.common.casting.IotaArithmetics::less));

    public static final ResourceLocation GREATER_EQ_ID =
        new ResourceLocation(HexAPI.MOD_ID, "greater_eq");
    public static final HexPattern GREATER_EQ_PATTERN =
        pattern(HexDir.SOUTH_EAST, "ee");
    public static final HexAction GREATER_EQ = register(GREATER_EQ_ID, GREATER_EQ_PATTERN,
        new OperationAction(2, at.petra_k.hexcasting.common.casting.IotaArithmetics::greaterEq));

    public static final ResourceLocation LESS_EQ_ID =
        new ResourceLocation(HexAPI.MOD_ID, "less_eq");
    public static final HexPattern LESS_EQ_PATTERN =
        pattern(HexDir.SOUTH_WEST, "qq");
    public static final HexAction LESS_EQ = register(LESS_EQ_ID, LESS_EQ_PATTERN,
        new OperationAction(2, at.petra_k.hexcasting.common.casting.IotaArithmetics::lessEq));

    /** Append one Iota to the end of a list. */
    public static final ResourceLocation APPEND_ID =
        new ResourceLocation(HexAPI.MOD_ID, "append");
    public static final HexPattern APPEND_PATTERN =
        pattern(HexDir.SOUTH_WEST, "edqde");
    public static final HexAction APPEND = register(APPEND_ID, APPEND_PATTERN, stack -> {
        Iota value = stack.pop();
        ListIota list = stack.pop(ListIota.class, 1);
        java.util.ArrayList<Iota> items = new java.util.ArrayList<>(list.getItems());
        items.add(value);
        stack.push(new ListIota(items));
    });

    /** Remove the last element from a list and return the shortened list and element. */
    public static final ResourceLocation UNAPPEND_ID =
        new ResourceLocation(HexAPI.MOD_ID, "unappend");
    public static final HexPattern UNAPPEND_PATTERN =
        pattern(HexDir.NORTH_WEST, "qaeaq");
    public static final HexAction UNAPPEND = register(UNAPPEND_ID, UNAPPEND_PATTERN, stack -> {
        ListIota list = stack.pop(ListIota.class);
        if (list.getItems().isEmpty()) {
            stack.push(list);
            stack.push(new NullIota());
            return;
        }
        java.util.List<Iota> items = list.getItems();
        stack.push(new ListIota(items.subList(0, items.size() - 1)));
        stack.push(items.get(items.size() - 1));
    });

    /** Read a zero-based integer index from a list. */
    public static final ResourceLocation INDEX_ID =
        new ResourceLocation(HexAPI.MOD_ID, "index");
    public static final HexPattern INDEX_PATTERN =
        pattern(HexDir.NORTH_WEST, "deeed");
    public static final HexAction INDEX = register(INDEX_ID, INDEX_PATTERN, stack -> {
        DoubleIota indexIota = stack.pop(DoubleIota.class, 0);
        ListIota list = stack.pop(ListIota.class, 1);
        int index = requireRoundedInteger(indexIota);
        if (index < 0 || index >= list.getItems().size()) {
            stack.push(new NullIota());
        } else {
            stack.push(list.getItems().get(index));
        }
    });

    /** Reverse the contents of a list without mutating the source Iota. */
    public static final ResourceLocation REVERSE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "reverse");
    public static final HexPattern REVERSE_PATTERN =
        pattern(HexDir.EAST, "qqqaede");
    public static final HexAction REVERSE = register(REVERSE_ID, REVERSE_PATTERN, stack -> {
        ListIota list = stack.pop(ListIota.class);
        java.util.ArrayList<Iota> items = new java.util.ArrayList<>(list.getItems());
        java.util.Collections.reverse(items);
        stack.push(new ListIota(items));
    });

    /** Consume a count and collect that many preceding stack values into a list. */
    public static final ResourceLocation LAST_N_LIST_ID =
        new ResourceLocation(HexAPI.MOD_ID, "last_n_list");
    public static final HexPattern LAST_N_LIST_PATTERN =
        pattern(HexDir.SOUTH_WEST, "ewdqdwe");
    public static final HexAction LAST_N_LIST = register(LAST_N_LIST_ID, LAST_N_LIST_PATTERN, stack -> {
        int count = requireInteger(stack.pop(DoubleIota.class), stack.size());
        java.util.ArrayList<Iota> items = new java.util.ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            items.add(stack.pop());
        }
        java.util.Collections.reverse(items);
        stack.push(new ListIota(items));
    });

    /** Ported arithmetic action from the 1.20.1 registry: sub. */
    public static final ResourceLocation SUB_ID =
        new ResourceLocation(HexAPI.MOD_ID, "sub");
    public static final HexPattern SUB_PATTERN =
        pattern(HexDir.NORTH_WEST, "wddw");
    public static final HexAction SUB = register(SUB_ID, SUB_PATTERN,
        new OperationAction(2, HexArithmetics::subtract));

    /** Ported arithmetic action from the 1.20.1 registry: mul. */
    public static final ResourceLocation MUL_DOT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "mul");
    public static final HexPattern MUL_DOT_PATTERN =
        pattern(HexDir.SOUTH_EAST, "waqaw");
    public static final HexAction MUL_DOT = register(MUL_DOT_ID, MUL_DOT_PATTERN, new OperationAction(2, HexArithmetics::multiply));

    /** Ported arithmetic action from the 1.20.1 registry: div. */
    public static final ResourceLocation DIV_CROSS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "div");
    public static final HexPattern DIV_CROSS_PATTERN =
        pattern(HexDir.NORTH_EAST, "wdedw");
    public static final HexAction DIV_CROSS = register(DIV_CROSS_ID, DIV_CROSS_PATTERN, new OperationAction(2, HexArithmetics::divide));

    /** Ported arithmetic action from the 1.20.1 registry: abs. */
    public static final ResourceLocation ABS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "abs");
    public static final HexPattern ABS_PATTERN =
        pattern(HexDir.NORTH_EAST, "wqaqw");
    public static final HexAction ABS = register(ABS_ID, ABS_PATTERN,
        new OperationAction(1, HexArithmetics::absolute));

    /** Ported arithmetic action from the 1.20.1 registry: pow. */
    public static final ResourceLocation POW_PROJ_ID =
        new ResourceLocation(HexAPI.MOD_ID, "pow");
    public static final HexPattern POW_PROJ_PATTERN =
        pattern(HexDir.NORTH_WEST, "wedew");
    public static final HexAction POW_PROJ = register(POW_PROJ_ID, POW_PROJ_PATTERN, new OperationAction(2, HexArithmetics::power));

    /** Ported arithmetic action from the 1.20.1 registry: floor. */
    public static final ResourceLocation FLOOR_ID =
        new ResourceLocation(HexAPI.MOD_ID, "floor");
    public static final HexPattern FLOOR_PATTERN =
        pattern(HexDir.EAST, "ewq");
    public static final HexAction FLOOR = register(FLOOR_ID, FLOOR_PATTERN,
        new OperationAction(1, HexArithmetics::floor));

    /** Ported arithmetic action from the 1.20.1 registry: ceil. */
    public static final ResourceLocation CEIL_ID =
        new ResourceLocation(HexAPI.MOD_ID, "ceil");
    public static final HexPattern CEIL_PATTERN =
        pattern(HexDir.EAST, "qwe");
    public static final HexAction CEIL = register(CEIL_ID, CEIL_PATTERN,
        new OperationAction(1, HexArithmetics::ceil));

    /** Ported arithmetic action from the 1.20.1 registry: modulo. */
    public static final ResourceLocation MODULO_ID =
        new ResourceLocation(HexAPI.MOD_ID, "modulo");
    public static final HexPattern MODULO_PATTERN =
        pattern(HexDir.NORTH_EAST, "addwaad");
    public static final HexAction MODULO = register(MODULO_ID, MODULO_PATTERN,
        new OperationAction(2, HexArithmetics::modulo));
    /** Ported pure action from the 1.20.1 registry: const/null. */
    public static final ResourceLocation CONST_NULL_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/null");
    public static final HexPattern CONST_NULL_PATTERN =
        pattern(HexDir.EAST, "d");
    public static final HexAction CONST_NULL = register(CONST_NULL_ID, CONST_NULL_PATTERN, stack -> {
        stack.push(new NullIota());
    });

    /** Ported pure action from the 1.20.1 registry: const/true. */
    public static final ResourceLocation CONST_TRUE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/true");
    public static final HexPattern CONST_TRUE_PATTERN =
        pattern(HexDir.SOUTH_EAST, "aqae");
    public static final HexAction CONST_TRUE = register(CONST_TRUE_ID, CONST_TRUE_PATTERN, stack -> {
        stack.push(new BooleanIota(true));
    });

    /** Ported pure action from the 1.20.1 registry: const/false. */
    public static final ResourceLocation CONST_FALSE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/false");
    public static final HexPattern CONST_FALSE_PATTERN =
        pattern(HexDir.NORTH_EAST, "dedq");
    public static final HexAction CONST_FALSE = register(CONST_FALSE_ID, CONST_FALSE_PATTERN, stack -> {
        stack.push(new BooleanIota(false));
    });

    /** Ported pure action from the 1.20.1 registry: const/double/pi. */
    public static final ResourceLocation CONST_DOUBLE_PI_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/double/pi");
    public static final HexPattern CONST_DOUBLE_PI_PATTERN =
        pattern(HexDir.NORTH_EAST, "qdwdq");
    public static final HexAction CONST_DOUBLE_PI = register(CONST_DOUBLE_PI_ID, CONST_DOUBLE_PI_PATTERN, stack -> {
        stack.push(new DoubleIota(Math.PI));
    });

    /** Ported pure action from the 1.20.1 registry: const/double/tau. */
    public static final ResourceLocation CONST_DOUBLE_TAU_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/double/tau");
    public static final HexPattern CONST_DOUBLE_TAU_PATTERN =
        pattern(HexDir.NORTH_WEST, "eawae");
    public static final HexAction CONST_DOUBLE_TAU = register(CONST_DOUBLE_TAU_ID, CONST_DOUBLE_TAU_PATTERN, stack -> {
        stack.push(new DoubleIota(Math.PI * 2.0D));
    });

    /** Ported pure action from the 1.20.1 registry: const/double/e. */
    public static final ResourceLocation CONST_DOUBLE_E_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/double/e");
    public static final HexPattern CONST_DOUBLE_E_PATTERN =
        pattern(HexDir.EAST, "aaq");
    public static final HexAction CONST_DOUBLE_E = register(CONST_DOUBLE_E_ID, CONST_DOUBLE_E_PATTERN, stack -> {
        stack.push(new DoubleIota(Math.E));
    });

    /** Ported pure action from the 1.20.1 registry: const/double/phi. */
    public static final ResourceLocation CONST_DOUBLE_PHI_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/double/phi");
    public static final HexPattern CONST_DOUBLE_PHI_PATTERN =
        pattern(HexDir.NORTH_EAST, "wdded");
    public static final HexAction CONST_DOUBLE_PHI = register(CONST_DOUBLE_PHI_ID, CONST_DOUBLE_PHI_PATTERN, stack -> {
        stack.push(new DoubleIota((1.0D + Math.sqrt(5.0D)) / 2.0D));
    });

    /** Ported pure action from the 1.20.1 registry: and. */
    public static final ResourceLocation AND_ID =
        new ResourceLocation(HexAPI.MOD_ID, "and");
    public static final HexPattern AND_PATTERN =
        pattern(HexDir.NORTH_EAST, "wdw");
    public static final HexAction AND = register(AND_ID, AND_PATTERN,
        new OperationAction(2, at.petra_k.hexcasting.common.casting.IotaArithmetics::and));

    /** Ported pure action from the 1.20.1 registry: or. */
    public static final ResourceLocation OR_ID =
        new ResourceLocation(HexAPI.MOD_ID, "or");
    public static final HexPattern OR_PATTERN =
        pattern(HexDir.SOUTH_EAST, "waw");
    public static final HexAction OR = register(OR_ID, OR_PATTERN,
        new OperationAction(2, at.petra_k.hexcasting.common.casting.IotaArithmetics::or));
    /** Read the spell-local value, defaulting to the Null Iota. */
    public static final ResourceLocation READ_LOCAL_ID =
        new ResourceLocation(HexAPI.MOD_ID, "read/local");
    public static final HexPattern READ_LOCAL_PATTERN =
        pattern(HexDir.NORTH_EAST, "qeewdweddw");
    public static final HexAction READ_LOCAL = register(READ_LOCAL_ID, READ_LOCAL_PATTERN, stack ->
        stack.push(stack.readLocal()));

    /** Pop an Iota and store it in the spell-local slot. */
    public static final ResourceLocation WRITE_LOCAL_ID =
        new ResourceLocation(HexAPI.MOD_ID, "write/local");
    public static final HexPattern WRITE_LOCAL_PATTERN =
        pattern(HexDir.NORTH_WEST, "eqqwawqaaw");
    public static final HexAction WRITE_LOCAL = register(WRITE_LOCAL_ID, WRITE_LOCAL_PATTERN, stack ->
        stack.writeLocal(stack.pop()));

    /** Ported vector constant from the 1.20.1 registry: const/vec/px. */
    public static final ResourceLocation CONST_VEC_PX_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/vec/px");
    public static final HexPattern CONST_VEC_PX_PATTERN =
        pattern(HexDir.NORTH_WEST, "qqqqqea");
    public static final HexAction CONST_VEC_PX = register(CONST_VEC_PX_ID, CONST_VEC_PX_PATTERN, stack ->
        stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(1.0D, 0.0D, 0.0D))));

    /** Ported vector constant from the 1.20.1 registry: const/vec/py. */
    public static final ResourceLocation CONST_VEC_PY_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/vec/py");
    public static final HexPattern CONST_VEC_PY_PATTERN =
        pattern(HexDir.NORTH_WEST, "qqqqqew");
    public static final HexAction CONST_VEC_PY = register(CONST_VEC_PY_ID, CONST_VEC_PY_PATTERN, stack ->
        stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(0.0D, 1.0D, 0.0D))));

    /** Ported vector constant from the 1.20.1 registry: const/vec/pz. */
    public static final ResourceLocation CONST_VEC_PZ_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/vec/pz");
    public static final HexPattern CONST_VEC_PZ_PATTERN =
        pattern(HexDir.NORTH_WEST, "qqqqqed");
    public static final HexAction CONST_VEC_PZ = register(CONST_VEC_PZ_ID, CONST_VEC_PZ_PATTERN, stack ->
        stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(0.0D, 0.0D, 1.0D))));

    /** Ported vector constant from the 1.20.1 registry: const/vec/nx. */
    public static final ResourceLocation CONST_VEC_NX_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/vec/nx");
    public static final HexPattern CONST_VEC_NX_PATTERN =
        pattern(HexDir.SOUTH_WEST, "eeeeeqa");
    public static final HexAction CONST_VEC_NX = register(CONST_VEC_NX_ID, CONST_VEC_NX_PATTERN, stack ->
        stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(-1.0D, 0.0D, 0.0D))));

    /** Ported vector constant from the 1.20.1 registry: const/vec/ny. */
    public static final ResourceLocation CONST_VEC_NY_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/vec/ny");
    public static final HexPattern CONST_VEC_NY_PATTERN =
        pattern(HexDir.SOUTH_WEST, "eeeeeqw");
    public static final HexAction CONST_VEC_NY = register(CONST_VEC_NY_ID, CONST_VEC_NY_PATTERN, stack ->
        stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(0.0D, -1.0D, 0.0D))));

    /** Ported vector constant from the 1.20.1 registry: const/vec/nz. */
    public static final ResourceLocation CONST_VEC_NZ_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/vec/nz");
    public static final HexPattern CONST_VEC_NZ_PATTERN =
        pattern(HexDir.SOUTH_WEST, "eeeeeqd");
    public static final HexAction CONST_VEC_NZ = register(CONST_VEC_NZ_ID, CONST_VEC_NZ_PATTERN, stack ->
        stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(0.0D, 0.0D, -1.0D))));

    /** Ported vector constant from the 1.20.1 registry: const/vec/0. */
    public static final ResourceLocation CONST_VEC_ZERO_ID =
        new ResourceLocation(HexAPI.MOD_ID, "const/vec/0");
    public static final HexPattern CONST_VEC_ZERO_PATTERN =
        pattern(HexDir.NORTH_WEST, "qqqqq");
    public static final HexAction CONST_VEC_ZERO = register(CONST_VEC_ZERO_ID, CONST_VEC_ZERO_PATTERN, stack ->
        stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(0.0D, 0.0D, 0.0D))));
    /** Construct a vector from x, y, and z numeric stack values. */
    public static final ResourceLocation CONSTRUCT_VEC_ID =
        new ResourceLocation(HexAPI.MOD_ID, "construct_vec");
    public static final HexPattern CONSTRUCT_VEC_PATTERN =
        pattern(HexDir.EAST, "eqqqqq");
    public static final HexAction CONSTRUCT_VEC = register(CONSTRUCT_VEC_ID, CONSTRUCT_VEC_PATTERN, stack -> {
        double z = stack.pop(DoubleIota.class, 0).getValue();
        double y = stack.pop(DoubleIota.class, 1).getValue();
        double x = stack.pop(DoubleIota.class, 2).getValue();
        stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(x, y, z)));
    });

    /** Expand a vector into x, y, and z numeric stack values. */
    public static final ResourceLocation DECONSTRUCT_VEC_ID =
        new ResourceLocation(HexAPI.MOD_ID, "deconstruct_vec");
    public static final HexPattern DECONSTRUCT_VEC_PATTERN =
        pattern(HexDir.EAST, "qeeeee");
    public static final HexAction DECONSTRUCT_VEC = register(DECONSTRUCT_VEC_ID, DECONSTRUCT_VEC_PATTERN, stack -> {
        net.minecraft.util.math.Vec3d value = stack.pop(Vec3Iota.class).getValue();
        stack.push(new DoubleIota(value.x));
        stack.push(new DoubleIota(value.y));
        stack.push(new DoubleIota(value.z));
    });
    /** Coerce a number or vector to its nearest signed axial form. */
    public static final ResourceLocation COERCE_AXIAL_ID =
        new ResourceLocation(HexAPI.MOD_ID, "coerce_axial");
    public static final HexPattern COERCE_AXIAL_PATTERN =
        pattern(HexDir.NORTH_WEST, "qqqqqaww");
    public static final HexAction COERCE_AXIAL = register(COERCE_AXIAL_ID, COERCE_AXIAL_PATTERN, stack -> {
        Iota value = stack.pop();
        if (value instanceof DoubleIota) {
            stack.push(new DoubleIota(Math.signum(((DoubleIota) value).getValue())));
            return;
        }
        if (!(value instanceof Vec3Iota)) {
            throw Mishap.invalidIota(value, 0, "numvec");
        }

        net.minecraft.util.math.Vec3d vector = ((Vec3Iota) value).getValue();
        double x = Math.abs(vector.x);
        double y = Math.abs(vector.y);
        double z = Math.abs(vector.z);
        if (x == 0.0D && y == 0.0D && z == 0.0D) {
            stack.push(new Vec3Iota(vector));
        } else if (x >= y && x >= z) {
            stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(
                Math.copySign(1.0D, vector.x), 0.0D, 0.0D)));
        } else if (y >= z) {
            stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(
                0.0D, Math.copySign(1.0D, vector.y), 0.0D)));
        } else {
            stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(
                0.0D, 0.0D, Math.copySign(1.0D, vector.z))));
        }
    });

    /** Find the first equal Iota in a list, or -1 when absent. */
    public static final ResourceLocation INDEX_OF_ID =
        new ResourceLocation(HexAPI.MOD_ID, "index_of");
    public static final HexPattern INDEX_OF_PATTERN =
        pattern(HexDir.EAST, "dedqde");
    public static final HexAction INDEX_OF = register(INDEX_OF_ID, INDEX_OF_PATTERN, stack -> {
        Iota value = stack.pop();
        ListIota list = stack.pop(ListIota.class, 1);
        int index = -1;
        for (int i = 0; i < list.getItems().size(); i++) {
            if (Iota.tolerates(list.getItems().get(i), value)) {
                index = i;
                break;
            }
        }
        stack.push(new DoubleIota(index));
    });

    /** Remove a zero-based list element and return the shortened list. */
    public static final ResourceLocation REMOVE_FROM_ID =
        new ResourceLocation(HexAPI.MOD_ID, "remove_from");
    public static final HexPattern REMOVE_FROM_PATTERN =
        pattern(HexDir.SOUTH_WEST, "edqdewaqa");
    public static final HexAction REMOVE_FROM = register(REMOVE_FROM_ID, REMOVE_FROM_PATTERN, stack -> {
        DoubleIota indexIota = stack.pop(DoubleIota.class, 0);
        ListIota list = stack.pop(ListIota.class, 1);
        int index = requireRoundedInteger(indexIota);
        if (index < 0 || index >= list.getItems().size()) {
            stack.push(list);
            return;
        }
        java.util.ArrayList<Iota> items = new java.util.ArrayList<>(list.getItems());
        items.remove(index);
        stack.push(new ListIota(items));
    });

    /** Return the half-open slice [start, end) of a list. */
    public static final ResourceLocation SLICE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "slice");
    public static final HexPattern SLICE_PATTERN =
        pattern(HexDir.NORTH_WEST, "qaeaqwded");
    public static final HexAction SLICE = register(SLICE_ID, SLICE_PATTERN, stack -> {
        DoubleIota index1Iota = stack.pop(DoubleIota.class, 0);
        DoubleIota index0Iota = stack.pop(DoubleIota.class, 1);
        ListIota list = stack.pop(ListIota.class, 2);
        int index0 = requireInteger(index0Iota, list.getItems().size(), 1);
        int index1 = requireInteger(index1Iota, list.getItems().size(), 0);
        if (index0 == index1) {
            stack.push(new ListIota(java.util.Collections.<Iota>emptyList()));
            return;
        }
        int start = Math.min(index0, index1);
        int end = Math.max(index0, index1);
        stack.push(new ListIota(list.getItems().subList(start, end)));
    });

    /** Replace a zero-based list element and return the new list. */
    public static final ResourceLocation REPLACE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "replace");
    public static final HexPattern REPLACE_PATTERN =
        pattern(HexDir.NORTH_WEST, "wqaeaqw");
    public static final HexAction REPLACE = register(REPLACE_ID, REPLACE_PATTERN, stack -> {
        Iota value = stack.pop();
        DoubleIota indexIota = stack.pop(DoubleIota.class, 1);
        ListIota list = stack.pop(ListIota.class, 2);
        int index = requireListIndex(indexIota, list.getItems().size(), 1);
        java.util.ArrayList<Iota> items = new java.util.ArrayList<>(list.getItems());
        items.set(index, value);
        stack.push(new ListIota(items));
    });
    /** Rotate the top three stack values using OpTwiddling lookup [1, 2, 0]. */
    public static final ResourceLocation ROTATE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "rotate");
    public static final HexPattern ROTATE_PATTERN =
        pattern(HexDir.EAST, "aaeaa");
    public static final HexAction ROTATE = register(ROTATE_ID, ROTATE_PATTERN, stack -> {
        Iota top = stack.pop();
        Iota middle = stack.pop();
        Iota bottom = stack.pop();
        stack.push(middle);
        stack.push(top);
        stack.push(bottom);
    });

    /** Reverse-rotate the top three stack values using lookup [2, 0, 1]. */
    public static final ResourceLocation ROTATE_REVERSE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "rotate_reverse");
    public static final HexPattern ROTATE_REVERSE_PATTERN =
        pattern(HexDir.NORTH_EAST, "ddqdd");
    public static final HexAction ROTATE_REVERSE = register(ROTATE_REVERSE_ID, ROTATE_REVERSE_PATTERN, stack -> {
        Iota top = stack.pop();
        Iota middle = stack.pop();
        Iota bottom = stack.pop();
        stack.push(top);
        stack.push(bottom);
        stack.push(middle);
    });

    /** Duplicate the second-from-top Iota using OpTwiddling lookup [0, 1, 0]. */
    public static final ResourceLocation OVER_ID =
        new ResourceLocation(HexAPI.MOD_ID, "over");
    public static final HexPattern OVER_PATTERN =
        pattern(HexDir.EAST, "aaedd");
    public static final HexAction OVER = register(OVER_ID, OVER_PATTERN, stack -> {
        Iota top = stack.pop();
        Iota belowTop = stack.pop();
        stack.push(belowTop);
        stack.push(top);
        stack.push(belowTop);
    });

    /** Push the current number of Iotas on the stack. */
    public static final ResourceLocation STACK_LEN_ID =
        new ResourceLocation(HexAPI.MOD_ID, "stack_len");
    public static final HexPattern STACK_LEN_PATTERN =
        pattern(HexDir.NORTH_WEST, "qwaeawqaeaqa");
    public static final HexAction STACK_LEN = register(STACK_LEN_ID, STACK_LEN_PATTERN, stack ->
        stack.push(new DoubleIota(stack.size())));
    /** Duplicate the second-from-top value above the top value (OpTwiddling [1, 0, 1]). */
    public static final ResourceLocation TUCK_ID =
        new ResourceLocation(HexAPI.MOD_ID, "tuck");
    public static final HexPattern TUCK_PATTERN =
        pattern(HexDir.EAST, "ddqaa");
    public static final HexAction TUCK = register(TUCK_ID, TUCK_PATTERN, stack -> {
        Iota top = stack.pop();
        Iota belowTop = stack.pop();
        stack.push(top);
        stack.push(belowTop);
        stack.push(top);
    });

    /** Duplicate the top two values (OpTwiddling [0, 1, 0, 1]). */
    public static final ResourceLocation TWO_DUP_ID =
        new ResourceLocation(HexAPI.MOD_ID, "2dup");
    public static final HexPattern TWO_DUP_PATTERN =
        pattern(HexDir.EAST, "aadadaaw");
    public static final HexAction TWO_DUP = register(TWO_DUP_ID, TWO_DUP_PATTERN, stack -> {
        Iota top = stack.pop();
        Iota belowTop = stack.pop();
        stack.push(belowTop);
        stack.push(top);
        stack.push(belowTop);
        stack.push(top);
    });

    /** Duplicate the top stack value N times, consuming the value and count. */
    public static final ResourceLocation DUPLICATE_N_ID =
        new ResourceLocation(HexAPI.MOD_ID, "duplicate_n");
    public static final HexPattern DUPLICATE_N_PATTERN =
        pattern(HexDir.EAST, "aadaadaa");
    public static final HexAction DUPLICATE_N = register(DUPLICATE_N_ID, DUPLICATE_N_PATTERN, stack -> {
        long requestedCount = requireNonNegativeLong(stack.pop(DoubleIota.class));
        int count = (int) Math.min(requestedCount, (long) Iota.MAX_SERIALIZATION_TOTAL);
        Iota value = stack.pop();
        for (int i = 0; i < count; i++) {
            stack.push(value);
        }
    });

    /** Move a stack value by the signed depth encoded on top of the stack. */
    public static final ResourceLocation FISHERMAN_ID =
        new ResourceLocation(HexAPI.MOD_ID, "fisherman");
    public static final HexPattern FISHERMAN_PATTERN =
        pattern(HexDir.WEST, "ddad");
    public static final HexAction FISHERMAN = register(FISHERMAN_ID, FISHERMAN_PATTERN, stack -> {
        DoubleIota depthIota = stack.pop(DoubleIota.class);
        int maxDepth = stack.size() - 1;
        int depth = requireSignedInteger(depthIota, maxDepth);
        java.util.ArrayList<Iota> values = new java.util.ArrayList<>(stack.snapshot());
        if (depth >= 0) {
            Iota fish = values.remove(values.size() - 1 - depth);
            values.add(fish);
        } else {
            Iota lure = values.remove(values.size() - 1);
            values.add(values.size() + depth, lure);
        }
        stack.restore(values);
    });
    /** Copy a value at signed depth without removing the original. */
    public static final ResourceLocation FISHERMAN_COPY_ID =
        new ResourceLocation(HexAPI.MOD_ID, "fisherman/copy");
    public static final HexPattern FISHERMAN_COPY_PATTERN =
        pattern(HexDir.EAST, "aada");
    public static final HexAction FISHERMAN_COPY = register(
        FISHERMAN_COPY_ID, FISHERMAN_COPY_PATTERN, stack -> {
            DoubleIota depthIota = stack.pop(DoubleIota.class);
            int maxDepth = stack.size() - 1;
            int depth = requireSignedInteger(depthIota, maxDepth);
            java.util.List<Iota> values = stack.snapshot();
            if (depth >= 0) {
                stack.push(values.get(values.size() - 1 - depth));
            } else {
                Iota lure = values.get(values.size() - 1);
                java.util.ArrayList<Iota> reordered = new java.util.ArrayList<>(values);
                // Match the 1.20.1 implementation: depth -1 inserts directly
                // below the lure, while the minimum depth inserts at index 0.
                reordered.add(reordered.size() - 1 + depth, lure);
                stack.restore(reordered);
            }
        });

   /** Execute a code list once for every value in a data list. */
    /**
     * Reorder the top N stack values using a factorial-number-system
     * (Lehmer-code) index. The code is consumed from the top of the stack;
     * values below the selected window are left untouched.
     */
    public static final ResourceLocation SWIZZLE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "swizzle");
    public static final HexPattern SWIZZLE_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qaawdde");
    public static final HexAction SWIZZLE = register(SWIZZLE_ID, SWIZZLE_PATTERN, stack -> {
        java.util.List<Iota> before = stack.snapshot();
        try {
            DoubleIota codeValue = stack.pop(DoubleIota.class);
            long code = requireNonNegativeLong(codeValue);
            java.util.ArrayList<Iota> values = new java.util.ArrayList<>(stack.snapshot());
            int width = swizzleWidth(codeValue);
            if (width > values.size()) {
                // The code itself counts as an argument in the modern
                // operation, so report the full required and available stack
                // sizes rather than a legacy swizzle-specific error.
                throw Mishap.notEnoughArguments(width + 1, values.size() + 1);
            }
            int start = values.size() - width;
            java.util.ArrayList<Iota> selected = new java.util.ArrayList<>(
                values.subList(start, values.size()));
            java.util.ArrayList<Iota> reordered = decodeLehmer(selected, code);
            values.subList(start, values.size()).clear();
            values.addAll(reordered);
            stack.restore(values);
        } catch (CastingException exception) {
            stack.restore(before);
            throw exception;
        } catch (RuntimeException exception) {
            stack.restore(before);
            throw exception;
        }
    });

    /** Remove duplicate Iotas while preserving their first-occurrence order. */
    public static final ResourceLocation UNIQUE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "unique");
    public static final HexPattern UNIQUE_PATTERN =
        pattern(HexDir.NORTH_EAST, "aweaqa");
    public static final HexAction UNIQUE = register(UNIQUE_ID, UNIQUE_PATTERN,
        new OperationAction(1, arguments -> {
            ListIota list = (ListIota) arguments.get(0);
            java.util.ArrayList<Iota> unique = new java.util.ArrayList<>();
            for (Iota value : list.getItems()) {
                if (!containsTolerant(unique, value)) {
                    unique.add(value);
                }
            }
            return new ListIota(unique);
        }));
    /** Execute a code list once for every value in a data list. */
    public static final ResourceLocation FOR_EACH_ID =
        new ResourceLocation(HexAPI.MOD_ID, "for_each");
    public static final HexPattern FOR_EACH_PATTERN =
        pattern(HexDir.NORTH_EAST, "dadad");
    public static final HexAction FOR_EACH = register(FOR_EACH_ID, FOR_EACH_PATTERN,
        new at.petra_k.hexcasting.common.casting.ForEachAction());

    /** Mark the next Iota as literal instead of executing it. */
    public static final ResourceLocation ESCAPE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "escape");
    public static final HexPattern ESCAPE_PATTERN =
        pattern(HexDir.WEST, "qqqaw");
    public static final HexAction ESCAPE = register(ESCAPE_ID, ESCAPE_PATTERN,
        new at.petra_k.hexcasting.common.casting.ParenControlAction(
            at.petra_k.hexcasting.common.casting.ParenControlAction.Kind.ESCAPE));

    /** Runtime escape: make the next evaluated Iota a literal value. */
    public static final ResourceLocation RUNTIME_ESCAPE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "runtime_escape");
    public static final HexPattern RUNTIME_ESCAPE_PATTERN =
        pattern(HexDir.SOUTH_EAST, "wdeee");
    public static final HexAction RUNTIME_ESCAPE = register(
        RUNTIME_ESCAPE_ID, RUNTIME_ESCAPE_PATTERN,
        new at.petra_k.hexcasting.common.casting.ParenControlAction(
            at.petra_k.hexcasting.common.casting.ParenControlAction.Kind.RUNTIME_ESCAPE));

    /** Begin capturing executable Iotas into a list. */
    public static final ResourceLocation OPEN_PAREN_ID =
        new ResourceLocation(HexAPI.MOD_ID, "open_paren");
    public static final HexPattern OPEN_PAREN_PATTERN =
        pattern(HexDir.WEST, "qqq");
    public static final HexAction OPEN_PAREN = register(OPEN_PAREN_ID, OPEN_PAREN_PATTERN,
        new at.petra_k.hexcasting.common.casting.ParenControlAction(
            at.petra_k.hexcasting.common.casting.ParenControlAction.Kind.OPEN));

    /** Finish a parenthesized list and place it on the enclosing context. */
    public static final ResourceLocation CLOSE_PAREN_ID =
        new ResourceLocation(HexAPI.MOD_ID, "close_paren");
    public static final HexPattern CLOSE_PAREN_PATTERN =
        pattern(HexDir.EAST, "eee");
    public static final HexAction CLOSE_PAREN = register(CLOSE_PAREN_ID, CLOSE_PAREN_PATTERN,
        new at.petra_k.hexcasting.common.casting.ParenControlAction(
            at.petra_k.hexcasting.common.casting.ParenControlAction.Kind.CLOSE));

    /** Open N nested parenthesis capture frames using the stack count. */
    public static final ResourceLocation OPEN_N_PARENS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "open_n_parens");
    public static final HexPattern OPEN_N_PARENS_PATTERN =
        pattern(HexDir.WEST, "qdaqadq");
    public static final HexAction OPEN_N_PARENS = register(
        OPEN_N_PARENS_ID, OPEN_N_PARENS_PATTERN,
        new at.petra_k.hexcasting.common.casting.ParenControlAction(
            at.petra_k.hexcasting.common.casting.ParenControlAction.Kind.OPEN_N));

    /** Close every currently open parenthesis frame. */
    public static final ResourceLocation CLOSE_ALL_PARENS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "close_all_parens");
    public static final HexPattern CLOSE_ALL_PARENS_PATTERN =
        pattern(HexDir.EAST, "eadedae");
    public static final HexAction CLOSE_ALL_PARENS = register(
        CLOSE_ALL_PARENS_ID, CLOSE_ALL_PARENS_PATTERN,
        new at.petra_k.hexcasting.common.casting.ParenControlAction(
            at.petra_k.hexcasting.common.casting.ParenControlAction.Kind.CLOSE_ALL));

    /** Move one stack value into the current parenthesized code list. */
    public static final ResourceLocation READ_INTO_PARENS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "read_into_parens");
    public static final HexPattern READ_INTO_PARENS_PATTERN =
        pattern(HexDir.EAST, "aqqqqqwded");
    public static final HexAction READ_INTO_PARENS = register(
        READ_INTO_PARENS_ID, READ_INTO_PARENS_PATTERN,
        new at.petra_k.hexcasting.common.casting.ParenControlAction(
            at.petra_k.hexcasting.common.casting.ParenControlAction.Kind.READ_INTO));

    /** Undo the latest captured value while building a parenthesized list. */
    public static final ResourceLocation UNDO_ID =
        new ResourceLocation(HexAPI.MOD_ID, "undo");
    public static final HexPattern UNDO_PATTERN =
        pattern(HexDir.EAST, "eeedw");
    public static final HexAction UNDO = register(
        UNDO_ID, UNDO_PATTERN,
        new at.petra_k.hexcasting.common.casting.ParenControlAction(
            at.petra_k.hexcasting.common.casting.ParenControlAction.Kind.UNDO));

    /** Halt the active cast and discard remaining continuation frames. */
    public static final ResourceLocation HALT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "halt");
    public static final HexPattern HALT_PATTERN =
        pattern(HexDir.SOUTH_WEST, "aqdee");
    public static final HexAction HALT = register(HALT_ID, HALT_PATTERN,
        new at.petra_k.hexcasting.common.casting.HaltAction());

    /** Evaluate a list of executable Iotas in the active VM. */
    public static final ResourceLocation EVAL_ID =
        new ResourceLocation(HexAPI.MOD_ID, "eval");
    public static final HexPattern EVAL_PATTERN =
        pattern(HexDir.SOUTH_EAST, "deaqq");
    public static final HexAction EVAL = register(EVAL_ID, EVAL_PATTERN,
        new at.petra_k.hexcasting.common.casting.EvalAction());
    /** Evaluate a code list with an isolated, breakable continuation boundary. */
    public static final ResourceLocation EVAL_CC_ID =
        new ResourceLocation(HexAPI.MOD_ID, "eval/cc");
    public static final HexPattern EVAL_CC_PATTERN =
        pattern(HexDir.NORTH_WEST, "qwaqde");
    public static final HexAction EVAL_CC = register(EVAL_CC_ID, EVAL_CC_PATTERN,
        new at.petra_k.hexcasting.common.casting.EvalBreakableAction());

    /** Transcendental numeric operators migrated from the 1.20.1 action table. */
    public static final ResourceLocation SIN_ID =
        new ResourceLocation(HexAPI.MOD_ID, "sin");
    public static final HexPattern SIN_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqaa");
    public static final HexAction SIN = register(SIN_ID,
        SIN_PATTERN, new OperationAction(1, HexArithmetics::sine));

    public static final ResourceLocation COS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "cos");
    public static final HexPattern COS_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqad");
    public static final HexAction COS = register(COS_ID,
        COS_PATTERN, new OperationAction(1, HexArithmetics::cosine));

    public static final ResourceLocation TAN_ID =
        new ResourceLocation(HexAPI.MOD_ID, "tan");
    public static final HexPattern TAN_PATTERN =
        pattern(HexDir.SOUTH_WEST, "wqqqqqadq");
    public static final HexAction TAN = register(TAN_ID,
        TAN_PATTERN, new OperationAction(1, HexArithmetics::tangent));

    public static final ResourceLocation ARCSIN_ID =
        new ResourceLocation(HexAPI.MOD_ID, "arcsin");
    public static final HexPattern ARCSIN_PATTERN =
        pattern(HexDir.SOUTH_EAST, "ddeeeee");
    public static final HexAction ARCSIN = register(ARCSIN_ID,
        ARCSIN_PATTERN, new OperationAction(1, HexArithmetics::arcsine));

    public static final ResourceLocation ARCCOS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "arccos");
    public static final HexPattern ARCCOS_PATTERN =
        pattern(HexDir.NORTH_EAST, "adeeeee");
    public static final HexAction ARCCOS = register(ARCCOS_ID,
        ARCCOS_PATTERN, new OperationAction(1, HexArithmetics::arccosine));

    public static final ResourceLocation ARCTAN_ID =
        new ResourceLocation(HexAPI.MOD_ID, "arctan");
    public static final HexPattern ARCTAN_PATTERN =
        pattern(HexDir.NORTH_EAST, "eadeeeeew");
    public static final HexAction ARCTAN = register(ARCTAN_ID,
        ARCTAN_PATTERN, new OperationAction(1, HexArithmetics::arctangent));

    public static final ResourceLocation ARCTAN2_ID =
        new ResourceLocation(HexAPI.MOD_ID, "arctan2");
    public static final HexPattern ARCTAN2_PATTERN =
        pattern(HexDir.WEST, "deadeeeeewd");
    public static final HexAction ARCTAN2 = register(ARCTAN2_ID,
        ARCTAN2_PATTERN, new OperationAction(2, HexArithmetics::arctangent2));

    public static final ResourceLocation LOG_ID =
        new ResourceLocation(HexAPI.MOD_ID, "logarithm");
    public static final HexPattern LOG_PATTERN =
        pattern(HexDir.NORTH_WEST, "eqaqe");
    public static final HexAction LOG = register(LOG_ID,
        LOG_PATTERN, new OperationAction(2, HexArithmetics::logarithm));

    /** Symmetric difference for two lists. */
    public static final ResourceLocation XOR_ID =
        new ResourceLocation(HexAPI.MOD_ID, "xor");
    public static final HexPattern XOR_PATTERN =
        pattern(HexDir.NORTH_WEST, "dwa");
    public static final HexAction XOR = register(XOR_ID, XOR_PATTERN,
        new OperationAction(2, at.petra_k.hexcasting.common.casting.IotaArithmetics::xor));

    /** Prefix an Iota to a list. The list is the lower stack argument. */
    public static final ResourceLocation CONSTRUCT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "construct");
    public static final HexPattern CONSTRUCT_PATTERN =
        pattern(HexDir.SOUTH_EAST, "ddewedd");
    public static final HexAction CONSTRUCT = register(CONSTRUCT_ID, CONSTRUCT_PATTERN, stack -> {
        Iota value = stack.pop();
        ListIota list = stack.pop(ListIota.class, 1);
        java.util.ArrayList<Iota> items = new java.util.ArrayList<>();
        items.add(value);
        items.addAll(list.getItems());
        stack.push(new ListIota(items));
    });

    /** Remove the first Iota from a non-empty list, returning tail then head. */
    public static final ResourceLocation DECONSTRUCT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "deconstruct");
    public static final HexPattern DECONSTRUCT_PATTERN =
        pattern(HexDir.SOUTH_WEST, "aaqwqaa");
    public static final HexAction DECONSTRUCT = register(
        DECONSTRUCT_ID, DECONSTRUCT_PATTERN, stack -> {
        ListIota list = stack.pop(ListIota.class);
        if (list.getItems().isEmpty()) {
            stack.push(list);
            stack.push(new NullIota());
            return;
        }
        java.util.List<Iota> items = list.getItems();
        stack.push(new ListIota(new java.util.ArrayList<>(items.subList(1, items.size()))));
        stack.push(items.get(0));
    });
    private static long requireNonNegativeLong(DoubleIota value) throws CastingException {
        double raw = value.getValue();
        long rounded = Math.round(raw);
        if (Double.isNaN(raw) || Double.isInfinite(raw)
            || Math.abs(raw - rounded) > DoubleIota.TOLERANCE
            || rounded < 0L || raw > 9.007199254740991E15D) {
            throw Mishap.invalidIota(value, 0, "int.positive");
        }
        return rounded;
    }

    /** Return the number of factorial strides required by the code. */
    private static int swizzleWidth(DoubleIota codeValue) throws CastingException {
        long code = Math.round(codeValue.getValue());
        long factorial = 1L;
        long multiplier = 1L;
        int width = 0;
        while (factorial <= code) {
            width++;
            if (width >= 20 || factorial > Long.MAX_VALUE / multiplier) {
                throw Mishap.invalidIota(codeValue, 0, "int.positive");
            }
            factorial *= multiplier;
            multiplier++;
        }
        return width;
    }

    /** Decode a Lehmer code into a permutation of the selected values. */
    private static java.util.ArrayList<Iota> decodeLehmer(
        java.util.List<Iota> selected, long code) {
        java.util.ArrayList<Iota> remaining = new java.util.ArrayList<>(selected);
        java.util.ArrayList<Iota> reordered = new java.util.ArrayList<>(selected.size());
        long factorial = 1L;
        for (int i = 2; i < selected.size(); i++) {
            factorial *= i;
        }
        for (int radix = selected.size(); radix > 0; radix--) {
            int index = (int) ((code / factorial) % radix);
            reordered.add(remaining.remove(index));
            if (radix > 1) {
                factorial /= (radix - 1L);
            }
        }
        return reordered;
    }

    /** Raycast from an origin along a direction, returning a block position or Null. */
    /** Break the block at a vector position and drop its contents. */
    /** Ignite an air block at a vector position. */
    public static final ResourceLocation IGNITE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "ignite");
    public static final HexPattern IGNITE_PATTERN =
        pattern(HexDir.SOUTH_EAST, "aaqawawa");
    public static final HexAction IGNITE = register(
        IGNITE_ID, IGNITE_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
            throw Mishap.invalidContext("hexcasting.error.ignite_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                if (player == null) {
                    throw Mishap.invalidContext("hexcasting.error.ignite_context");
                }
                Iota target = stack.pop();
                if (target instanceof EntityIota) {
                    net.minecraft.entity.Entity entity = resolveEntity(
                        (EntityIota) target, vm);
                    requireEntityInRange(vm, player, entity,
                        "hexcasting.error.ignite_range");
                    vm.consumeMedia(MediaConstants.DUST_UNIT);
                    if (!player.world.isRemote) {
                        final int fireBefore = entity.writeToNBT(
                            new net.minecraft.nbt.NBTTagCompound()).getShort("Fire");
                        vm.addRollbackAction(() -> restoreFire(entity, fireBefore));
                        entity.setFire(8);
                    }
                    return;
                }
                if (!(target instanceof Vec3Iota)) {
                    throw Mishap.invalidIota(target, 0, "entity_or_vector");
                }
                net.minecraft.util.math.Vec3d position =
                    ((Vec3Iota) target).getValue();
                requireFiniteWorldVector(vm, player, position,
                    "hexcasting.error.ignite_range");
                net.minecraft.util.math.BlockPos blockPos = new net.minecraft.util.math.BlockPos(
                    (int) Math.floor(position.x), (int) Math.floor(position.y),
                    (int) Math.floor(position.z));
                requireVecInRange(vm, player, new net.minecraft.util.math.Vec3d(
                    blockPos.getX() + 0.5D, blockPos.getY() + 0.5D,
                    blockPos.getZ() + 0.5D), "hexcasting.error.ignite_range");
                requireEditPermission(vm, player, blockPos,
                    "hexcasting.error.ignite_forbidden");
                vm.consumeMedia(MediaConstants.DUST_UNIT);
                if (!player.world.isRemote) {
                    final BlockSnapshot targetBefore = BlockSnapshot.capture(
                        player.world, blockPos);
                    vm.addRollbackAction(targetBefore::restore);
                    if (!tryIgnitionItem(player, blockPos,
                        net.minecraft.init.Items.FIRE_CHARGE)) {
                        tryIgnitionItem(player, blockPos,
                            net.minecraft.init.Items.FLINT_AND_STEEL);
                    }
                }
            }
        });

    /** Extinguish fire and other lit blocks around a vector position. */
    public static final ResourceLocation EXTINGUISH_ID =
        new ResourceLocation(HexAPI.MOD_ID, "extinguish");
    public static final HexPattern EXTINGUISH_PATTERN =
        pattern(HexDir.SOUTH_WEST, "ddedwdwd");
    public static final HexAction EXTINGUISH = register(
        EXTINGUISH_ID, EXTINGUISH_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
            throw Mishap.invalidContext("hexcasting.error.extinguish_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                if (player == null) {
                    throw Mishap.invalidContext("hexcasting.error.extinguish_context");
                }
                Vec3Iota positionIota = stack.pop(Vec3Iota.class);
                net.minecraft.util.math.Vec3d position = positionIota.getValue();
                requireFiniteWorldVector(vm, player, position,
                    "hexcasting.error.extinguish_range");
                net.minecraft.util.math.BlockPos blockPos = new net.minecraft.util.math.BlockPos(
                    (int) Math.floor(position.x), (int) Math.floor(position.y),
                    (int) Math.floor(position.z));
                requireVecInRange(vm, player, new net.minecraft.util.math.Vec3d(
                    blockPos.getX() + 0.5D, blockPos.getY() + 0.5D,
                    blockPos.getZ() + 0.5D), "hexcasting.error.extinguish_range");
                requireEditPermission(vm, player, blockPos,
                    "hexcasting.error.extinguish_forbidden");
                vm.consumeMedia(MediaConstants.DUST_UNIT * 6L);
                if (player.world.isRemote) {
                    return;
                }
                final java.util.List<BlockSnapshot> changedBlocks =
                    new java.util.ArrayList<>();
                vm.addRollbackAction(() -> restoreBlockSnapshots(changedBlocks));
                java.util.ArrayDeque<net.minecraft.util.math.BlockPos> todo =
                    new java.util.ArrayDeque<>();
                java.util.HashSet<net.minecraft.util.math.BlockPos> seen =
                    new java.util.HashSet<>();
                todo.add(blockPos);
                int successes = 0;
                while (!todo.isEmpty() && successes <= 1024) {
                    net.minecraft.util.math.BlockPos current = todo.removeFirst();
                    if (!seen.add(current)
                        || blockPos.distanceSq(current) >= 100.0D
                        || !hasEditPermission(vm, player, current)) {
                        continue;
                    }
                    net.minecraft.block.state.IBlockState state =
                        player.world.getBlockState(current);
                    // The search is a flood fill over editable positions, not
                    // over extinguished blocks.  A non-breakable or already
                    // unlit block must not stop the search from reaching fire
                    // on the other side of it.
                    if (canBreakBlock(player, current, state)) {
                        BlockSnapshot before = BlockSnapshot.capture(
                            player.world, current);
                        if (extinguishBlock(player.world, current)) {
                            changedBlocks.add(before);
                            player.world.spawnParticle(
                                net.minecraft.util.EnumParticleTypes.SMOKE_NORMAL,
                                current.getX() + 0.5D, current.getY() + 0.5D,
                                current.getZ() + 0.5D, 0.0D, 0.05D, 0.0D);
                            successes++;
                        }
                    }
                    // The upstream action continues the flood from every
                    // editable position, even when that position was not
                    // itself lit. This lets the search pass through empty
                    // blocks and find fire farther inside the area.
                    for (net.minecraft.util.EnumFacing facing
                        : net.minecraft.util.EnumFacing.values()) {
                        todo.addLast(current.offset(facing));
                    }
                }
                if (successes > 0) {
                    player.world.playSound(null, blockPos,
                        net.minecraft.init.SoundEvents.BLOCK_FIRE_EXTINGUISH,
                        net.minecraft.util.SoundCategory.BLOCKS, 1.0F, 0.95F);
                }
            }
        });

    /** Add a motion vector to an entity's current velocity. */
    public static final ResourceLocation ADD_MOTION_ID =
        new ResourceLocation(HexAPI.MOD_ID, "add_motion");
    public static final HexPattern ADD_MOTION_PATTERN =
        pattern(HexDir.SOUTH_WEST, "awqqqwaqw");
    public static final HexAction ADD_MOTION = register(
        ADD_MOTION_ID, ADD_MOTION_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.add_motion_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.add_motion_context");
                }
                Iota motionValue = stack.pop();
                Iota entityValue = stack.pop();
                if (!(motionValue instanceof Vec3Iota)) {
                    throw Mishap.invalidIota(motionValue, 0, "vector");
                }
                if (!(entityValue instanceof EntityIota)) {
                    throw Mishap.invalidIota(entityValue, 1, "entity");
                }
                Vec3Iota motionIota = (Vec3Iota) motionValue;
                EntityIota entityIota = (EntityIota) entityValue;
                net.minecraft.entity.Entity entity = resolveEntity(entityIota, vm);
                requireEntityInRange(vm, vm.getPlayer(), entity,
                    "hexcasting.error.add_motion_range");
                net.minecraft.util.math.Vec3d motion = motionIota.getValue();
                double motionLengthSquared = motion.x * motion.x
                    + motion.y * motion.y + motion.z * motion.z;
                if (Double.isNaN(motionLengthSquared)
                    || Double.isInfinite(motionLengthSquared)) {
                    throw Mishap.invalidIota(motionValue, 0, "vector");
                }
                double motionCost = motionLengthSquared
                    + (vm.checkAndMarkGivenMotion(entity) ? 1.0D : 0.0D);
                long rawCost = motionCost >= Long.MAX_VALUE / (double) MediaConstants.DUST_UNIT
                    ? Long.MAX_VALUE : (long) (motionCost * MediaConstants.DUST_UNIT);
                vm.consumeMedia(rawCost);
                final MotionSnapshot motionBefore = MotionSnapshot.capture(entity);
                vm.addRollbackAction(motionBefore::restore);
                if (motionLengthSquared > 8192.0D * 8192.0D) {
                    motion = motion.scale(8192.0D / Math.sqrt(motionLengthSquared));
                }
                entity.motionX += motion.x;
                entity.motionY += motion.y;
                entity.motionZ += motion.z;
                entity.velocityChanged = true;
            }
        });

    /** Play a note at a vector position using an instrument and note number. */
    public static final ResourceLocation BEEP_ID =
        new ResourceLocation(HexAPI.MOD_ID, "beep");
    public static final HexPattern BEEP_PATTERN =
        pattern(HexDir.WEST, "adaa");
    public static final HexAction BEEP = register(
        BEEP_ID, BEEP_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.beep_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                if (player == null) {
                    throw Mishap.invalidContext("hexcasting.error.beep_context");
                }
                Iota noteValue = stack.pop();
                Iota instrumentValue = stack.pop();
                Iota positionValue = stack.pop();
                if (!(noteValue instanceof DoubleIota)) {
                    throw Mishap.invalidIota(noteValue, 0, "int.positive.less.equal", 24);
                }
                if (!(instrumentValue instanceof DoubleIota)) {
                    throw Mishap.invalidIota(instrumentValue, 1, "int.positive.less", 10);
                }
                if (!(positionValue instanceof Vec3Iota)) {
                    throw Mishap.invalidIota(positionValue, 2, "vector");
                }
                DoubleIota noteIota = (DoubleIota) noteValue;
                DoubleIota instrumentIota = (DoubleIota) instrumentValue;
                Vec3Iota positionIota = (Vec3Iota) positionValue;
                double rawNote = noteIota.getValue();
                double rawInstrument = instrumentIota.getValue();
                long roundedNote = Math.round(rawNote);
                long roundedInstrument = Math.round(rawInstrument);
                if (Double.isNaN(rawNote) || Double.isInfinite(rawNote)
                    || Math.abs(rawNote - roundedNote) > DoubleIota.TOLERANCE
                    || roundedNote < 0L || roundedNote > 24L) {
                    throw Mishap.invalidIota(noteIota, 0,
                        "int.positive.less.equal", 24);
                }
                if (Double.isNaN(rawInstrument) || Double.isInfinite(rawInstrument)
                    || Math.abs(rawInstrument - roundedInstrument) > DoubleIota.TOLERANCE
                    || roundedInstrument < 0L || roundedInstrument >= 10L) {
                    throw Mishap.invalidIota(instrumentIota, 1,
                        "int.positive.less", 10);
                }
                int note = (int) roundedNote;
                int instrument = (int) roundedInstrument;
                net.minecraft.util.math.Vec3d position = positionIota.getValue();
                requireVecInRange(vm, player, position, "hexcasting.error.beep_range");
                vm.consumeMedia(MediaConstants.DUST_UNIT / 10L);
                PaucalAPI.network().sendToAllAround(
                    new MsgBeepS2C(position.x, position.y, position.z, note, instrument),
                    new NetworkRegistry.TargetPoint(player.world.provider.getDimension(),
                        position.x, position.y, position.z, 128.0D));
            }
        });

    /** Summon rain in the current world. */
    public static final ResourceLocation SUMMON_RAIN_ID =
        new ResourceLocation(HexAPI.MOD_ID, "summon_rain");
    public static final HexPattern SUMMON_RAIN_PATTERN =
        pattern(HexDir.WEST, "wwweeewwweewdawdwad");
    public static final HexAction SUMMON_RAIN = register(
        SUMMON_RAIN_ID, SUMMON_RAIN_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.weather_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                if (player == null) {
                    throw Mishap.invalidContext("hexcasting.error.weather_context");
                }
                vm.consumeMedia(MediaConstants.CRYSTAL_UNIT);
                net.minecraft.world.storage.WorldInfo info = player.world.getWorldInfo();
                final WeatherSnapshot weatherBefore = WeatherSnapshot.capture(info);
                vm.addRollbackAction(weatherBefore::restore);
                if (!info.isRaining()) {
                    int rainTime = (30 + player.world.rand.nextInt(60)) * 20 * 60;
                    info.setCleanWeatherTime(0);
                    info.setRaining(true);
                    info.setRainTime(rainTime);
                    info.setThundering(player.world.rand.nextDouble() < 0.05D);
                    info.setThunderTime(rainTime);
                }
            }
        });

    /** Dispel rain in the current world. */
    public static final ResourceLocation DISPEL_RAIN_ID =
        new ResourceLocation(HexAPI.MOD_ID, "dispel_rain");
    public static final HexPattern DISPEL_RAIN_PATTERN =
        pattern(HexDir.EAST, "eeewwweeewwaqqddqdqd");
    public static final HexAction DISPEL_RAIN = register(
        DISPEL_RAIN_ID, DISPEL_RAIN_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.weather_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                if (player == null) {
                    throw Mishap.invalidContext("hexcasting.error.weather_context");
                }
                vm.consumeMedia(MediaConstants.SHARD_UNIT);
                net.minecraft.world.storage.WorldInfo info = player.world.getWorldInfo();
                final WeatherSnapshot weatherBefore = WeatherSnapshot.capture(info);
                vm.addRollbackAction(weatherBefore::restore);
                if (info.isRaining()) {
                    int clearTime = (60 + player.world.rand.nextInt(120)) * 20 * 60;
                    info.setCleanWeatherTime(clearTime);
                    info.setRaining(false);
                    info.setRainTime(0);
                    info.setThundering(false);
                    info.setThunderTime(0);
                }
            }
        });

    /** Create a non-flaming explosion at a vector position. */
    public static final ResourceLocation EXPLODE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "explode");
    public static final HexPattern EXPLODE_PATTERN =
        pattern(HexDir.EAST, "aawaawaa");
    public static final HexAction EXPLODE = register(
        EXPLODE_ID, EXPLODE_PATTERN, explosionAction(false));

    /** Create a flaming explosion at a vector position. */
    public static final ResourceLocation EXPLODE_FIRE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "explode/fire");
    public static final HexPattern EXPLODE_FIRE_PATTERN =
        pattern(HexDir.EAST, "ddwddwdd");
    public static final HexAction EXPLODE_FIRE = register(
        EXPLODE_FIRE_ID, EXPLODE_FIRE_PATTERN, explosionAction(true));

    private static HexAction explosionAction(final boolean fire) {
        return new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.explode_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                if (player == null) {
                    throw Mishap.invalidContext("hexcasting.error.explode_context");
                }
                Iota strengthValue = stack.pop();
                Iota positionValue = stack.pop();
                if (!(strengthValue instanceof DoubleIota)) {
                    throw Mishap.invalidIota(strengthValue, 0,
                        "double.positive.less.equal", 10);
                }
                if (!(positionValue instanceof Vec3Iota)) {
                    throw Mishap.invalidIota(positionValue, 1, "vector");
                }
                DoubleIota strengthIota = (DoubleIota) strengthValue;
                Vec3Iota positionIota = (Vec3Iota) positionValue;
                double strength = strengthIota.getValue();
                if (Double.isNaN(strength) || Double.isInfinite(strength)
                    || strength < 0.0D || strength > 10.0D) {
                    throw Mishap.invalidIota(strengthIota, 0,
                        "double.positive.less.equal", 10);
                }
                net.minecraft.util.math.Vec3d position = positionIota.getValue();
                requireVecInRange(vm, player, position,
                    "hexcasting.error.explode_range");
                position = avoidExplosionEyePosition(player, position);
                net.minecraft.util.math.BlockPos blockPos = new net.minecraft.util.math.BlockPos(
                    position.x, position.y, position.z);
                boolean canEdit = hasEditPermission(vm, player, blockPos);
                // Kotlin's Double.toLong in the upstream action truncates
                // toward zero; do not round a fractional explosion cost up.
                long mediaCost = (long) (MediaConstants.DUST_UNIT
                    * (3.0D * strength + (fire ? 1.0D : 0.125D)));
                vm.consumeMedia(mediaCost);
                // Modern Hex charges the spell before its rendered spell
                // checks edit permissions.  Preserve that no-op-on-forbidden
                // behavior while retaining the check in Mishap context.
                if (canEdit) {
                    player.world.newExplosion(player, position.x, position.y, position.z,
                        (float) strength, fire, true);
                }
            }
        };
    }

    public static final ResourceLocation BREAK_BLOCK_ID =
        new ResourceLocation(HexAPI.MOD_ID, "break_block");
    public static final HexPattern BREAK_BLOCK_PATTERN =
        pattern(HexDir.EAST, "qaqqqqq");
    public static final HexAction BREAK_BLOCK = register(
        BREAK_BLOCK_ID, BREAK_BLOCK_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.break_block_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                if (player == null) {
                    throw Mishap.invalidContext("hexcasting.error.break_block_context");
                }
                Vec3Iota positionIota = stack.pop(Vec3Iota.class);
                net.minecraft.util.math.Vec3d position = positionIota.getValue();
                requireFiniteWorldVector(vm, player, position,
                    "hexcasting.error.break_block_range");
                net.minecraft.util.math.BlockPos blockPos = new net.minecraft.util.math.BlockPos(
                    (int) Math.floor(position.x), (int) Math.floor(position.y),
                    (int) Math.floor(position.z));
                requireVecInRange(vm, player, new net.minecraft.util.math.Vec3d(
                    blockPos.getX() + 0.5D, blockPos.getY() + 0.5D,
                    blockPos.getZ() + 0.5D), "hexcasting.error.break_block_range");
                requireEditPermission(vm, player, blockPos,
                    "hexcasting.error.break_block_forbidden");
                net.minecraft.block.state.IBlockState state =
                    player.world.getBlockState(blockPos);
                boolean cheap = isCheapBreakable(state);
                vm.consumeMedia(cheap ? MediaConstants.DUST_UNIT / 100L
                    : MediaConstants.DUST_UNIT / 8L);
                if (!state.getBlock().isAir(state, player.world, blockPos)
                     && state.getBlock().getBlockHardness(state, player.world, blockPos) >= 0.0F
                     && isCorrectBreakTier(state)
                     // Forge mods may veto destruction through
                     // Block#canEntityDestroy.  The modern action checks the
                     // platform breaking hook after its tier/harvest checks;
                     // do the same before invoking destroyBlock so protected
                     // blocks are left untouched.
                     && canBreakBlock(player, blockPos, state)) {
                      final BlockSnapshot before = BlockSnapshot.capture(
                          player.world, blockPos);
                      final java.util.Set<java.util.UUID> existingEntities =
                          snapshotEntityIds(player.world);
                      if (player.world.destroyBlock(blockPos, true)) {
                          final java.util.List<net.minecraft.entity.item.EntityItem> drops =
                              findNewItemEntities(player.world, existingEntities);
                          vm.addRollbackAction(() -> {
                              for (net.minecraft.entity.item.EntityItem drop : drops) {
                                  if (drop != null && !drop.isDead) {
                                      drop.setDead();
                                  }
                              }
                              before.restore();
                          });
                      }
                 }
            }
        });

    public static final ResourceLocation RAYCAST_ID =
        new ResourceLocation(HexAPI.MOD_ID, "raycast");
    public static final HexPattern RAYCAST_PATTERN =
        pattern(HexDir.EAST, "wqaawdd");
    public static final HexAction RAYCAST = register(RAYCAST_ID, RAYCAST_PATTERN,
        new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.raycast_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.raycast_context");
                }
                Vec3Iota direction = stack.pop(Vec3Iota.class, 0);
                Vec3Iota origin = stack.pop(Vec3Iota.class, 1);
                net.minecraft.util.math.Vec3d start = origin.getValue();
                net.minecraft.util.math.Vec3d vector = direction.getValue();
                requireVecInRange(vm, vm.getPlayer(), start, "hexcasting.error.raycast_range");
                if (!isFiniteVector(vector)) {
                    throw Mishap.invalidIota(direction, 0, "vector");
                }
                vm.consumeMedia(MediaConstants.DUST_UNIT / 100L);
                net.minecraft.util.math.Vec3d end = raycastEnd(start, vector,
                    castingRange(vm.getPlayer()));
                net.minecraft.util.math.RayTraceResult hit = vm.getPlayer().world.rayTraceBlocks(
                    start, end, false, false, false);
                if (hit == null || hit.typeOfHit != net.minecraft.util.math.RayTraceResult.Type.BLOCK
                    || hit.getBlockPos() == null
                    || !isVecInRange(vm.getPlayer(), new net.minecraft.util.math.Vec3d(
                        hit.getBlockPos().getX() + 0.5D, hit.getBlockPos().getY() + 0.5D,
                        hit.getBlockPos().getZ() + 0.5D))) {
                    stack.push(new NullIota());
                } else {
                    net.minecraft.util.math.BlockPos pos = hit.getBlockPos();
                    stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(
                        pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)));
                }
            }
        });
    /** Return the hit block face normal as a vector, or Null when no block is hit. */
    public static final ResourceLocation RAYCAST_AXIS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "raycast/axis");
    public static final HexPattern RAYCAST_AXIS_PATTERN =
        pattern(HexDir.EAST, "weddwaa");
    public static final HexAction RAYCAST_AXIS = register(
        RAYCAST_AXIS_ID, RAYCAST_AXIS_PATTERN,
        new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.raycast_axis_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.raycast_axis_context");
                }
                Vec3Iota direction = stack.pop(Vec3Iota.class, 0);
                Vec3Iota origin = stack.pop(Vec3Iota.class, 1);
                net.minecraft.util.math.Vec3d start = origin.getValue();
                net.minecraft.util.math.Vec3d vector = direction.getValue();
                requireVecInRange(vm, vm.getPlayer(), start, "hexcasting.error.raycast_axis_range");
                if (!isFiniteVector(vector)) {
                    throw Mishap.invalidIota(direction, 0, "vector");
                }
                vm.consumeMedia(MediaConstants.DUST_UNIT / 100L);
                net.minecraft.util.math.Vec3d end = raycastEnd(start, vector,
                    castingRange(vm.getPlayer()));
                net.minecraft.util.math.RayTraceResult hit = vm.getPlayer().world.rayTraceBlocks(
                    start, end, false, false, false);
                if (hit == null || hit.typeOfHit != net.minecraft.util.math.RayTraceResult.Type.BLOCK
                    || hit.sideHit == null || hit.getBlockPos() == null
                    || !isVecInRange(vm.getPlayer(), new net.minecraft.util.math.Vec3d(
                        hit.getBlockPos().getX() + 0.5D, hit.getBlockPos().getY() + 0.5D,
                        hit.getBlockPos().getZ() + 0.5D))) {
                    stack.push(new NullIota());
                } else {
                    net.minecraft.util.EnumFacing face = hit.sideHit;
                    stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(
                        face.getFrontOffsetX(), face.getFrontOffsetY(), face.getFrontOffsetZ())));
                }
            }
        });
    /** Raycast from an origin along a direction, returning the nearest entity or Null. */
    public static final ResourceLocation RAYCAST_ENTITY_ID =
        new ResourceLocation(HexAPI.MOD_ID, "raycast/entity");
    public static final HexPattern RAYCAST_ENTITY_PATTERN =
        pattern(HexDir.EAST, "weaqa");
    public static final HexAction RAYCAST_ENTITY = register(
        RAYCAST_ENTITY_ID, RAYCAST_ENTITY_PATTERN,
        new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.raycast_entity_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.entity.player.EntityPlayer caster = vm.getPlayer();
                if (caster == null) {
                    throw Mishap.invalidContext("hexcasting.error.raycast_entity_context");
                }
                Vec3Iota direction = stack.pop(Vec3Iota.class, 0);
                Vec3Iota origin = stack.pop(Vec3Iota.class, 1);
                net.minecraft.util.math.Vec3d start = origin.getValue();
                net.minecraft.util.math.Vec3d vector = direction.getValue();
                requireVecInRange(vm, caster, start, "hexcasting.error.raycast_entity_range");
                double length = vector.lengthVector();
                if (!isFiniteVector(vector)
                    || Double.isNaN(length) || Double.isInfinite(length)) {
                    throw Mishap.invalidIota(direction, 0, "vector");
                }
                vm.consumeMedia(MediaConstants.DUST_UNIT / 100L);
                net.minecraft.util.math.Vec3d end = raycastEnd(start, vector,
                    castingRange(vm.getPlayer()));
                net.minecraft.util.math.AxisAlignedBB search = new net.minecraft.util.math.AxisAlignedBB(
                    Math.min(start.x, end.x), Math.min(start.y, end.y), Math.min(start.z, end.z),
                    Math.max(start.x, end.x), Math.max(start.y, end.y), Math.max(start.z, end.z))
                    .grow(1.0D);
                java.util.List<net.minecraft.entity.Entity> candidates =
                    caster.world.getEntitiesWithinAABBExcludingEntity(caster, search);
                net.minecraft.entity.Entity nearest = null;
                double nearestDistance = Double.MAX_VALUE;
                for (net.minecraft.entity.Entity candidate : candidates) {
                    // Match modern Hex's raycast: the ray chooses the nearest
                    // hit first, then the ambit check is applied to that hit.
                    // Filtering by isReasonablySelectable here would let a
                    // farther in-range entity win over the actual nearest hit.
                    // Item entities deliberately report canBeCollidedWith()
                    // as false in 1.12.2, so selection uses their pick box.
                    if (candidate == caster) {
                        continue;
                    }
                    net.minecraft.util.math.AxisAlignedBB box = candidate.getEntityBoundingBox();
                    if (box == null) {
                        continue;
                    }
                    float border = candidate.getCollisionBorderSize();
                    if (border > 0.0F) {
                        box = box.grow(border);
                    }
                    boolean containsStart = box.contains(start);
                    net.minecraft.util.math.RayTraceResult intercept = containsStart
                        ? null : box.calculateIntercept(start, end);
                    if (!containsStart && (intercept == null || intercept.hitVec == null)) {
                        continue;
                    }
                    // A passenger sharing the caster's root vehicle is only
                    // ignored when it is genuinely farther along the ray.
                    // If the ray starts inside its pick box, modern Hex still
                    // resolves that entity at distance zero.
                    if (candidate.getLowestRidingEntity() == caster.getLowestRidingEntity()
                        && !containsStart) {
                        continue;
                    }
                    double distance = containsStart ? 0.0D
                        : start.squareDistanceTo(intercept.hitVec);
                    if (distance < nearestDistance) {
                        nearestDistance = distance;
                        nearest = candidate;
                    }
                }
                stack.push(nearest == null || !isVecInRange(caster,
                    new net.minecraft.util.math.Vec3d(nearest.posX,
                        nearest.posY, nearest.posZ))
                    ? new NullIota() : new EntityIota(nearest));
            }
        });
    /** Select the nearest entity centered on a position Iota. */
    public static final ResourceLocation GET_ENTITY_ID =
        new ResourceLocation(HexAPI.MOD_ID, "get_entity");
    public static final HexPattern GET_ENTITY_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqdaqa");
    public static final HexAction GET_ENTITY = register(
        GET_ENTITY_ID, GET_ENTITY_PATTERN, entityAtAction(entity -> true));

    /** Select the nearest animal centered on a position Iota. */
    public static final ResourceLocation GET_ENTITY_ANIMAL_ID =
        new ResourceLocation(HexAPI.MOD_ID, "get_entity/animal");
    public static final HexPattern GET_ENTITY_ANIMAL_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqdaqaawa");
    public static final HexAction GET_ENTITY_ANIMAL = register(
        GET_ENTITY_ANIMAL_ID, GET_ENTITY_ANIMAL_PATTERN,
        entityAtAction(HexActions::isAnimalEntity));

    /** Select the nearest monster centered on a position Iota. */
    public static final ResourceLocation GET_ENTITY_MONSTER_ID =
        new ResourceLocation(HexAPI.MOD_ID, "get_entity/monster");
    public static final HexPattern GET_ENTITY_MONSTER_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqdaqaawq");
    public static final HexAction GET_ENTITY_MONSTER = register(
        GET_ENTITY_MONSTER_ID, GET_ENTITY_MONSTER_PATTERN,
        entityAtAction(entity -> entity instanceof net.minecraft.entity.monster.IMob));

    /** Select the nearest dropped item centered on a position Iota. */
    public static final ResourceLocation GET_ENTITY_ITEM_ID =
        new ResourceLocation(HexAPI.MOD_ID, "get_entity/item");
    public static final HexPattern GET_ENTITY_ITEM_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqdaqaaww");
    public static final HexAction GET_ENTITY_ITEM = register(
        GET_ENTITY_ITEM_ID, GET_ENTITY_ITEM_PATTERN,
        entityAtAction(entity -> entity instanceof net.minecraft.entity.item.EntityItem));

    /** Select the nearest player centered on a position Iota. */
    public static final ResourceLocation GET_ENTITY_PLAYER_ID =
        new ResourceLocation(HexAPI.MOD_ID, "get_entity/player");
    public static final HexPattern GET_ENTITY_PLAYER_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqdaqaawe");
    public static final HexAction GET_ENTITY_PLAYER = register(
        GET_ENTITY_PLAYER_ID, GET_ENTITY_PLAYER_PATTERN,
        entityAtAction(entity -> entity instanceof net.minecraft.entity.player.EntityPlayer));

    /** Select the nearest living entity centered on a position Iota. */
    public static final ResourceLocation GET_ENTITY_LIVING_ID =
        new ResourceLocation(HexAPI.MOD_ID, "get_entity/living");
    public static final HexPattern GET_ENTITY_LIVING_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqdaqaawd");
    public static final HexAction GET_ENTITY_LIVING = register(
        GET_ENTITY_LIVING_ID, GET_ENTITY_LIVING_PATTERN,
        entityAtAction(HexActions::isLivingEntity));

    private static HexAction entityAtAction(
        final java.util.function.Predicate<net.minecraft.entity.Entity> predicate) {
        return new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.get_entity_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                if (player == null) {
                    throw Mishap.invalidContext("hexcasting.error.get_entity_context");
                }
                Vec3Iota positionIota = stack.pop(Vec3Iota.class);
                net.minecraft.util.math.Vec3d position = positionIota.getValue();
                requireVecInRange(vm, player, position, "hexcasting.error.get_entity_range");
                net.minecraft.util.math.AxisAlignedBB area =
                    new net.minecraft.util.math.AxisAlignedBB(
                        position.x - 0.5D, position.y - 0.5D, position.z - 0.5D,
                        position.x + 0.5D, position.y + 0.5D, position.z + 0.5D);
                net.minecraft.entity.Entity nearest = null;
                double nearestDistance = Double.MAX_VALUE;
                for (net.minecraft.entity.Entity candidate : player.world.getEntitiesWithinAABB(
                    net.minecraft.entity.Entity.class, area)) {
                    if (!isReasonablySelectable(player, candidate)
                        || !predicate.test(candidate)) {
                        continue;
                    }
                    double dx = candidate.posX - position.x;
                    double dy = candidate.posY - position.y;
                    double dz = candidate.posZ - position.z;
                    double distance = dx * dx + dy * dy + dz * dz;
                    if (distance < nearestDistance) {
                        nearestDistance = distance;
                        nearest = candidate;
                    }
                }
                stack.push(nearest == null ? new NullIota() : new EntityIota(nearest));
            }
        };
    }

    /** Select all matching entities within a radius of a position Iota. */
    public static final ResourceLocation ZONE_ENTITY_ID =
        new ResourceLocation(HexAPI.MOD_ID, "zone_entity");
    public static final HexPattern ZONE_ENTITY_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqwded");
    public static final HexAction ZONE_ENTITY = register(
        ZONE_ENTITY_ID, ZONE_ENTITY_PATTERN, zoneEntitiesAction(entity -> true, false));

    public static final ResourceLocation ZONE_ENTITY_ANIMAL_ID =
        new ResourceLocation(HexAPI.MOD_ID, "zone_entity/animal");
    public static final HexPattern ZONE_ENTITY_ANIMAL_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqwdeddwa");
    public static final HexAction ZONE_ENTITY_ANIMAL = register(
        ZONE_ENTITY_ANIMAL_ID, ZONE_ENTITY_ANIMAL_PATTERN,
        zoneEntitiesAction(HexActions::isAnimalEntity, false));

    public static final ResourceLocation ZONE_ENTITY_NOT_ANIMAL_ID =
        new ResourceLocation(HexAPI.MOD_ID, "zone_entity/not_animal");
    public static final HexPattern ZONE_ENTITY_NOT_ANIMAL_PATTERN =
        pattern(HexDir.NORTH_EAST, "eeeeewaqaawa");
    public static final HexAction ZONE_ENTITY_NOT_ANIMAL = register(
        ZONE_ENTITY_NOT_ANIMAL_ID, ZONE_ENTITY_NOT_ANIMAL_PATTERN,
        zoneEntitiesAction(HexActions::isAnimalEntity, true));

    public static final ResourceLocation ZONE_ENTITY_MONSTER_ID =
        new ResourceLocation(HexAPI.MOD_ID, "zone_entity/monster");
    public static final HexPattern ZONE_ENTITY_MONSTER_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqwdeddwq");
    public static final HexAction ZONE_ENTITY_MONSTER = register(
        ZONE_ENTITY_MONSTER_ID, ZONE_ENTITY_MONSTER_PATTERN,
        zoneEntitiesAction(entity -> entity instanceof net.minecraft.entity.monster.IMob, false));

    public static final ResourceLocation ZONE_ENTITY_NOT_MONSTER_ID =
        new ResourceLocation(HexAPI.MOD_ID, "zone_entity/not_monster");
    public static final HexPattern ZONE_ENTITY_NOT_MONSTER_PATTERN =
        pattern(HexDir.NORTH_EAST, "eeeeewaqaawq");
    public static final HexAction ZONE_ENTITY_NOT_MONSTER = register(
        ZONE_ENTITY_NOT_MONSTER_ID, ZONE_ENTITY_NOT_MONSTER_PATTERN,
        zoneEntitiesAction(entity -> entity instanceof net.minecraft.entity.monster.IMob, true));

    public static final ResourceLocation ZONE_ENTITY_ITEM_ID =
        new ResourceLocation(HexAPI.MOD_ID, "zone_entity/item");
    public static final HexPattern ZONE_ENTITY_ITEM_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqwdeddww");
    public static final HexAction ZONE_ENTITY_ITEM = register(
        ZONE_ENTITY_ITEM_ID, ZONE_ENTITY_ITEM_PATTERN,
        zoneEntitiesAction(entity -> entity instanceof net.minecraft.entity.item.EntityItem, false));

    public static final ResourceLocation ZONE_ENTITY_NOT_ITEM_ID =
        new ResourceLocation(HexAPI.MOD_ID, "zone_entity/not_item");
    public static final HexPattern ZONE_ENTITY_NOT_ITEM_PATTERN =
        pattern(HexDir.NORTH_EAST, "eeeeewaqaaww");
    public static final HexAction ZONE_ENTITY_NOT_ITEM = register(
        ZONE_ENTITY_NOT_ITEM_ID, ZONE_ENTITY_NOT_ITEM_PATTERN,
        zoneEntitiesAction(entity -> entity instanceof net.minecraft.entity.item.EntityItem, true));

    public static final ResourceLocation ZONE_ENTITY_PLAYER_ID =
        new ResourceLocation(HexAPI.MOD_ID, "zone_entity/player");
    public static final HexPattern ZONE_ENTITY_PLAYER_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqwdeddwe");
    public static final HexAction ZONE_ENTITY_PLAYER = register(
        ZONE_ENTITY_PLAYER_ID, ZONE_ENTITY_PLAYER_PATTERN,
        zoneEntitiesAction(entity -> entity instanceof net.minecraft.entity.player.EntityPlayer, false));

    public static final ResourceLocation ZONE_ENTITY_NOT_PLAYER_ID =
        new ResourceLocation(HexAPI.MOD_ID, "zone_entity/not_player");
    public static final HexPattern ZONE_ENTITY_NOT_PLAYER_PATTERN =
        pattern(HexDir.NORTH_EAST, "eeeeewaqaawe");
    public static final HexAction ZONE_ENTITY_NOT_PLAYER = register(
        ZONE_ENTITY_NOT_PLAYER_ID, ZONE_ENTITY_NOT_PLAYER_PATTERN,
        zoneEntitiesAction(entity -> entity instanceof net.minecraft.entity.player.EntityPlayer, true));

    public static final ResourceLocation ZONE_ENTITY_LIVING_ID =
        new ResourceLocation(HexAPI.MOD_ID, "zone_entity/living");
    public static final HexPattern ZONE_ENTITY_LIVING_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqwdeddwd");
    public static final HexAction ZONE_ENTITY_LIVING = register(
        ZONE_ENTITY_LIVING_ID, ZONE_ENTITY_LIVING_PATTERN,
        zoneEntitiesAction(HexActions::isLivingEntity, false));

    public static final ResourceLocation ZONE_ENTITY_NOT_LIVING_ID =
        new ResourceLocation(HexAPI.MOD_ID, "zone_entity/not_living");
    public static final HexPattern ZONE_ENTITY_NOT_LIVING_PATTERN =
        pattern(HexDir.NORTH_EAST, "eeeeewaqaawd");
    public static final HexAction ZONE_ENTITY_NOT_LIVING = register(
        ZONE_ENTITY_NOT_LIVING_ID, ZONE_ENTITY_NOT_LIVING_PATTERN,
        zoneEntitiesAction(HexActions::isLivingEntity, true));

    private static HexAction zoneEntitiesAction(
        final java.util.function.Predicate<net.minecraft.entity.Entity> predicate,
        final boolean invert) {
        return new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.zone_entity_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                if (player == null) {
                    throw Mishap.invalidContext("hexcasting.error.zone_entity_context");
                }
                Iota radiusValue = stack.pop();
                Iota positionValue = stack.pop();
                if (!(radiusValue instanceof DoubleIota)) {
                    throw Mishap.invalidIota(radiusValue, 0,
                        "double.positive");
                }
                if (!(positionValue instanceof Vec3Iota)) {
                    throw Mishap.invalidIota(positionValue, 1, "vector");
                }
                double radius = ((DoubleIota) radiusValue).getValue();
                if (Double.isNaN(radius) || Double.isInfinite(radius)
                    || radius < 0.0D) {
                    throw Mishap.invalidIota(radiusValue, 0,
                        "double.positive");
                }
                net.minecraft.util.math.Vec3d position =
                    ((Vec3Iota) positionValue).getValue();
                requireVecInRange(vm, player, position, "hexcasting.error.zone_entity_range");
                net.minecraft.util.math.AxisAlignedBB area = new net.minecraft.util.math.AxisAlignedBB(
                    position.x - radius, position.y - radius, position.z - radius,
                    position.x + radius, position.y + radius, position.z + radius);
                java.util.List<net.minecraft.entity.Entity> candidates =
                    player.world.getEntitiesWithinAABB(net.minecraft.entity.Entity.class, area);
                java.util.ArrayList<Iota> matches = new java.util.ArrayList<>();
                for (net.minecraft.entity.Entity candidate : candidates) {
                    if (!isReasonablySelectable(player, candidate)
                        || predicate.test(candidate) == invert) {
                        continue;
                    }
                    double dx = candidate.posX - position.x;
                    double dy = candidate.posY - position.y;
                    double dz = candidate.posZ - position.z;
                    if (dx * dx + dy * dy + dz * dz <= radius * radius) {
                        matches.add(new EntityIota(candidate));
                    }
                }
                java.util.Collections.sort(matches, (left, right) -> {
                    net.minecraft.entity.Entity leftEntity =
                        ((EntityIota) left).getEntity();
                    net.minecraft.entity.Entity rightEntity =
                        ((EntityIota) right).getEntity();
                    double leftDistance = leftEntity == null ? Double.MAX_VALUE
                        : leftEntity.getDistanceSq(position.x, position.y, position.z);
                    double rightDistance = rightEntity == null ? Double.MAX_VALUE
                        : rightEntity.getDistanceSq(position.x, position.y, position.z);
                    return Double.compare(leftDistance, rightDistance);
                });
                stack.push(new ListIota(matches));
            }
        };
    }

    /** Push the entity that initiated the current cast. */
    public static final ResourceLocation GET_CASTER_ID =
        new ResourceLocation(HexAPI.MOD_ID, "get_caster");
    public static final HexPattern GET_CASTER_PATTERN =
        pattern(HexDir.NORTH_EAST, "qaq");
    public static final HexAction GET_CASTER = register(GET_CASTER_ID, GET_CASTER_PATTERN,
        new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
throw Mishap.invalidContext("hexcasting.error.get_caster_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                if (player == null) {
throw Mishap.invalidContext("hexcasting.error.get_caster_context");
                }
                stack.push(new EntityIota(player));
            }
        });

    /** Return the height of an entity Iota in blocks. */
    public static final ResourceLocation ENTITY_HEIGHT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "get_entity_height");
    public static final HexPattern ENTITY_HEIGHT_PATTERN =
        pattern(HexDir.NORTH_EAST, "awq");
    public static final HexAction ENTITY_HEIGHT = register(
        ENTITY_HEIGHT_ID, ENTITY_HEIGHT_PATTERN,
        new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
throw Mishap.invalidContext("hexcasting.error.entity_height_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
            EntityIota entityIota = stack.pop(EntityIota.class);
            net.minecraft.entity.Entity entity = resolveEntity(entityIota, vm);
            requireEntityInRange(vm, vm.getPlayer(), entity,
                "hexcasting.error.entity_data_range");
            stack.push(new DoubleIota(entity.height));
            }
        });

    /** Return an entity's eye position as a vector Iota. */
    public static final ResourceLocation ENTITY_POS_EYE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "entity_pos/eye");
    public static final HexPattern ENTITY_POS_EYE_PATTERN =
        pattern(HexDir.EAST, "aa");
    public static final HexAction ENTITY_POS_EYE = register(
        ENTITY_POS_EYE_ID, ENTITY_POS_EYE_PATTERN,
        new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
throw Mishap.invalidContext("hexcasting.error.entity_pos_eye_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
            EntityIota entityIota = stack.pop(EntityIota.class);
            net.minecraft.entity.Entity entity = resolveEntity(entityIota, vm);
            requireEntityInRange(vm, vm.getPlayer(), entity,
                "hexcasting.error.entity_data_range");
            stack.push(new Vec3Iota(entity.getPositionEyes(1.0F)));
            }
        });

    /** Return an entity's feet position as a vector Iota. */
    public static final ResourceLocation ENTITY_POS_FOOT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "entity_pos/foot");
    public static final HexPattern ENTITY_POS_FOOT_PATTERN =
        pattern(HexDir.NORTH_EAST, "dd");
    public static final HexAction ENTITY_POS_FOOT = register(
        ENTITY_POS_FOOT_ID, ENTITY_POS_FOOT_PATTERN,
        new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
throw Mishap.invalidContext("hexcasting.error.entity_pos_foot_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
            EntityIota entityIota = stack.pop(EntityIota.class);
            net.minecraft.entity.Entity entity = resolveEntity(entityIota, vm);
            requireEntityInRange(vm, vm.getPlayer(), entity,
                "hexcasting.error.entity_data_range");
            stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(
                entity.posX, entity.posY, entity.posZ)));
            }
        });

    /** Return an entity's look direction as a vector Iota. */
    public static final ResourceLocation GET_ENTITY_LOOK_ID =
        new ResourceLocation(HexAPI.MOD_ID, "get_entity_look");
    public static final HexPattern GET_ENTITY_LOOK_PATTERN =
        pattern(HexDir.EAST, "wa");
    public static final HexAction GET_ENTITY_LOOK = register(
        GET_ENTITY_LOOK_ID, GET_ENTITY_LOOK_PATTERN,
        new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
throw Mishap.invalidContext("hexcasting.error.entity_look_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
            EntityIota entityIota = stack.pop(EntityIota.class);
            net.minecraft.entity.Entity entity = resolveEntity(entityIota, vm);
            requireEntityInRange(vm, vm.getPlayer(), entity,
                "hexcasting.error.entity_data_range");
            stack.push(new Vec3Iota(HexAPI.getEntityLookDirSpecial(entity)));
            }
        });

    /** Return an entity's velocity as a vector Iota. */
    public static final ResourceLocation GET_ENTITY_VELOCITY_ID =
        new ResourceLocation(HexAPI.MOD_ID, "get_entity_velocity");
    public static final HexPattern GET_ENTITY_VELOCITY_PATTERN =
        pattern(HexDir.EAST, "wq");
    public static final HexAction GET_ENTITY_VELOCITY = register(
        GET_ENTITY_VELOCITY_ID, GET_ENTITY_VELOCITY_PATTERN,
        new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
throw Mishap.invalidContext("hexcasting.error.entity_velocity_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
            EntityIota entityIota = stack.pop(EntityIota.class);
            net.minecraft.entity.Entity entity = resolveEntity(entityIota, vm);
            requireEntityInRange(vm, vm.getPlayer(), entity,
                "hexcasting.error.entity_data_range");
            stack.push(new Vec3Iota(HexAPI.getEntityVelocitySpecial(entity)));
            }
        });

    /** Compare two entity Iotas by entity type, matching the upstream action. */
    public static final ResourceLocation COMPARE_ENTITY_ID =
        new ResourceLocation(HexAPI.MOD_ID, "compare_entity");
    public static final HexPattern COMPARE_ENTITY_PATTERN =
        pattern(HexDir.NORTH_WEST, "aqaeqded");
    public static final HexAction COMPARE_ENTITY = register(
        COMPARE_ENTITY_ID, COMPARE_ENTITY_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.compare_entity_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.compare_entity_context");
                }
                EntityIota right = stack.pop(EntityIota.class, 0);
                EntityIota left = stack.pop(EntityIota.class, 1);
                net.minecraft.entity.Entity rightEntity = resolveEntity(right, vm);
                net.minecraft.entity.Entity leftEntity = resolveEntity(left, vm);
                requireEntityInRange(vm, vm.getPlayer(), rightEntity,
                    "hexcasting.error.compare_entity_range");
                requireEntityInRange(vm, vm.getPlayer(), leftEntity,
                    "hexcasting.error.compare_entity_range");
                stack.push(new BooleanIota(leftEntity.getClass() == rightEntity.getClass()));
            }
        });

    /** Recharge a media-bearing item in the caster's other hand from a dropped media stack. */
    public static final ResourceLocation RECHARGE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "recharge");
    public static final HexPattern RECHARGE_PATTERN =
        pattern(HexDir.NORTH_WEST, "qqqqqwaeaeaeaeaea");
    public static final HexAction RECHARGE = register(RECHARGE_ID, RECHARGE_PATTERN,
        new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.recharge_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.recharge_context");
                }

                EntityIota entityIota = stack.pop(EntityIota.class);
                net.minecraft.entity.Entity entity = resolveEntity(entityIota, vm);
                if (!(entity instanceof net.minecraft.entity.item.EntityItem)) {
                    throw Mishap.badEntity("hexcasting.error.recharge_entity")
                        .withTarget(entity);
                }
                net.minecraft.item.ItemStack offHand = vm.getHeldItemToOperateOn(
                    MediaInventoryHelper::canRechargeItem);
                at.petra_k.hexcasting.api.addldata.ADMediaHolder holder =
                    MediaInventoryHelper.findMediaHolder(offHand);
                if (offHand == null || offHand.isEmpty() || holder == null) {
                    throw Mishap.badOffhandItem("hexcasting.error.recharge_holder");
                }

                if (!holder.canRecharge()
                    || holder.insertMedia(-1L, true) <= 0L) {
                    throw Mishap.badOffhandItem("hexcasting.error.recharge_holder");
                }

                requireEntityInRange(vm, vm.getPlayer(), entity,
                    "hexcasting.error.recharge_range");
                net.minecraft.entity.item.EntityItem droppedEntity =
                    (net.minecraft.entity.item.EntityItem) entity;
                net.minecraft.item.ItemStack dropped = droppedEntity.getItem();
                if (dropped == null || dropped.isEmpty()
                    || !MediaInventoryHelper.isMediaItem(dropped)) {
                    throw Mishap.badItem("hexcasting.error.recharge_item", entity);
                }

                // Recharge itself has the fixed one-shard spell cost.  All
                // item/entity mutation happens after this validation so a
                // failed cast cannot leave a partially transferred source.
                vm.consumeMedia(MediaConstants.SHARD_UNIT);
                final MediaInventoryHelper.EntityItemSnapshot sourceBefore =
                    MediaInventoryHelper.snapshotEntity(droppedEntity);
                final net.minecraft.item.ItemStack holderBefore = offHand.copy();
                final long holderMediaBefore = holder.getMedia();
                vm.addRollbackAction(() -> {
                    sourceBefore.restore();
                    MediaInventoryHelper.restoreStack(offHand, holderBefore);
                    holder.setMedia(holderMediaBefore);
                });
                // The modern rendered spell does not fail when the receiver
                // is full. It extracts only up to the currently available
                // space; a discrete source may still be consumed as a whole
                // item when that space is smaller than its worth.
                long emptySpace = holder.insertMedia(-1L, true);
                if (emptySpace > 0L) {
                    long transferred = MediaInventoryHelper.extractMedia(
                        droppedEntity, emptySpace, false, false);
                    if (transferred > 0L) {
                        holder.insertMedia(transferred, false);
                    }
                }
            }
        });


    /** Read and write versioned Iotas through the off-hand item data holder. */
    public static final ResourceLocation READ_ID = new ResourceLocation(HexAPI.MOD_ID, "read");
    public static final HexPattern READ_PATTERN = pattern(HexDir.EAST, "aqqqqq");
    public static final HexAction READ = register(READ_ID, READ_PATTERN, new HexAction() {
        @Override
        public void execute(CastingStack stack) throws CastingException {
            throw Mishap.invalidContext("hexcasting.error.read_context");
        }

        @Override
        public void execute(CastingStack stack, CastingVM vm) throws CastingException {
            stack.push(readIota(dataHolder(vm, true)));
        }
    });

    public static final ResourceLocation WRITE_ID = new ResourceLocation(HexAPI.MOD_ID, "write");
    public static final HexPattern WRITE_PATTERN = pattern(HexDir.EAST, "deeeee");
    public static final HexAction WRITE = register(WRITE_ID, WRITE_PATTERN, new HexAction() {
        @Override
        public void execute(CastingStack stack) throws CastingException {
            throw Mishap.invalidContext("hexcasting.error.write_context");
        }

        @Override
        public void execute(CastingStack stack, CastingVM vm) throws CastingException {
            if (vm == null) {
                throw Mishap.invalidContext("hexcasting.error.write_context");
            }
            Iota value = stack.peek();
            net.minecraft.item.ItemStack target = vm.getHeldItemToOperateOn(
                candidate -> IotaDataHolder.canWrite(candidate, value));
            if (target == null || target.isEmpty()) {
                target = vm.getHeldItemToOperateOn(IotaDataHolder::isDataHolder);
            }
            if (target == null || target.isEmpty()) {
                throw Mishap.badOffhandItem(
                    "hexcasting.error.data_holder_missing");
            }
            if (!IotaDataHolder.canWrite(target, value)) {
                throw Mishap.badOffhandItem(
                    "hexcasting.error.data_holder_readonly", target)
                    .withDisplayArgs(value.display());
            }
            net.minecraft.entity.player.EntityPlayer otherName =
                Mishap.findOtherPlayer(value, vm == null ? null : vm.getPlayer());
            if (otherName != null) {
                throw Mishap.othersName(otherName);
            }
            final net.minecraft.item.ItemStack targetStack = target;
            final net.minecraft.item.ItemStack targetBefore = target.copy();
            vm.addRollbackAction(() ->
                MediaInventoryHelper.restoreStack(targetStack, targetBefore));
            IotaDataHolder.write(targetStack, value);
            stack.pop();
        }
    });

    public static final ResourceLocation READABLE_ID = new ResourceLocation(HexAPI.MOD_ID, "readable");
    public static final HexPattern READABLE_PATTERN = pattern(HexDir.EAST, "aqqqqqe");
    public static final HexAction READABLE = register(READABLE_ID, READABLE_PATTERN, new HexAction() {
        @Override
        public void execute(CastingStack stack) throws CastingException {
            throw Mishap.invalidContext("hexcasting.error.readable_context");
        }

        @Override
        public void execute(CastingStack stack, CastingVM vm) throws CastingException {
            if (vm == null) {
                throw Mishap.invalidContext("hexcasting.error.readable_context");
            }
            net.minecraft.item.ItemStack target = vm.getHeldItemToOperateOn(
                IotaDataHolder::isDataHolder);
            stack.push(new BooleanIota(target != null && IotaDataHolder.canRead(target)));
        }
    });

    public static final ResourceLocation WRITABLE_ID = new ResourceLocation(HexAPI.MOD_ID, "writable");
    public static final HexPattern WRITABLE_PATTERN = pattern(HexDir.EAST, "deeeeeq");
    public static final HexAction WRITABLE = register(WRITABLE_ID, WRITABLE_PATTERN, new HexAction() {
        @Override
        public void execute(CastingStack stack) throws CastingException {
            throw Mishap.invalidContext("hexcasting.error.writable_context");
        }

        @Override
        public void execute(CastingStack stack, CastingVM vm) throws CastingException {
            if (vm == null) {
                throw Mishap.invalidContext("hexcasting.error.writable_context");
            }
            net.minecraft.item.ItemStack target = vm.getHeldItemToOperateOn(
                IotaDataHolder::isDataHolder);
            stack.push(new BooleanIota(target != null && IotaDataHolder.canWrite(target)));
        }
    });

    public static final ResourceLocation READ_ENTITY_ID = new ResourceLocation(HexAPI.MOD_ID, "read/entity");
    public static final HexPattern READ_ENTITY_PATTERN = pattern(HexDir.EAST, "wawqwqwqwqwqw");
    public static final HexAction READ_ENTITY = register(
        READ_ENTITY_ID, READ_ENTITY_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.entity_data_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.entity_data_context");
                }
                stack.push(readIota(entityItem(stack.pop(), vm, 0)));
            }
        });

    public static final ResourceLocation WRITE_ENTITY_ID = new ResourceLocation(HexAPI.MOD_ID, "write/entity");
    public static final HexPattern WRITE_ENTITY_PATTERN = pattern(HexDir.EAST, "wdwewewewewew");
    public static final HexAction WRITE_ENTITY = register(
        WRITE_ENTITY_ID, WRITE_ENTITY_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.entity_data_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.entity_data_context");
                }
                Iota value = stack.pop();
                Iota entity = stack.pop();
                net.minecraft.item.ItemStack target = entityItem(entity, vm, 1);
                net.minecraft.entity.player.EntityPlayer otherName =
                    Mishap.findOtherPlayer(value, vm.getPlayer());
                if (otherName != null) {
                    throw Mishap.othersName(otherName);
                }
                final net.minecraft.item.ItemStack targetBefore = target.copy();
                vm.addRollbackAction(() ->
                    MediaInventoryHelper.restoreStack(target, targetBefore));
                IotaDataHolder.write(target, value);
            }
        });

    public static final ResourceLocation READABLE_ENTITY_ID = new ResourceLocation(HexAPI.MOD_ID, "readable/entity");
    public static final HexPattern READABLE_ENTITY_PATTERN = pattern(HexDir.EAST, "wawqwqwqwqwqwew");
    public static final HexAction READABLE_ENTITY = register(
        READABLE_ENTITY_ID, READABLE_ENTITY_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.entity_data_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.entity_data_context");
                }
                net.minecraft.item.ItemStack target = entityItemIfPresent(
                    stack.pop(), vm, 0, "entity");
                stack.push(new BooleanIota(
                    target != null && IotaDataHolder.canRead(target)));
            }
        });

    public static final ResourceLocation WRITABLE_ENTITY_ID = new ResourceLocation(HexAPI.MOD_ID, "writable/entity");
    public static final HexPattern WRITABLE_ENTITY_PATTERN = pattern(HexDir.EAST, "wdwewewewewewqw");
    public static final HexAction WRITABLE_ENTITY = register(
        WRITABLE_ENTITY_ID, WRITABLE_ENTITY_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.entity_data_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.entity_data_context");
                }
                net.minecraft.item.ItemStack target = entityItemIfPresent(
                    stack.pop(), vm, 0, "entity");
                stack.push(new BooleanIota(
                    target != null && IotaDataHolder.canWrite(target)));
            }
        });

    private static net.minecraft.item.ItemStack dataHolder(CastingVM vm, boolean readable)
        throws CastingException {
        if (vm == null) {
            throw Mishap.invalidContext("hexcasting.error.read_context");
        }
        net.minecraft.item.ItemStack stack = vm.getHeldItemToOperateOn(
            readable ? IotaDataHolder::canRead : IotaDataHolder::canWrite);
        if (stack == null || stack.isEmpty()) {
            stack = vm.getHeldItemToOperateOn(IotaDataHolder::isDataHolder);
        }
        if (stack == null || stack.isEmpty()) {
            throw Mishap.badOffhandItem("hexcasting.error.data_holder_missing");
        }
        return stack;
    }

    /**
     * Resolve the pigment that belongs to this cast. A colourized casting
     * item is the frozen source for that VM; the player's internal pigment is
     * the fallback used by uncoloured staffs and portable items.
     */
    private static int castingPigment(CastingVM vm) {
        return castingPigmentSource(vm).getColor();
    }

    private static HexPigmentSource castingPigmentSource(CastingVM vm) {
        net.minecraft.item.ItemStack heldStack = castingStack(vm);
        if (vm != null && vm.getPlayer() != null
            && ItemHexStaff.isStaff(heldStack)) {
            return HexPigmentSource.resolveStaff(vm.getPlayer(), heldStack,
                castingData(vm));
        }
        HexPigmentSource source = HexPigmentSource.fromStack(heldStack);
        if (source != null) {
            return source;
        }
        source = HexPigmentSource.fromData(castingData(vm));
        return source == null ? HexPigmentSource.defaultSource() : source;
    }

    /** Return the physical item that owns the current VM. */
    private static net.minecraft.item.ItemStack castingStack(CastingVM vm) {
        if (vm == null || vm.getPlayer() == null) {
            return null;
        }
        return vm.getPlayer().getHeldItem(vm.getCastingHand());
    }

    private static String castingPigmentVariant(CastingVM vm) {
        return castingPigmentSource(vm).getVariant();
    }

    private static UUID castingPigmentOwner(CastingVM vm) {
        return castingPigmentSource(vm).getOwner();
    }

    /** Resolve the persistent player pigment without losing old VM support. */
    private static IHexCastingData castingData(CastingVM vm) {
        if (vm == null) {
            return null;
        }
        // A VM may be restored from a staff/circle snapshot before its
        // environmental data is rebound.  The live player capability is the
        // authoritative internal pigment and must win over that stale
        // snapshot whenever a player is available.
        if (vm.getPlayer() != null && HexCapabilities.CASTING_DATA != null) {
            IHexCastingData live = vm.getPlayer().getCapability(
                HexCapabilities.CASTING_DATA, null);
            if (live != null) {
                return live;
            }
        }
        return vm.getCastingData();
    }

    private static Iota readIota(net.minecraft.item.ItemStack stack) throws CastingException {
        if (!IotaDataHolder.isDataHolder(stack)) {
            throw Mishap.badOffhandItem("hexcasting.error.data_holder_missing", stack);
        }
        return IotaDataHolder.read(stack);
    }

    private static net.minecraft.item.ItemStack entityItem(Iota value,
                                                           CastingVM vm,
                                                           int reverseIndex)
        throws CastingException {
        net.minecraft.item.ItemStack result = entityItemIfPresent(
            value, vm, reverseIndex, "entity");
        if (result == null || result.isEmpty()) {
            net.minecraft.entity.Entity target = resolveEntity(
                (EntityIota) value, vm);
            throw Mishap.badEntity("hexcasting.error.entity_data_target", target);
        }
        return result;
    }

    /** Resolve an entity's item container without turning an unsupported entity into a mishap. */
    private static net.minecraft.item.ItemStack entityItemIfPresent(Iota value,
                                                                    CastingVM vm,
                                                                    int reverseIndex,
                                                                    String expected)
        throws CastingException {
        if (!(value instanceof EntityIota)) {
            throw Mishap.invalidIota(value, reverseIndex,
                expected == null || expected.isEmpty() ? "entity" : expected);
        }
        if (vm == null || vm.getPlayer() == null) {
            throw Mishap.invalidContext("hexcasting.error.entity_data_context");
        }
        net.minecraft.entity.Entity entity = resolveEntity((EntityIota) value, vm);
        requireEntityInRange(vm, vm.getPlayer(), entity,
            "hexcasting.error.entity_data_range");

        net.minecraft.item.ItemStack result = null;
        if (entity instanceof net.minecraft.entity.item.EntityItem) {
            result = ((net.minecraft.entity.item.EntityItem) entity).getItem();
        } else if (entity instanceof net.minecraft.entity.player.EntityPlayer) {
            net.minecraft.entity.player.EntityPlayer player =
                (net.minecraft.entity.player.EntityPlayer) entity;
            net.minecraft.item.ItemStack main = player.getHeldItemMainhand();
            result = main == null || main.isEmpty()
                ? player.getHeldItemOffhand() : main;
        } else if (entity instanceof net.minecraft.entity.item.EntityItemFrame) {
            result = ((net.minecraft.entity.item.EntityItemFrame) entity)
                .getDisplayedItem();
        } else if (entity instanceof at.petra_k.hexcasting.common.entity.EntityWallScroll) {
            result = ((at.petra_k.hexcasting.common.entity.EntityWallScroll) entity)
                .getScroll();
        }
        return result;
    }

    /** Resolve an EntityIota without requiring a live VM context. */
    private static net.minecraft.entity.Entity getRechargeEntity(Object value) {
        if (!(value instanceof EntityIota)) {
            return null;
        }
        return ((EntityIota) value).getEntity();
    }

   /** Return available player media in dust units without consuming it. */
    public static final ResourceLocation GET_MEDIA_ID =
        new ResourceLocation(HexAPI.MOD_ID, "get_media");
    public static final HexPattern GET_MEDIA_PATTERN =
        pattern(HexDir.WEST, "dde");
    public static final HexAction GET_MEDIA = register(GET_MEDIA_ID, GET_MEDIA_PATTERN,
        new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
throw Mishap.invalidContext("hexcasting.error.get_media_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null || (vm.getPlayer() == null
                    && vm.getCastingData() == null && vm.getMediaHolder() == null)) {
                    throw Mishap.invalidContext("hexcasting.error.get_media_context");
                }
                // Ask the same transaction/source resolver used by consumeMedia
                // instead of reading one holder directly.  This keeps the
                // result correct for explicit package/circle sources, normal
                // inventory sources, and media already consumed in this cast.
                long available = vm.getAvailableMedia();
                stack.push(new DoubleIota(
                    ((double) available) / (double) MediaConstants.DUST_UNIT
                ));
            }
        });

    /** Place a source water block at a position. */
    public static final ResourceLocation CREATE_WATER_ID =
        new ResourceLocation(HexAPI.MOD_ID, "create_water");
    public static final HexPattern CREATE_WATER_PATTERN =
        pattern(HexDir.SOUTH_EAST, "aqawqadaq");
    public static final HexAction CREATE_WATER = register(CREATE_WATER_ID, CREATE_WATER_PATTERN,
        fluidAction(net.minecraft.init.Blocks.WATER.getDefaultState(),
            net.minecraft.init.Blocks.CAULDRON.getDefaultState()
                .withProperty(net.minecraft.block.BlockCauldron.LEVEL, 3),
            MediaConstants.DUST_UNIT, net.minecraft.init.Items.WATER_BUCKET,
            net.minecraftforge.fluids.FluidRegistry.WATER));

    /** Place a source lava block at a position. */
    public static final ResourceLocation CREATE_LAVA_ID =
        new ResourceLocation(HexAPI.MOD_ID, "create_lava");
    public static final HexPattern CREATE_LAVA_PATTERN =
        pattern(HexDir.EAST, "eaqawqadaqd");
    public static final HexAction CREATE_LAVA = register(CREATE_LAVA_ID, CREATE_LAVA_PATTERN,
        fluidAction(net.minecraft.init.Blocks.LAVA.getDefaultState(),
            net.minecraft.init.Blocks.CAULDRON.getDefaultState()
                .withProperty(net.minecraft.block.BlockCauldron.LEVEL, 3),
            MediaConstants.CRYSTAL_UNIT, net.minecraft.init.Items.LAVA_BUCKET,
            net.minecraftforge.fluids.FluidRegistry.LAVA));

    /** Remove fluids in and around a position, matching OpDestroyFluid. */
    public static final ResourceLocation DESTROY_WATER_ID =
        new ResourceLocation(HexAPI.MOD_ID, "destroy_water");
    public static final HexPattern DESTROY_WATER_PATTERN =
        pattern(HexDir.SOUTH_WEST, "dedwedade");
    public static final HexAction DESTROY_WATER = register(DESTROY_WATER_ID, DESTROY_WATER_PATTERN,
        new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.fluid_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                if (player == null) {
                    throw Mishap.invalidContext("hexcasting.error.fluid_context");
                }
                net.minecraft.util.math.BlockPos position = blockPosition(
                    vm, player, stack.pop(Vec3Iota.class),
                    "hexcasting.error.fluid_range");
                requireVecInRange(vm, player, new net.minecraft.util.math.Vec3d(
                    position.getX() + 0.5D, position.getY() + 0.5D,
                    position.getZ() + 0.5D), "hexcasting.error.fluid_range");
                requireEditPermission(vm, player, position,
                    "hexcasting.error.fluid_forbidden");
                vm.consumeMedia(2L * MediaConstants.CRYSTAL_UNIT);
                if (player.world.isRemote) {
                    return;
                }
                final java.util.List<BlockSnapshot> changedBlocks =
                    new java.util.ArrayList<>();
                vm.addRollbackAction(() -> restoreBlockSnapshots(changedBlocks));
                changedBlocks.add(BlockSnapshot.capture(player.world, position));

                // Forge fluid handlers cover modded tanks and fluid blocks
                // that do not inherit from vanilla BlockLiquid.  The modern
                // action drains such a handler before starting the sponge
                // style flood fill.
                if (tryDrainFluidHandler(player.world, position)) {
                    return;
                }
                net.minecraft.block.state.IBlockState baseState =
                    player.world.getBlockState(position);
                if (isFilledCauldron(baseState)) {
                    player.world.setBlockState(position,
                        net.minecraft.init.Blocks.CAULDRON.getDefaultState(), 3);
                    return;
                }

                java.util.ArrayDeque<net.minecraft.util.math.BlockPos> todo =
                    new java.util.ArrayDeque<>();
                java.util.HashSet<net.minecraft.util.math.BlockPos> seen =
                    new java.util.HashSet<>();
                for (int x = -2; x <= 2; x++) {
                    for (int y = -2; y <= 2; y++) {
                        for (int z = -2; z <= 2; z++) {
                            todo.add(position.add(x, y, z));
                        }
                    }
                }
                int removed = 0;
                // Match OpDestroyFluid's inclusive cap.  The modern action
                // permits the queue iteration that observes MAX as well.
                while (!todo.isEmpty() && removed <= 1024) {
                    net.minecraft.util.math.BlockPos current = todo.removeFirst();
                    if (!seen.add(current)
                        || !hasEditPermission(vm, player, current)) {
                        continue;
                    }
                    net.minecraft.block.state.IBlockState state =
                        player.world.getBlockState(current);
                    net.minecraft.block.Block block = state.getBlock();
                    boolean fluid = isFluidBlock(block);
                    boolean removedHere = false;
                    if (fluid) {
                        boolean success = false;
                        if (canBreakBlock(player, current, state)) {
                            changedBlocks.add(BlockSnapshot.capture(
                                player.world, current));
                            if (block instanceof net.minecraftforge.fluids.IFluidBlock) {
                                net.minecraftforge.fluids.IFluidBlock fluidBlock =
                                    (net.minecraftforge.fluids.IFluidBlock) block;
                                if (fluidBlock.canDrain(player.world, current)) {
                                    net.minecraftforge.fluids.FluidStack drained =
                                        fluidBlock.drain(player.world, current, true);
                                    success = drained != null && drained.amount > 0;
                                }
                            } else if (block instanceof net.minecraft.block.BlockLiquid) {
                                player.world.setBlockToAir(current);
                                success = true;
                            }
                        }
                        if (success) {
                            removed++;
                            removedHere = true;
                            emitFluidRemovalFeedback(player.world, current);
                        }
                    } else if (isFilledCauldron(state)
                        && canBreakBlock(player, current, state)) {
                        changedBlocks.add(BlockSnapshot.capture(
                            player.world, current));
                        player.world.setBlockState(current,
                            net.minecraft.init.Blocks.CAULDRON.getDefaultState(), 3);
                        removed++;
                        removedHere = true;
                        emitFluidRemovalFeedback(player.world, current);
                    } else if (isWaterPlant(state)
                        && canBreakBlock(player, current, state)) {
                        changedBlocks.add(BlockSnapshot.capture(
                            player.world, current));
                        block.dropBlockAsItem(player.world, current, state, 0);
                        player.world.setBlockToAir(current);
                        removed++;
                        removedHere = true;
                        emitFluidRemovalFeedback(player.world, current);
                    }
                    if (removedHere) {
                        for (net.minecraft.util.EnumFacing facing
                            : net.minecraft.util.EnumFacing.values()) {
                            todo.add(current.offset(facing));
                        }
                    }
                }
                if (removed > 0) {
                    player.world.playSound(null, position,
                        net.minecraft.init.SoundEvents.BLOCK_FIRE_EXTINGUISH,
                        net.minecraft.util.SoundCategory.BLOCKS, 1.0F, 0.95F);
                }
            }
        });

    private static HexAction fluidAction(
        final net.minecraft.block.state.IBlockState liquidState,
        final net.minecraft.block.state.IBlockState cauldronState,
        final long mediaCost,
        final net.minecraft.item.Item bucket,
        final net.minecraftforge.fluids.Fluid fluid) {
        return new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.fluid_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                if (player == null) {
                    throw Mishap.invalidContext("hexcasting.error.fluid_context");
                }
                net.minecraft.util.math.BlockPos position = blockPosition(
                    vm, player, stack.pop(Vec3Iota.class),
                    "hexcasting.error.fluid_range");
                requireVecInRange(vm, player, new net.minecraft.util.math.Vec3d(
                    position.getX() + 0.5D, position.getY() + 0.5D,
                    position.getZ() + 0.5D), "hexcasting.error.fluid_range");
                requireEditPermission(vm, player, position,
                    "hexcasting.error.fluid_forbidden");
                // Match OpCreateFluid: the action pays before applying the
                // world-side effect, fills a cauldron to its maximum level,
                // and otherwise delegates placement to the matching bucket.
                vm.consumeMedia(mediaCost);
                if (player.world.isRemote) {
                    return;
                }
                final java.util.List<BlockSnapshot> changedBlocks =
                    new java.util.ArrayList<>();
                vm.addRollbackAction(() -> restoreBlockSnapshots(changedBlocks));
                changedBlocks.add(BlockSnapshot.capture(player.world, position));
                if (!isPlacingAllowed(player, position,
                    new net.minecraft.item.ItemStack(bucket))) {
                    return;
                }
                if (player.world.getBlockState(position).getBlock()
                    == net.minecraft.init.Blocks.CAULDRON) {
                    player.world.setBlockState(position, cauldronState, 3);
                } else if (bucket instanceof net.minecraft.item.ItemBucket) {
                    // Match Hex's Forge abstraction: a tank/container at the
                    // target gets the fluid first, and only then do we fall
                    // back to the vanilla bucket placement path.  Passing a
                    // null player to the bucket avoids awarding a use
                    // statistic for an action that did not use a real item.
                    if (!tryPlaceFluidHandler(player.world, position, fluid)) {
                        ((net.minecraft.item.ItemBucket) bucket).tryPlaceContainedLiquid(
                            null, player.world, position);
                    }
                }
            }
        };
    }

    private static net.minecraft.util.math.BlockPos blockPosition(
        CastingVM vm,
        net.minecraft.entity.player.EntityPlayer player,
        Vec3Iota vector,
        String errorKey) throws CastingException {
        net.minecraft.util.math.Vec3d value = vector.getValue();
        if (vm != null && player != null && value != null && isFiniteVector(value)) {
            vm.recordMishapLocation(value.x, value.y, value.z,
                player.world == null || player.world.provider == null
                    ? Integer.MIN_VALUE : player.world.provider.getDimension());
        }
        if (!isVecInWorld(value)) {
            throw Mishap.badLocation(errorKey).withLocationType("out_of_world");
        }
        return new net.minecraft.util.math.BlockPos(
            (int) Math.floor(value.x), (int) Math.floor(value.y),
            (int) Math.floor(value.z));
    }

    /** Grow a sapling into Hex's Akashic/edified tree. */
    public static final ResourceLocation EDIFY_ID =
        new ResourceLocation(HexAPI.MOD_ID, "edify");
    public static final HexPattern EDIFY_PATTERN =
        pattern(HexDir.NORTH_EAST, "wqaqwd");
    public static final HexAction EDIFY = register(EDIFY_ID, EDIFY_PATTERN, new HexAction() {
        @Override
        public void execute(CastingStack stack) throws CastingException {
            throw Mishap.invalidContext("hexcasting.error.edify_context");
        }

        @Override
        public void execute(CastingStack stack, CastingVM vm) throws CastingException {
            net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
            if (player == null) {
                throw Mishap.invalidContext("hexcasting.error.edify_context");
            }
            net.minecraft.util.math.BlockPos position = blockPosition(
                vm, player, stack.pop(Vec3Iota.class),
                "hexcasting.error.edify_range");
            requireVecInRange(vm, player, new net.minecraft.util.math.Vec3d(
                position.getX() + 0.5D, position.getY() + 0.5D,
                position.getZ() + 0.5D), "hexcasting.error.edify_range");
            requireEditPermission(vm, player, position,
                "hexcasting.error.edify_forbidden");
            net.minecraft.block.state.IBlockState sapling = player.world.getBlockState(position);
            EdifyRecipes.Match edifyRecipe = EdifyRecipes.find(sapling);
            if (edifyRecipe == null) {
                throw Mishap.badBlock("hexcasting.error.edify_sapling");
            }
            vm.consumeMedia(edifyRecipe.getMediaCost());
            if (player.world.isRemote) {
                return;
            }
            if (!canBreakBlock(player, position, sapling)) {
                return;
            }

            // The native 1.12 generator can place a trunk, leaves, and an
            // accent log in one call. Capture its bounded growth area before
            // the sapling is removed so a later Mishap restores every block,
            // including the soil callback and any tile data.
            BlockRegionSnapshot before = BlockRegionSnapshot.capture(
                player.world,
                position.add(-8, -1, -8),
                position.add(8, 18, 8));
            vm.addRollbackAction(before::restore);

            // Remove the sapling exactly as BlockSapling.generateTree does.
            // If all eight feature attempts are blocked, restore it. The
            // upstream action treats that as a normal no-op, not a Mishap.
            player.world.setBlockState(position, net.minecraft.init.Blocks.AIR.getDefaultState(), 4);
            boolean generated = false;
            for (int attempt = 0; attempt < 8 && !generated; attempt++) {
                generated = HexEdifiedTreeGenerator.growTree(
                    player.world, player.world.rand, position);
            }
            if (!generated) {
                player.world.setBlockState(position, sapling, 4);
            }
        }
    });

    /** Erase the first matching held spell or data container. */
    public static final ResourceLocation ERASE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "erase");
    public static final HexPattern ERASE_PATTERN =
        pattern(HexDir.EAST, "qdqawwaww");
    public static final HexAction ERASE = register(ERASE_ID, ERASE_PATTERN, new HexAction() {
        @Override
        public void execute(CastingStack stack) throws CastingException {
            throw Mishap.invalidContext("hexcasting.error.erase_context");
        }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.erase_context");
                }
                net.minecraft.item.ItemStack target = vm.getHeldItemToOperateOn(
                    IotaDataHolder::canClear);
                if (target == null || target.isEmpty()) {
                    throw Mishap.badOffhandItem("hexcasting.error.erase_holder");
                }
                long count = Math.max(1L, (long) target.getCount());
                final net.minecraft.item.ItemStack targetBefore = target.copy();
                vm.consumeMedia(count * MediaConstants.DUST_UNIT);
                vm.addRollbackAction(() ->
                    MediaInventoryHelper.restoreStack(target, targetBefore));
                IotaDataHolder.clear(target);
            }
    });

    /** Compare the block at a vector position with a block Iota. */
    public static final ResourceLocation COMPARE_BLOCK_ID =
        new ResourceLocation(HexAPI.MOD_ID, "compare_block/lenient");
    public static final HexPattern COMPARE_BLOCK_PATTERN =
        pattern(HexDir.NORTH_WEST, "qqqqqeqeeeee");
    public static final HexAction COMPARE_BLOCK = register(
        COMPARE_BLOCK_ID, COMPARE_BLOCK_PATTERN, compareBlockAction(false));

    /** Compare a complete block state, including metadata, with a block Iota. */
    public static final ResourceLocation COMPARE_BLOCK_STRICT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "compare_block/strict");
    public static final HexPattern COMPARE_BLOCK_STRICT_PATTERN =
        pattern(HexDir.NORTH_WEST, "qwawqwadadwewdwe");
    public static final HexAction COMPARE_BLOCK_STRICT = register(
        COMPARE_BLOCK_STRICT_ID, COMPARE_BLOCK_STRICT_PATTERN, compareBlockAction(true));

    /** Compare item identity, metadata, and NBT tags. */
    public static final ResourceLocation COMPARE_ITEM_ID =
        new ResourceLocation(HexAPI.MOD_ID, "compare_item/lenient");
    public static final HexPattern COMPARE_ITEM_PATTERN =
        pattern(HexDir.NORTH_WEST, "qaeaqeqedqde");
    public static final HexAction COMPARE_ITEM = register(
        COMPARE_ITEM_ID, COMPARE_ITEM_PATTERN, compareItemAction(false));

    public static final ResourceLocation COMPARE_ITEM_STRICT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "compare_item/strict");
    public static final HexPattern COMPARE_ITEM_STRICT_PATTERN =
        pattern(HexDir.NORTH_WEST, "qaeaqewqedqde");
    public static final HexAction COMPARE_ITEM_STRICT = register(
        COMPARE_ITEM_STRICT_ID, COMPARE_ITEM_STRICT_PATTERN, compareItemAction(true));

    /** Apply vanilla bonemeal behavior at a vector position. */
    public static final ResourceLocation BONEMEAL_ID =
        new ResourceLocation(HexAPI.MOD_ID, "bonemeal");
    public static final HexPattern BONEMEAL_PATTERN =
        pattern(HexDir.NORTH_EAST, "wqaqwawqaqw");
    public static final HexAction BONEMEAL = register(
        BONEMEAL_ID, BONEMEAL_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.bonemeal_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.bonemeal_context");
                }
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                net.minecraft.util.math.BlockPos position = blockPosition(
                    vm, player, stack.pop(Vec3Iota.class),
                    "hexcasting.error.bonemeal_range");
                requireVecInRange(vm, player, new net.minecraft.util.math.Vec3d(
                    position.getX() + 0.5D, position.getY() + 0.5D,
                    position.getZ() + 0.5D), "hexcasting.error.bonemeal_range");
                requireEditPermission(vm, player, position,
                    "hexcasting.error.bonemeal_forbidden");
                vm.consumeMedia(MediaConstants.DUST_UNIT
                    + MediaConstants.DUST_UNIT / 8L);
                if (!player.world.isRemote) {
                    BlockRegionSnapshot before = BlockRegionSnapshot.capture(
                        player.world,
                        position.add(-8, -1, -8),
                        position.add(8, 32, 8));
                    vm.addRollbackAction(before::restore);
                    net.minecraft.item.ItemStack boneMeal = new net.minecraft.item.ItemStack(
                        net.minecraft.init.Items.DYE, 1, 15);
                    net.minecraft.item.ItemDye.applyBonemeal(
                        boneMeal, player.world, position, player,
                        net.minecraft.util.EnumHand.MAIN_HAND);
                }
            }
        });

    /** Summon a lightning bolt at a vector position. */
    public static final ResourceLocation LIGHTNING_ID =
        new ResourceLocation(HexAPI.MOD_ID, "lightning");
    public static final HexPattern LIGHTNING_PATTERN =
        pattern(HexDir.EAST, "waadwawdaaweewq");
    public static final HexAction LIGHTNING = register(
        LIGHTNING_ID, LIGHTNING_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.lightning_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                if (vm == null || vm.getPlayer() == null
                    || vm.getPlayer().world == null) {
                    throw Mishap.invalidContext("hexcasting.error.lightning_context");
                }
                net.minecraft.util.math.Vec3d target = stack.pop(Vec3Iota.class).getValue();
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                requireVecInRange(vm, player, target,
                    "hexcasting.error.lightning_out_of_range");
                net.minecraft.util.math.BlockPos blockPos =
                    new net.minecraft.util.math.BlockPos(target.x, target.y, target.z);
                if (!hasEditPermission(vm, player, blockPos)) {
                    // The upstream action reports this as a bad location,
                    // not as a separate permission Mishap. The recorded
                    // vector is still used by the common feedback path.
                    throw Mishap.badLocation("hexcasting.error.lightning_forbidden")
                        .withLocationType("forbidden");
                }
                vm.consumeMedia(3L * MediaConstants.SHARD_UNIT);
                net.minecraft.entity.effect.EntityLightningBolt bolt =
                    new net.minecraft.entity.effect.EntityLightningBolt(
                        player.world, target.x, target.y, target.z, false);
                if (player.world.addWeatherEffect(bolt)) {
                    // Lightning is inserted into the world's weather list
                    // immediately, so a later action in the same cast must
                    // remove it when the VM rolls the cast back.
                    vm.addRollbackAction(() -> {
                        if (!bolt.isDead) {
                            bolt.setDead();
                        }
                        player.world.weatherEffects.remove(bolt);
                    });
                }
            }
        });

    /** Teleport the casting player to a finite target position. */
    public static final ResourceLocation BLINK_ID =
        new ResourceLocation(HexAPI.MOD_ID, "blink");
    public static final HexPattern BLINK_PATTERN =
        pattern(HexDir.SOUTH_WEST, "awqqqwaq");
    public static final HexAction BLINK = register(BLINK_ID, BLINK_PATTERN, new HexAction() {
        @Override
        public void execute(CastingStack stack) throws CastingException {
            throw Mishap.invalidContext("hexcasting.error.blink_context");
        }

        @Override
        public void execute(CastingStack stack, CastingVM vm) throws CastingException {
            if (vm == null || vm.getPlayer() == null) {
                throw Mishap.invalidContext("hexcasting.error.blink_context");
            }
            Iota deltaValue = stack.pop();
            Iota entityValue = stack.pop();
            if (!(deltaValue instanceof DoubleIota)) {
                throw Mishap.invalidIota(deltaValue, 0, "double");
            }
            if (!(entityValue instanceof EntityIota)) {
                throw Mishap.invalidIota(entityValue, 1, "entity");
            }
            EntityIota entityIota = (EntityIota) entityValue;
            DoubleIota deltaIota = (DoubleIota) deltaValue;
            net.minecraft.entity.Entity target = resolveEntity(entityIota, vm);
            net.minecraft.entity.player.EntityPlayer caster = vm.getPlayer();
            requireEntityInRange(vm, caster, target, "hexcasting.error.blink_range");
            if (isTeleportImmune(target)) {
                throw Mishap.immuneEntity(target);
            }
            if (isStickyTeleporter(target)) {
                for (net.minecraft.entity.Entity passenger
                    : new java.util.ArrayList<>(target.getPassengers())) {
                    if (isTeleportImmune(passenger)) {
                        vm.recordMishapTarget(passenger);
                        throw Mishap.immuneEntity(passenger);
                    }
                }
            }
            double delta = deltaIota.getValue();
            if (Double.isNaN(delta) || Double.isInfinite(delta)) {
                throw Mishap.invalidIota(deltaIota, 0, "double");
            }
            net.minecraft.util.math.Vec3d displacement =
                HexAPI.getEntityLookDirSpecial(target).scale(delta);
            net.minecraft.util.math.Vec3d destination = new net.minecraft.util.math.Vec3d(
                target.posX + displacement.x, target.posY + displacement.y,
                target.posZ + displacement.z);
            vm.recordMishapLocation(destination.x, destination.y, destination.z,
                caster.world.provider == null
                    ? Integer.MIN_VALUE : caster.world.provider.getDimension());
            if (!canTeleportInDimension(caster.world)) {
                throw Mishap.badLocation("hexcasting.error.blink_dimension")
                    .withLocationType("bad_dimension");
            }
            requireVecInRange(vm, caster, destination,
                "hexcasting.error.blink_range");
            if (!isVecInWorld(destination)) {
                throw Mishap.badLocation("hexcasting.error.blink_position")
                    .withLocationType("out_of_world");
            }
            if (!isVecInWorld(new net.minecraft.util.math.Vec3d(
                    destination.x, destination.y - 1.0D, destination.z))) {
                throw Mishap.badLocation("hexcasting.error.blink_position")
                    .withLocationType("too_close_to_out");
            }
            double mediaCost = MediaConstants.SHARD_UNIT * Math.abs(delta) * 0.5D;
            if (Double.isNaN(mediaCost) || Double.isInfinite(mediaCost)
                || mediaCost >= Long.MAX_VALUE) {
                throw Mishap.invalidIota(deltaIota, 0, "double");
            }
            vm.consumeMedia(Math.round(mediaCost));
            if (!caster.world.isRemote) {
                final EntitySnapshot targetBefore = EntitySnapshot.capture(target);
                vm.addRollbackAction(targetBefore::restore);
                prepareTeleport(target);
                target.setPosition(destination.x, destination.y, destination.z);
                if (target instanceof net.minecraft.entity.player.EntityPlayer) {
                    ((net.minecraft.entity.player.EntityPlayer) target)
                        .setPositionAndUpdate(destination.x, destination.y, destination.z);
                }
            }
        }
    });

    /** Place one block from the player's inventory at a replaceable position. */
    public static final ResourceLocation PLACE_BLOCK_ID =
        new ResourceLocation(HexAPI.MOD_ID, "place_block");
    public static final HexPattern PLACE_BLOCK_PATTERN =
        pattern(HexDir.SOUTH_WEST, "eeeeede");
    public static final HexAction PLACE_BLOCK = register(
        PLACE_BLOCK_ID, PLACE_BLOCK_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.place_block_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.place_block_context");
                }
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                net.minecraft.util.math.BlockPos position = blockPosition(
                    vm, player, stack.pop(Vec3Iota.class),
                    "hexcasting.error.place_block_range");
                requireVecInRange(vm, player, new net.minecraft.util.math.Vec3d(
                    position.getX() + 0.5D, position.getY() + 0.5D,
                    position.getZ() + 0.5D), "hexcasting.error.place_block_range");
                requireEditPermission(vm, player, position,
                    "hexcasting.error.place_block_forbidden");
                if (player.world.isRemote) {
                    return;
                }
                // Query the source before validating the target, matching
                // CastingEnvironment's action order: a missing block item is
                // reported as an item mishap even when the destination is not
                // replaceable.
                net.minecraft.item.ItemStack source = findPlaceableBlockStack(player, vm);
                if (source == null || source.isEmpty()
                    || !(source.getItem() instanceof net.minecraft.item.ItemBlock)) {
                    throw Mishap.lackingHotbarItem("hexcasting.error.place_block_item");
                }
                net.minecraft.item.ItemBlock blockItem =
                    (net.minecraft.item.ItemBlock) source.getItem();
                net.minecraft.util.EnumFacing placementFacing =
                    player.getHorizontalFacing();
                if (!canReplaceWithBlock(player, position, blockItem,
                    placementFacing)) {
                    throw Mishap.badBlock("hexcasting.error.place_block_target");
                }
                net.minecraft.util.EnumHand blockHand = vm.getOtherHand();
                net.minecraft.item.ItemStack previousBlock = player.getHeldItem(blockHand);
                net.minecraft.item.ItemStack useStack = source.copy();
                useStack.setCount(1);
                net.minecraft.util.EnumActionResult result;
                vm.consumeMedia(MediaConstants.DUST_UNIT / 8L);
                if (!isPlacingAllowed(player, position, useStack)) {
                    return;
                }
                final net.minecraft.item.ItemStack sourceBefore = source.copy();
                final BlockSnapshot targetBefore = BlockSnapshot.capture(
                    player.world, position);
                vm.addRollbackAction(() -> {
                    targetBefore.restore();
                    MediaInventoryHelper.restoreStack(source, sourceBefore);
                });
                player.setHeldItem(blockHand, useStack);
                try {
                    result = ((net.minecraft.item.ItemBlock) useStack.getItem()).onItemUse(
                        player, player.world, position, blockHand,
                        placementFacing, 0.5F, 0.5F, 0.5F);
                } finally {
                    player.setHeldItem(blockHand, previousBlock);
                }
                // Custom ItemBlocks can perform their placement as a side
                // effect while returning PASS; modern Hex accepts every
                // non-FAIL result here.
                if (result == net.minecraft.util.EnumActionResult.FAIL) {
                    // OpPlaceBlock's rendered spell is deliberately a no-op
                    // when the delegated ItemBlock rejects the use.  The
                    // media cost was already paid by the successful action
                    // precheck, but the source stack must remain untouched.
                    return;
                }
                withdrawPlaceableBlock(player, source);
            }
        });

    /** Apply the vanilla potion/absorption effect to the caster. */
    public static final ResourceLocation POTION_ABSORPTION_ID =
        new ResourceLocation(HexAPI.MOD_ID, "potion/absorption");
    public static final HexPattern POTION_ABSORPTION_PATTERN =
        pattern(HexDir.SOUTH_WEST, "qqaawawaeqqdd");
    public static final HexAction POTION_ABSORPTION = register(
        POTION_ABSORPTION_ID, POTION_ABSORPTION_PATTERN,
        potionAction(net.minecraft.init.MobEffects.ABSORPTION,
            MediaConstants.DUST_UNIT, true, true));

    /** Apply the vanilla potion/haste effect to the caster. */
    public static final ResourceLocation POTION_HASTE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "potion/haste");
    public static final HexPattern POTION_HASTE_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qaawawaeqqqdd");
    public static final HexAction POTION_HASTE = register(
        POTION_HASTE_ID, POTION_HASTE_PATTERN,
        potionAction(net.minecraft.init.MobEffects.HASTE,
            MediaConstants.DUST_UNIT / 3L, true, true));

    /** Apply the vanilla potion/levitation effect to the caster. */
    public static final ResourceLocation POTION_LEVITATION_ID =
        new ResourceLocation(HexAPI.MOD_ID, "potion/levitation");
    public static final HexPattern POTION_LEVITATION_PATTERN =
        pattern(HexDir.WEST, "qqqqqawwawawd");
    public static final HexAction POTION_LEVITATION = register(
        POTION_LEVITATION_ID, POTION_LEVITATION_PATTERN,
        potionAction(net.minecraft.init.MobEffects.LEVITATION,
            MediaConstants.DUST_UNIT / 5L, false, false));

    /** Apply the vanilla potion/night_vision effect to the caster. */
    public static final ResourceLocation POTION_NIGHT_VISION_ID =
        new ResourceLocation(HexAPI.MOD_ID, "potion/night_vision");
    public static final HexPattern POTION_NIGHT_VISION_PATTERN =
        pattern(HexDir.WEST, "qqqaawawaeqdd");
    public static final HexAction POTION_NIGHT_VISION = register(
        POTION_NIGHT_VISION_ID, POTION_NIGHT_VISION_PATTERN,
        potionAction(net.minecraft.init.MobEffects.NIGHT_VISION,
            MediaConstants.DUST_UNIT / 5L, false, true));

    /** Apply the vanilla potion/poison effect to the caster. */
    public static final ResourceLocation POTION_POISON_ID =
        new ResourceLocation(HexAPI.MOD_ID, "potion/poison");
    public static final HexPattern POTION_POISON_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqadwawaww");
    public static final HexAction POTION_POISON = register(
        POTION_POISON_ID, POTION_POISON_PATTERN,
        potionAction(net.minecraft.init.MobEffects.POISON,
            MediaConstants.DUST_UNIT / 3L, true, false));

    /** Apply the vanilla potion/regeneration effect to the caster. */
    public static final ResourceLocation POTION_REGENERATION_ID =
        new ResourceLocation(HexAPI.MOD_ID, "potion/regeneration");
    public static final HexPattern POTION_REGENERATION_PATTERN =
        pattern(HexDir.NORTH_WEST, "qqqqaawawaedd");
    public static final HexAction POTION_REGENERATION = register(
        POTION_REGENERATION_ID, POTION_REGENERATION_PATTERN,
        potionAction(net.minecraft.init.MobEffects.REGENERATION,
            MediaConstants.DUST_UNIT, true, true));

    /** Apply the vanilla potion/slowness effect to the caster. */
    public static final ResourceLocation POTION_SLOWNESS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "potion/slowness");
    public static final HexPattern POTION_SLOWNESS_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqqqqadwawaw");
    public static final HexAction POTION_SLOWNESS = register(
        POTION_SLOWNESS_ID, POTION_SLOWNESS_PATTERN,
        potionAction(net.minecraft.init.MobEffects.SLOWNESS,
            MediaConstants.DUST_UNIT / 3L, true, false));

    /** Apply the vanilla potion/strength effect to the caster. */
    public static final ResourceLocation POTION_STRENGTH_ID =
        new ResourceLocation(HexAPI.MOD_ID, "potion/strength");
    public static final HexPattern POTION_STRENGTH_PATTERN =
        pattern(HexDir.EAST, "aawawaeqqqqdd");
    public static final HexAction POTION_STRENGTH = register(
        POTION_STRENGTH_ID, POTION_STRENGTH_PATTERN,
        potionAction(net.minecraft.init.MobEffects.STRENGTH,
            MediaConstants.DUST_UNIT / 3L, true, true));

    /** Apply the vanilla potion/weakness effect to the caster. */
    public static final ResourceLocation POTION_WEAKNESS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "potion/weakness");
    public static final HexPattern POTION_WEAKNESS_PATTERN =
        pattern(HexDir.NORTH_WEST, "qqqqqaqwawaw");
    public static final HexAction POTION_WEAKNESS = register(
        POTION_WEAKNESS_ID, POTION_WEAKNESS_PATTERN,
        potionAction(net.minecraft.init.MobEffects.WEAKNESS,
            MediaConstants.DUST_UNIT / 10L, true, false));

    /** Apply the vanilla potion/wither effect to the caster. */
    public static final ResourceLocation POTION_WITHER_ID =
        new ResourceLocation(HexAPI.MOD_ID, "potion/wither");
    public static final HexPattern POTION_WITHER_PATTERN =
        pattern(HexDir.SOUTH_WEST, "qqqqqaewawawe");
    public static final HexAction POTION_WITHER = register(
        POTION_WITHER_ID, POTION_WITHER_PATTERN,
        potionAction(net.minecraft.init.MobEffects.WITHER,
            MediaConstants.DUST_UNIT, true, false));

    private static HexAction potionAction(
        final net.minecraft.potion.Potion potion,
        final long baseCost, final boolean allowPotency,
        final boolean potencyCubic) {
        return new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.potion_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.potion_context");
                }
                Iota potencyValue = allowPotency ? stack.pop() : null;
                Iota durationValue = stack.pop();
                Iota targetValue = stack.pop();
                int durationReverseIndex = allowPotency ? 1 : 0;
                int targetReverseIndex = allowPotency ? 2 : 1;
                if (allowPotency && !(potencyValue instanceof DoubleIota)) {
                    throw Mishap.invalidIota(potencyValue, 0,
                        "double.between", 1, 127);
                }
                if (!(durationValue instanceof DoubleIota)) {
                    throw Mishap.invalidIota(durationValue, durationReverseIndex,
                        "double.positive");
                }
                if (!(targetValue instanceof EntityIota)) {
                    throw Mishap.invalidIota(targetValue, targetReverseIndex,
                        "entity");
                }
                DoubleIota potencyIota = allowPotency
                    ? (DoubleIota) potencyValue : null;
                DoubleIota durationIota = (DoubleIota) durationValue;
                double duration = durationIota.getValue();
                net.minecraft.entity.Entity target = resolveEntity(
                    (EntityIota) targetValue, vm);
                if (!(target instanceof net.minecraft.entity.EntityLivingBase)
                    || target instanceof net.minecraft.entity.item.EntityArmorStand) {
                    throw Mishap.invalidIota(targetValue, targetReverseIndex,
                        "entity.living");
                }
                if (Double.isNaN(duration) || Double.isInfinite(duration)
                    || duration <= 0.0D
                    || duration > (Integer.MAX_VALUE / 20.0D)) {
                    throw Mishap.invalidIota(durationValue, durationReverseIndex,
                        "double.positive");
                }
                double potency = potencyIota == null ? 1.0D
                    : potencyIota.getValue();
                if (Double.isNaN(potency) || Double.isInfinite(potency)
                    || potency < 1.0D || potency > 127.0D) {
                    throw Mishap.invalidIota(potencyValue, 0,
                        "double.between", 1, 127);
                }
                requireEntityInRange(vm, vm.getPlayer(), target,
                    "hexcasting.error.potion_range");
                double potencyCost = potencyCubic
                    ? potency * potency * potency : potency * potency;
                double mediaCost = baseCost * duration * potencyCost;
                if (Double.isNaN(mediaCost) || Double.isInfinite(mediaCost)
                    || mediaCost > Long.MAX_VALUE) {
                    throw Mishap.invalidIota(durationIota, durationReverseIndex,
                        "double.positive");
                }
                // SpellAction.Result stores the Kotlin Double as a Long,
                // which truncates fractional media rather than rounding it
                // up.  Keep that behavior so sub-unit potion casts do not
                // unexpectedly overcharge the caster.
                vm.consumeMedia((long) mediaCost);
                net.minecraft.entity.EntityLivingBase living =
                    (net.minecraft.entity.EntityLivingBase) target;
                int ticks = (int) Math.floor(duration * 20.0D);
                if (!living.world.isRemote) {
                    // The upstream action only applies an effect for a
                    // strictly positive duration after conversion to game
                    // ticks; exactly 1/20 second is intentionally a no-op.
                    if (duration > 1.0D / 20.0D && ticks > 0) {
                        final net.minecraft.potion.PotionEffect effectBefore =
                            living.getActivePotionEffect(potion);
                        final net.minecraft.potion.PotionEffect savedEffect =
                            effectBefore == null ? null
                                : new net.minecraft.potion.PotionEffect(effectBefore);
                        vm.addRollbackAction(() -> {
                            living.removePotionEffect(potion);
                            if (savedEffect != null) {
                                living.addPotionEffect(
                                    new net.minecraft.potion.PotionEffect(savedEffect));
                            }
                        });
                        living.addPotionEffect(new net.minecraft.potion.PotionEffect(
                            potion, ticks, (int) Math.floor(potency) - 1,
                            false, true));
                    }
                }
            }
        };
    }

    /** Return the number of operations remaining in the current casting image. */
    public static final ResourceLocation THANATOS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "thanatos");
    public static final HexPattern THANATOS_PATTERN =
        pattern(HexDir.SOUTH_EAST, "qqaed");
    public static final HexAction THANATOS = register(
        THANATOS_ID, THANATOS_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.thanatos_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null) {
                    throw Mishap.invalidContext("hexcasting.error.thanatos_context");
                }
                stack.push(new DoubleIota(vm.getRemainingOperationsForCurrentAction()));
            }
        });

    /** Cycle the selected visual variant on an item that exposes one. */
    public static final ResourceLocation CYCLE_VARIANT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "cycle_variant");
    public static final HexPattern CYCLE_VARIANT_PATTERN =
        pattern(HexDir.WEST, "dwaawedwewdwe");
    public static final HexAction CYCLE_VARIANT = register(
        CYCLE_VARIANT_ID, CYCLE_VARIANT_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.cycle_variant_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.cycle_variant_context");
                }
                net.minecraft.item.ItemStack held = vm.getHeldItemToOperateOn(
                    HexActions::isVariantItem);
                if (!isVariantItem(held)) {
                    throw Mishap.badOffhandItem("hexcasting.error.cycle_variant_item");
                }
                final int previous = getVariant(held);
                vm.consumeMedia(MediaConstants.DUST_UNIT / 10L);
                cycleVariant(held);
                if (getVariant(held) != previous) {
                    vm.addRollbackAction(() -> setVariant(held, previous));
                }
            }
        });

    /** Conjure a temporary solid block at a target position. */
    public static final ResourceLocation CONJURE_BLOCK_ID =
        new ResourceLocation(HexAPI.MOD_ID, "conjure_block");
    public static final HexPattern CONJURE_BLOCK_PATTERN =
        pattern(HexDir.NORTH_EAST, "qqa");
    public static final HexAction CONJURE_BLOCK = register(
        CONJURE_BLOCK_ID, CONJURE_BLOCK_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.conjure_block_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.conjure_block_context");
                }
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                net.minecraft.util.math.BlockPos target = blockPosition(
                    vm, player, stack.pop(Vec3Iota.class),
                    "hexcasting.error.conjure_block_range");
                requireVecInRange(vm, player, new net.minecraft.util.math.Vec3d(
                    target.getX() + 0.5D, target.getY() + 0.5D,
                    target.getZ() + 0.5D), "hexcasting.error.conjure_block_range");
                requireEditPermission(vm, player, target,
                    "hexcasting.error.conjure_block_forbidden");
                net.minecraft.block.Block conjured = HexBlocks.BLOCKS.get("conjured_block");
                if (conjured == null) {
                    throw Mishap.internal("hexcasting.error.conjure_block_missing");
                }
                net.minecraft.block.state.IBlockState current =
                    player.world.getBlockState(target);
                if (!current.getBlock().isReplaceable(player.world, target)
                    || !conjured.canPlaceBlockAt(player.world, target)) {
                    throw Mishap.badBlock("hexcasting.error.conjure_block_target");
                }
                net.minecraft.block.state.IBlockState placement =
                    conjured.getStateForPlacement(player.world, target,
                        net.minecraft.util.EnumFacing.DOWN, 0.5F, 0.5F, 0.5F,
                        0, player);
                if (placement == null) {
                    throw Mishap.internal("hexcasting.error.conjure_block_missing");
                }
                vm.consumeMedia(MediaConstants.DUST_UNIT);
                if (!player.world.isRemote) {
                    if (!isPlacingAllowed(player, target,
                        new net.minecraft.item.ItemStack(conjured))) {
                        return;
                    }
                    final BlockSnapshot targetBefore = BlockSnapshot.capture(
                        player.world, target);
                    vm.addRollbackAction(targetBefore::restore);
                    player.world.setBlockState(target, placement, 3);
                    net.minecraft.tileentity.TileEntity tile = player.world.getTileEntity(target);
                    if (tile instanceof at.petra_k.hexcasting.common.block.TileEntityConjured) {
                        ((at.petra_k.hexcasting.common.block.TileEntityConjured) tile).setPigment(
                            castingPigment(vm), castingPigmentVariant(vm),
                            castingPigmentOwner(vm));
                    }
                }
            }
        });

    /** Conjure a temporary light-emitting block at a target position. */
    public static final ResourceLocation CONJURE_LIGHT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "conjure_light");
    public static final HexPattern CONJURE_LIGHT_PATTERN =
        pattern(HexDir.NORTH_EAST, "qqd");
    public static final HexAction CONJURE_LIGHT = register(
        CONJURE_LIGHT_ID, CONJURE_LIGHT_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.conjure_light_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.conjure_light_context");
                }
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                net.minecraft.util.math.BlockPos target = blockPosition(
                    vm, player, stack.pop(Vec3Iota.class),
                    "hexcasting.error.conjure_light_range");
                requireVecInRange(vm, player, new net.minecraft.util.math.Vec3d(
                    target.getX() + 0.5D, target.getY() + 0.5D,
                    target.getZ() + 0.5D), "hexcasting.error.conjure_light_range");
                requireEditPermission(vm, player, target,
                    "hexcasting.error.conjure_light_forbidden");
                net.minecraft.block.Block conjured = HexBlocks.BLOCKS.get("conjured_light");
                if (conjured == null) {
                    throw Mishap.internal("hexcasting.error.conjure_light_missing");
                }
                net.minecraft.block.state.IBlockState current =
                    player.world.getBlockState(target);
                if (!current.getBlock().isReplaceable(player.world, target)
                    || !conjured.canPlaceBlockAt(player.world, target)) {
                    throw Mishap.badBlock("hexcasting.error.conjure_light_target");
                }
                net.minecraft.block.state.IBlockState placement =
                    conjured.getStateForPlacement(player.world, target,
                        net.minecraft.util.EnumFacing.DOWN, 0.5F, 0.5F, 0.5F,
                        0, player);
                if (placement == null) {
                    throw Mishap.internal("hexcasting.error.conjure_light_missing");
                }
                vm.consumeMedia(MediaConstants.DUST_UNIT);
                if (!player.world.isRemote) {
                    if (!isPlacingAllowed(player, target,
                        new net.minecraft.item.ItemStack(conjured))) {
                        return;
                    }
                    final BlockSnapshot targetBefore = BlockSnapshot.capture(
                        player.world, target);
                    vm.addRollbackAction(targetBefore::restore);
                    player.world.setBlockState(target, placement, 3);
                    net.minecraft.tileentity.TileEntity tile = player.world.getTileEntity(target);
                    if (tile instanceof at.petra_k.hexcasting.common.block.TileEntityConjured) {
                        ((at.petra_k.hexcasting.common.block.TileEntityConjured) tile).setPigment(
                            castingPigment(vm), castingPigmentVariant(vm),
                            castingPigmentOwner(vm));
                    }
                }
            }
        });

    /**
     * Altiora: give a player the short upward impulse and collision grace
     * used by the 1.20.1 great spell.  The old port incorrectly treated this
     * pattern as the separate limited-flight action and popped a duration
     * number, so the normal ``get caster -> flight`` program failed.
     */
    public static final ResourceLocation FLIGHT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "flight");
    public static final HexPattern FLIGHT_PATTERN =
        pattern(HexDir.NORTH_WEST, "eawwaeawawaa");
    public static final HexAction FLIGHT = register(
        FLIGHT_ID, FLIGHT_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.flight_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.flight_context");
                }
                net.minecraft.entity.player.EntityPlayer player =
                    requireFlightTarget(stack.pop(EntityIota.class), vm);
                vm.consumeMedia(MediaConstants.CRYSTAL_UNIT);
                if (!player.world.isRemote) {
                    final FlightSnapshot before = FlightSnapshot.capture(player);
                    vm.addRollbackAction(before::restore);
                    player.addVelocity(0.0D, 1.5D, 0.0D);
                    player.velocityChanged = true;
                    player.fallDistance = 0.0F;
                    HexFlightState.grantAltiora(player);
                }
            }
        });

    /** Return whether the target currently has a range- or time-limited Hex flight. */
    public static final ResourceLocation FLIGHT_CAN_FLY_ID =
        new ResourceLocation(HexAPI.MOD_ID, "flight/can_fly");
    public static final HexPattern FLIGHT_CAN_FLY_PATTERN =
        pattern(HexDir.NORTH_EAST, "dwdwdeweaqa");
    public static final HexAction FLIGHT_CAN_FLY = register(
        FLIGHT_CAN_FLY_ID, FLIGHT_CAN_FLY_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.flight_can_fly_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                net.minecraft.entity.player.EntityPlayer player =
                    requireFlightTarget(stack.pop(EntityIota.class), vm);
                stack.push(new BooleanIota(HexFlightState.hasFlight(player)));
            }
        });

    /** Grant the target a flight anchored to its current horizontal position. */
    public static final ResourceLocation FLIGHT_RANGE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "flight/range");
    public static final HexPattern FLIGHT_RANGE_PATTERN =
        pattern(HexDir.SOUTH_WEST, "awawaawq");
    public static final HexAction FLIGHT_RANGE = register(
        FLIGHT_RANGE_ID, FLIGHT_RANGE_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.flight_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.flight_context");
                }
                Iota radiusValue = stack.pop();
                Iota targetValue = stack.pop();
                if (!(radiusValue instanceof DoubleIota)) {
                    throw Mishap.invalidIota(radiusValue, 0, "double.positive");
                }
                if (!(targetValue instanceof EntityIota)) {
                    throw Mishap.invalidIota(targetValue, 1, "entity.player");
                }
                double radius = requirePositiveFlightArgument(
                    (DoubleIota) radiusValue);
                net.minecraft.entity.player.EntityPlayer target =
                    requireFlightTarget((EntityIota) targetValue, vm, 1);
                long cost = flightCost((DoubleIota) radiusValue, true, 0);
                vm.consumeMedia(cost);
                final FlightSnapshot before = FlightSnapshot.capture(target);
                vm.addRollbackAction(before::restore);
                if (!target.capabilities.allowFlying
                    && !HexFlightState.hasFlight(target)
                    && !target.capabilities.isCreativeMode) {
                    HexFlightState.start(target, -1, radius);
                }
            }
        });

    /** Grant the target a flight that ends after the requested duration. */
    public static final ResourceLocation FLIGHT_TIME_ID =
        new ResourceLocation(HexAPI.MOD_ID, "flight/time");
    public static final HexPattern FLIGHT_TIME_PATTERN =
        pattern(HexDir.NORTH_EAST, "dwdwdewq");
    public static final HexAction FLIGHT_TIME = register(
        FLIGHT_TIME_ID, FLIGHT_TIME_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.flight_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.flight_context");
                }
                Iota secondsValue = stack.pop();
                Iota targetValue = stack.pop();
                if (!(secondsValue instanceof DoubleIota)) {
                    throw Mishap.invalidIota(secondsValue, 0, "double.positive");
                }
                if (!(targetValue instanceof EntityIota)) {
                    throw Mishap.invalidIota(targetValue, 1, "entity.player");
                }
                DoubleIota secondsIota = (DoubleIota) secondsValue;
                double seconds = requirePositiveFlightArgument(secondsIota);
                net.minecraft.entity.player.EntityPlayer target =
                    requireFlightTarget((EntityIota) targetValue, vm, 1);
                long cost = flightCost((DoubleIota) secondsValue, false, 0);
                if (seconds > Integer.MAX_VALUE / 20.0D) {
                    throw Mishap.invalidIota(secondsIota, 0, "double.positive");
                }
                long ticks = Math.round(seconds * 20.0D);
                vm.consumeMedia(cost);
                final FlightSnapshot before = FlightSnapshot.capture(target);
                vm.addRollbackAction(before::restore);
                if (!target.capabilities.allowFlying
                    && !HexFlightState.hasFlight(target)
                    && !target.capabilities.isCreativeMode) {
                    HexFlightState.start(target, (int) ticks, -1.0D);
                }
            }
        });

    private static final class HexFlightState {
        private static final double DANGER_THRESHOLD_BLOCKS = 4.0D;
        private static final int DANGER_THRESHOLD_TICKS = 7 * 20;

        private static void start(
            net.minecraft.entity.player.EntityPlayer player, int ticks,
            double radius) {
            IHexCastingData data = data(player);
            if (data == null) {
                return;
            }
            data.setFlightTicks(ticks);
            data.setFlightActive(true);
            data.setFlightDimension(player.dimension);
            data.setFlightOrigin(player.posX, player.posY, player.posZ);
            data.setFlightRadius(radius);
            player.capabilities.allowFlying = true;
            if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
                ((net.minecraft.entity.player.EntityPlayerMP) player)
                    .sendPlayerAbilities();
            }
            at.petra_k.hexcasting.common.capability.HexCapabilitySync.send(player);
        }

        private static void grantAltiora(
            net.minecraft.entity.player.EntityPlayer player) {
            IHexCastingData data = data(player);
            if (data != null) {
                data.setAltioraTicks(20);
                data.setAltioraActive(true);
                at.petra_k.hexcasting.common.capability.HexCapabilitySync.send(player);
            }
        }

        private static void tickAltiora(
            net.minecraft.entity.player.EntityPlayer player) {
            IHexCastingData data = data(player);
            if (data == null || !data.isAltioraActive()) {
                return;
            }
            boolean collision = player.onGround || player.collided;
            boolean deployed = player.isElytraFlying();
            boolean creativeFlight = player.capabilities.isFlying;
            if (creativeFlight
                || collision && (data.getAltioraTicks() <= 0 || deployed)) {
                data.setAltioraActive(false);
                if (player instanceof net.minecraft.entity.player.EntityPlayerMP
                    && deployed) {
                    ((net.minecraft.entity.player.EntityPlayerMP) player)
                        .clearElytraFlying();
                }
                at.petra_k.hexcasting.common.capability.HexCapabilitySync.send(player);
                player.world.playSound(null, player.posX, player.posY, player.posZ,
                    HexSounds.FLIGHT_FINISH,
                    net.minecraft.util.SoundCategory.PLAYERS, 2.0F, 1.0F);
                return;
            }
            player.fallDistance = 0.0F;
            at.petra_k.hexcasting.common.effect.HexCastingEffects.onAltioraTick(player);
            data.setAltioraTicks(Math.max(0, data.getAltioraTicks() - 1));
            if (player.world.rand.nextFloat() < 0.02F) {
                player.world.playSound(null, player.posX, player.posY, player.posZ,
                    HexSounds.FLIGHT_AMBIENCE,
                    net.minecraft.util.SoundCategory.PLAYERS, 0.2F, 1.0F);
            }
        }

        private static void tickFlight(
            net.minecraft.entity.player.EntityPlayer player) {
            IHexCastingData data = data(player);
            if (data == null || !data.isFlightActive()) {
                return;
            }
            double danger = danger(player, data);
            if (danger >= 1.0D
                || data.getFlightTicks() == 0) {
                finish(player, data);
                return;
            }
            if (!player.capabilities.allowFlying) {
                player.capabilities.allowFlying = true;
                if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
                    ((net.minecraft.entity.player.EntityPlayerMP) player)
                        .sendPlayerAbilities();
                }
            }
            if (data.getFlightTicks() > 0) {
                data.setFlightTicks(data.getFlightTicks() - 1);
            }
            player.fallDistance = 0.0F;
            at.petra_k.hexcasting.common.effect.HexCastingEffects
                .onFlightTick(player, danger);
        }

        private static double danger(
            net.minecraft.entity.player.EntityPlayer player,
            IHexCastingData data) {
            double radiusDanger = 0.0D;
            double radius = data.getFlightRadius();
            if (radius >= 0.0D) {
                if (player.dimension != data.getFlightDimension()) {
                    radiusDanger = 1.0D;
                } else {
                    double dx = player.posX - data.getFlightOriginX();
                    double dz = player.posZ - data.getFlightOriginZ();
                    double distance = Math.sqrt(dx * dx + dz * dz);
                    double distanceFromEdge = radius - distance;
                    if (distanceFromEdge >= DANGER_THRESHOLD_BLOCKS) {
                        radiusDanger = 0.0D;
                    } else if (distance > radius) {
                        radiusDanger = 1.0D;
                    } else {
                        radiusDanger = 1.0D
                            - distanceFromEdge / DANGER_THRESHOLD_BLOCKS;
                    }
                }
            }

            double timeDanger = 0.0D;
            int ticks = data.getFlightTicks();
            if (ticks >= 0) {
                if (ticks < DANGER_THRESHOLD_TICKS) {
                    timeDanger = 1.0D - ticks / (double) DANGER_THRESHOLD_TICKS;
                }
            }
            return Math.max(radiusDanger, timeDanger);
        }

        private static void finish(
            net.minecraft.entity.player.EntityPlayer player,
            IHexCastingData data) {
            data.setFlightActive(false);
            if (!player.capabilities.isCreativeMode
                && !player.isSpectator()) {
                player.capabilities.isFlying = false;
                player.capabilities.allowFlying = false;
                if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
                    ((net.minecraft.entity.player.EntityPlayerMP) player)
                        .sendPlayerAbilities();
                }
            }
            at.petra_k.hexcasting.common.capability.HexCapabilitySync.send(player);
            at.petra_k.hexcasting.common.effect.HexCastingEffects
                .onFlightFinish(player);
        }

        private static boolean tryStartAltiora(
            net.minecraft.entity.player.EntityPlayer player) {
            if (!(player instanceof net.minecraft.entity.player.EntityPlayerMP)
                || player.onGround || player.motionY >= 0.0D
                || player.isElytraFlying() || player.isInWater()
                || player.isRiding() || player.capabilities.isFlying) {
                return false;
            }
            IHexCastingData data = data(player);
            if (data == null || !data.isAltioraActive()) {
                return false;
            }

            // The client only asks to deploy the wings; all checks and the
            // authoritative fall-flying flag remain on the server.
            ((net.minecraft.entity.player.EntityPlayerMP) player)
                .setElytraFlying();
            player.fallDistance = 0.0F;
            return true;
        }

        private static boolean hasAltiora(
            net.minecraft.entity.player.EntityPlayer player) {
            IHexCastingData data = data(player);
            return data != null && data.isAltioraActive();
        }

        private static boolean hasFlight(
            net.minecraft.entity.player.EntityPlayer player) {
            IHexCastingData data = data(player);
            return data != null && data.isFlightActive();
        }

        private static IHexCastingData data(
            net.minecraft.entity.player.EntityPlayer player) {
            if (player == null || HexCapabilities.CASTING_DATA == null) {
                return null;
            }
            return player.getCapability(HexCapabilities.CASTING_DATA, null);
        }
    }

    /** Called by the Forge player tick bridge for the Altiora grace period. */
    public static boolean tryStartAltiora(
        net.minecraft.entity.player.EntityPlayer player) {
        return player != null && !player.world.isRemote
            && HexFlightState.tryStartAltiora(player);
    }

    /** Called by the Forge player tick bridge for the Altiora grace period. */
    public static void tickAltiora(net.minecraft.entity.player.EntityPlayer player) {
        if (player != null && !player.world.isRemote) {
            HexFlightState.tickAltiora(player);
        }
    }

    /** Called by the Forge player tick bridge for ordinary Hex flight. */
    public static void tickFlight(
        net.minecraft.entity.player.EntityPlayer player) {
        if (player != null && !player.world.isRemote) {
            HexFlightState.tickFlight(player);
        }
    }

    /** Return the upper bound of the current circle context. */
    public static final ResourceLocation CIRCLE_BOUNDS_MAX_ID =
        new ResourceLocation(HexAPI.MOD_ID, "circle/bounds/max");
    public static final HexPattern CIRCLE_BOUNDS_MAX_PATTERN =
        pattern(HexDir.WEST, "aqwqawaaqa");
    public static final HexAction CIRCLE_BOUNDS_MAX = register(
        CIRCLE_BOUNDS_MAX_ID, CIRCLE_BOUNDS_MAX_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.noSpellCircle("hexcasting.error.circle_bounds_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                at.petra_k.hexcasting.api.casting.circles.CircleExecutionState circle =
                    vm == null ? null : vm.getCircleExecutionState();
                if (circle == null) {
                    throw Mishap.noSpellCircle("hexcasting.error.circle_bounds_context");
                }
                net.minecraft.util.math.BlockPos max = circle.getGreaterCorner();
                stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(
                    max.getX() + 0.5D, max.getY() + 0.5D, max.getZ() + 0.5D)));
            }
        });

    /** Return the lower bound of the current circle context. */
    public static final ResourceLocation CIRCLE_BOUNDS_MIN_ID =
        new ResourceLocation(HexAPI.MOD_ID, "circle/bounds/min");
    public static final HexPattern CIRCLE_BOUNDS_MIN_PATTERN =
        pattern(HexDir.SOUTH_WEST, "eaqwqaewdd");
    public static final HexAction CIRCLE_BOUNDS_MIN = register(
        CIRCLE_BOUNDS_MIN_ID, CIRCLE_BOUNDS_MIN_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.noSpellCircle("hexcasting.error.circle_bounds_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                at.petra_k.hexcasting.api.casting.circles.CircleExecutionState circle =
                    vm == null ? null : vm.getCircleExecutionState();
                if (circle == null) {
                    throw Mishap.noSpellCircle("hexcasting.error.circle_bounds_context");
                }
                net.minecraft.util.math.BlockPos min = circle.getLesserCorner();
                stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(
                    min.getX() + 0.5D, min.getY() + 0.5D, min.getZ() + 0.5D)));
            }
        });

    /** Return the position of the active circle's Impetus. */
    public static final ResourceLocation CIRCLE_IMPETUS_POS_ID =
        new ResourceLocation(HexAPI.MOD_ID, "circle/impetus_pos");
    public static final HexPattern CIRCLE_IMPETUS_POS_PATTERN =
        pattern(HexDir.SOUTH_WEST, "eaqwqae");
    public static final HexAction CIRCLE_IMPETUS_POS = register(
        CIRCLE_IMPETUS_POS_ID, CIRCLE_IMPETUS_POS_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.noSpellCircle("hexcasting.error.circle_impetus_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                at.petra_k.hexcasting.api.casting.circles.CircleExecutionState circle =
                    vm == null ? null : vm.getCircleExecutionState();
                if (circle == null) {
                    throw Mishap.noSpellCircle("hexcasting.error.circle_impetus_context");
                }
                net.minecraft.util.math.BlockPos pos = circle.getImpetusPos();
                stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(
                    pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)));
            }
        });

    /** Return the active circle Impetus' facing direction as a unit vector. */
    public static final ResourceLocation CIRCLE_IMPETUS_DIR_ID =
        new ResourceLocation(HexAPI.MOD_ID, "circle/impetus_dir");
    public static final HexPattern CIRCLE_IMPETUS_DIR_PATTERN =
        pattern(HexDir.SOUTH_WEST, "eaqwqaewede");
    public static final HexAction CIRCLE_IMPETUS_DIR = register(
        CIRCLE_IMPETUS_DIR_ID, CIRCLE_IMPETUS_DIR_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.noSpellCircle("hexcasting.error.circle_impetus_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                at.petra_k.hexcasting.api.casting.circles.CircleExecutionState circle =
                    vm == null ? null : vm.getCircleExecutionState();
                if (circle == null) {
                    throw Mishap.noSpellCircle("hexcasting.error.circle_impetus_context");
                }
                net.minecraft.util.EnumFacing direction = circle.getImpetusDirection();
                net.minecraft.util.math.Vec3i vector = direction.getDirectionVec();
                stack.push(new Vec3Iota(new net.minecraft.util.math.Vec3d(
                    vector.getX(), vector.getY(), vector.getZ())));
            }
        });

    /** Set the caster's persistent pigment from a dye held in the off hand. */
    public static final ResourceLocation COLORIZE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "colorize");
    public static final HexPattern COLORIZE_PATTERN =
        pattern(HexDir.EAST, "awddwqawqwawq");
    public static final HexAction COLORIZE = register(
        COLORIZE_ID, COLORIZE_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.colorize_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.colorize_context");
                }
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                net.minecraft.item.ItemStack dye = vm.getHeldItemToOperateOn(
                    ItemColorizer::isPigment);
                if (dye == null || dye.isEmpty()) {
                    throw Mishap.badOffhandItem("hexcasting.error.colorize_dye");
                }
                IHexCastingData data = player.getCapability(at.petra_k.hexcasting.common.capability.HexCapabilities.CASTING_DATA, null);
                if (data == null) {
                    throw Mishap.invalidContext("hexcasting.error.colorize_context");
                }
                final int previousPigment = data.getPigment();
                final String previousVariant = data.getPigmentVariant();
                final UUID previousOwner = data.getPigmentOwner();
                final boolean previousInternalized = data.hasInternalizedPigment();
                final net.minecraft.item.ItemStack dyeBefore = dye.copy();
                vm.consumeMedia(MediaConstants.DUST_UNIT);
                vm.addRollbackAction(() -> {
                    data.setPigment(previousPigment);
                    data.setPigmentVariant(previousVariant, previousOwner);
                    data.setInternalizedPigment(previousInternalized);
                    at.petra_k.hexcasting.common.capability.HexCapabilityHandler
                        .savePersistent(player, data);
                    at.petra_k.hexcasting.common.capability.HexCapabilitySync.send(player);
                    MediaInventoryHelper.restoreStack(dye, dyeBefore);
                });
                data.setPigment(ItemColorizer.getPigmentColor(dye));
                data.setPigmentVariant(((ItemColorizer) dye.getItem()).getVariant(),
                    player.getUniqueID());
                data.setInternalizedPigment(true);
                at.petra_k.hexcasting.common.capability.HexCapabilityHandler
                    .savePersistent(player, data);
                at.petra_k.hexcasting.common.capability.HexCapabilitySync.send(player);
                if (!player.capabilities.isCreativeMode) {
                    dye.shrink(1);
                }
            }
        });

    /** Recipe-driven brainsweep action ported from the upstream registry. */
    public static final ResourceLocation BRAINSWEEP_ID =
        new ResourceLocation(HexAPI.MOD_ID, "brainsweep");
    public static final HexPattern BRAINSWEEP_PATTERN =
        pattern(HexDir.NORTH_EAST, "qeqwqwqwqwqeqaeqeaqeqaeqaqded");
    public static final HexAction BRAINSWEEP = register(
        BRAINSWEEP_ID, BRAINSWEEP_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.brainsweep_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.brainsweep_context");
                }
                Iota first = stack.pop();
                Iota second = stack.pop();
                EntityIota entityIota;
                Vec3Iota positionIota;
                int entityReverseIndex;
                if (first instanceof EntityIota && second instanceof Vec3Iota) {
                    entityIota = (EntityIota) first;
                    positionIota = (Vec3Iota) second;
                    entityReverseIndex = 0;
                } else if (second instanceof EntityIota && first instanceof Vec3Iota) {
                    entityIota = (EntityIota) second;
                    positionIota = (Vec3Iota) first;
                    entityReverseIndex = 1;
                } else if (first instanceof EntityIota) {
                    throw Mishap.invalidIota(second, 1, "vector");
                } else if (second instanceof EntityIota) {
                    throw Mishap.invalidIota(first, 0, "vector");
                } else if (first instanceof Vec3Iota) {
                    throw Mishap.invalidIota(second, 1, "entity");
                } else {
                    throw Mishap.invalidIota(first, 0, "entity_or_vector");
                }
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                net.minecraft.util.math.Vec3d rawPosition = positionIota.getValue();
                requireVecInRange(vm, player, rawPosition, "hexcasting.error.brainsweep_range");
                net.minecraft.entity.Entity entity = resolveEntity(entityIota, vm);
                if (!(entity instanceof net.minecraft.entity.EntityLiving)) {
                    throw Mishap.invalidIota(entityIota, entityReverseIndex,
                        "entity.mob");
                }
                net.minecraft.entity.EntityLiving living =
                    (net.minecraft.entity.EntityLiving) entity;
                // Keep the resolved mob in the Mishap context before any
                // brainsweep-specific validation can fail.  The feedback
                // phase uses it for failed-sweep damage and repeat-kill
                // behavior after the VM has rolled back its transaction.
                vm.recordMishapTarget(living);
                if (living.isDead) {
                    throw Mishap.badBrainsweep("hexcasting.error.brainsweep_mob", living);
                }
                requireEntityInRange(vm, player, living, "hexcasting.error.brainsweep_range");
                net.minecraft.util.math.BlockPos target = blockPosition(
                    vm, player, positionIota, "hexcasting.error.brainsweep_range");
                vm.recordMishapLocation(target.getX() + 0.5D, target.getY() + 0.5D,
                    target.getZ() + 0.5D,
                    player.world.provider == null
                        ? Integer.MIN_VALUE : player.world.provider.getDimension());
                requireEditPermission(vm, player, target,
                    "hexcasting.error.brainsweep_location");
                if (BrainsweepRecipes.isBrainswept(living)) {
                    throw Mishap.alreadyBrainswept(living);
                }
                net.minecraft.block.state.IBlockState input = player.world.getBlockState(target);
                BrainsweepRecipes.Match match = BrainsweepRecipes.find(input, living);
                if (match == null || match.getResult() == null) {
                    throw Mishap.badBrainsweep("hexcasting.error.brainsweep_recipe", living);
                }
                vm.consumeMedia(match.getMediaCost());
                if (!player.world.isRemote) {
                    net.minecraft.tileentity.TileEntity oldTile =
                        player.world.getTileEntity(target);
                    net.minecraft.nbt.NBTTagCompound oldTileData = null;
                    if (oldTile != null) {
                        oldTileData = oldTile.writeToNBT(new net.minecraft.nbt.NBTTagCompound());
                    }
                    final net.minecraft.util.math.BlockPos rollbackTarget = target;
                    final net.minecraft.block.state.IBlockState oldState = input;
                    final net.minecraft.nbt.NBTTagCompound rollbackTileData = oldTileData == null
                        ? null : oldTileData.copy();
                    final boolean oldNoAi = living.isAIDisabled();
                    vm.addRollbackAction(() -> {
                        player.world.setBlockState(rollbackTarget, oldState, 3);
                        net.minecraft.tileentity.TileEntity restoredTile =
                            player.world.getTileEntity(rollbackTarget);
                        if (rollbackTileData != null && restoredTile != null) {
                            restoredTile.readFromNBT(rollbackTileData.copy());
                            restoredTile.markDirty();
                        }
                        BrainsweepRecipes.unmarkBrainswept(living);
                        living.setNoAI(oldNoAi);
                    });
                    player.world.setBlockState(target, match.getResult(), 3);
                    net.minecraft.tileentity.TileEntity newTile =
                        player.world.getTileEntity(target);
                    if (oldTile != null && newTile != null
                        && oldTile.getClass() == newTile.getClass()
                        && oldTileData != null) {
                        newTile.readFromNBT(oldTileData);
                        newTile.markDirty();
                    }
                    BrainsweepRecipes.markBrainswept(living);
                    SoundEvent deathSound = brainsweepDeathSound(living);
                    if (deathSound != null) {
                        player.world.playSound(null, entity.getPosition(), deathSound,
                            net.minecraft.util.SoundCategory.AMBIENT, 0.8F, 1.0F);
                    }
                    player.world.playSound(null, entity.getPosition(),
                        net.minecraft.init.SoundEvents.ENTITY_PLAYER_LEVELUP,
                        net.minecraft.util.SoundCategory.AMBIENT, 0.5F, 0.8F);
                }
            }
        });

    private static SoundEvent brainsweepDeathSound(EntityLivingBase entity) {
        try {
            return (SoundEvent) ReflectionHelper.findMethod(EntityLivingBase.class,
                "getDeathSound", "func_184615_bR").invoke(entity);
        } catch (ReflectiveOperationException | ReflectionHelper.UnableToFindMethodException e) {
            // A creature's optional sound must not undo a successful recipe.
            return null;
        }
    }

    /** Teleport an entity by a finite displacement vector. */
    public static final ResourceLocation TELEPORT_GREAT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "teleport/great");
    public static final HexPattern TELEPORT_GREAT_PATTERN =
        pattern(HexDir.EAST, "wwwqqqwwwqqeqqwwwqqwqqdqqqqqdqq");
    public static final HexAction TELEPORT_GREAT = register(
        TELEPORT_GREAT_ID, TELEPORT_GREAT_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.teleport_great_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.teleport_great_context");
                }
                Iota deltaValue = stack.pop();
                Iota entityValue = stack.pop();
                if (!(deltaValue instanceof Vec3Iota)) {
                    throw Mishap.invalidIota(deltaValue, 0, "vector");
                }
                if (!(entityValue instanceof EntityIota)) {
                    throw Mishap.invalidIota(entityValue, 1, "entity");
                }
                Vec3Iota deltaIota = (Vec3Iota) deltaValue;
                EntityIota entityIota = (EntityIota) entityValue;
                net.minecraft.entity.Entity target = resolveEntity(entityIota, vm);
                requireEntityInRange(vm, vm.getPlayer(), target,
                    "hexcasting.error.teleport_great_range");
                if (isTeleportImmune(target)) {
                    throw Mishap.immuneEntity(target);
                }
                if (isStickyTeleporter(target)) {
                    for (net.minecraft.entity.Entity passenger
                        : new java.util.ArrayList<>(target.getPassengers())) {
                        if (isTeleportImmune(passenger)) {
                            vm.recordMishapTarget(passenger);
                            throw Mishap.immuneEntity(passenger);
                        }
                    }
                }
                net.minecraft.util.math.Vec3d delta = deltaIota.getValue();
                if (!isFiniteVector(delta)) {
                    throw Mishap.badLocation("hexcasting.error.teleport_great_position")
                        .withLocationType("out_of_world");
                }
                net.minecraft.util.math.Vec3d destination = new net.minecraft.util.math.Vec3d(
                    target.posX + delta.x, target.posY + delta.y,
                    target.posZ + delta.z);
                vm.recordMishapLocation(destination.x, destination.y, destination.z,
                    vm.getPlayer().world.provider == null
                        ? Integer.MIN_VALUE : vm.getPlayer().world.provider.getDimension());
                if (!canTeleportInDimension(vm.getPlayer().world)) {
                    throw Mishap.badLocation("hexcasting.error.teleport_great_dimension")
                        .withLocationType("bad_dimension");
                }
                if (!isVecInWorld(destination)) {
                    throw Mishap.badLocation("hexcasting.error.teleport_great_position")
                        .withLocationType("out_of_world");
                }
                if (!isVecInWorld(new net.minecraft.util.math.Vec3d(
                        destination.x, destination.y - 1.0D, destination.z))) {
                    throw Mishap.badLocation("hexcasting.error.teleport_great_position")
                        .withLocationType("too_close_to_out");
                }
                vm.consumeMedia(10L * MediaConstants.CRYSTAL_UNIT);
                if (!vm.getPlayer().world.isRemote) {
                    final EntitySnapshot targetBefore = EntitySnapshot.capture(target);
                    vm.addRollbackAction(targetBefore::restore);
                    prepareTeleport(target);
                    target.setPosition(destination.x, destination.y, destination.z);
                    if (target instanceof net.minecraft.entity.player.EntityPlayer) {
                        ((net.minecraft.entity.player.EntityPlayer) target).setPositionAndUpdate(
                            destination.x, destination.y, destination.z);
                    }
                }
            }
        });

    /** Create a media battery from a media item entity and one empty bottle. */
    public static final ResourceLocation CRAFT_BATTERY_ID =
        new ResourceLocation(HexAPI.MOD_ID, "craft/battery");
    public static final HexPattern CRAFT_BATTERY_PATTERN =
        pattern(HexDir.SOUTH_WEST, "aqqqaqwwaqqqqqeqaqqqawwqwqwqwqwqw");
    public static final HexAction CRAFT_BATTERY = register(
        CRAFT_BATTERY_ID, CRAFT_BATTERY_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.craft_battery_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.craft_battery_context");
                }
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                EntityIota entityIota = stack.pop(EntityIota.class);
                net.minecraft.entity.Entity sourceEntity = resolveEntity(entityIota, vm);
                if (!(sourceEntity instanceof net.minecraft.entity.item.EntityItem)) {
                    throw Mishap.badEntity("hexcasting.error.craft_battery_media_item")
                        .withTarget(sourceEntity);
                }
                net.minecraft.entity.item.EntityItem itemEntity =
                    (net.minecraft.entity.item.EntityItem) sourceEntity;
                requireEntityInRange(vm, player, itemEntity,
                    "hexcasting.error.craft_battery_range");
                net.minecraft.item.ItemStack source = itemEntity.getItem();
                net.minecraft.item.ItemStack bottle = vm.getHeldItemToOperateOn(
                    candidate -> CraftPhialRecipes.find(source, candidate) != null);
                CraftPhialRecipes.Match matchedCustomRecipe =
                    CraftPhialRecipes.find(source, bottle);
                if (matchedCustomRecipe == null) {
                    CraftPhialRecipes.Match expectedCustomRecipe =
                        CraftPhialRecipes.findByDroppedInput(source);
                    if (expectedCustomRecipe != null) {
                        throw Mishap.badOffhandItem(
                            "hexcasting.error.craft_battery_base",
                            player.getHeldItem(vm.getOtherHand()))
                            .withExpectedOffhandItem(
                                expectedCustomRecipe.getHeldInput());
                    }
                    bottle = vm.getHeldItemToOperateOn(candidate ->
                        candidate != null && !candidate.isEmpty()
                            && candidate.getItem() == net.minecraft.init.Items.GLASS_BOTTLE);
                }
                net.minecraft.util.EnumHand hand = vm.getHandForHeldItem(bottle);
                if (matchedCustomRecipe != null) {
                    ItemStack customHeldInput = matchedCustomRecipe.getHeldInput();
                    if (hand == null || bottle.getCount()
                        < customHeldInput.getCount()) {
                        throw Mishap.badOffhandItem("hexcasting.error.craft_battery_base");
                    }
                    requireEntityInRange(vm, player, itemEntity,
                        "hexcasting.error.craft_battery_range");
                    if (source == null || source.getCount()
                        < matchedCustomRecipe.getDroppedInput().getCount()) {
                        throw Mishap.badItem("hexcasting.error.craft_battery_media_item",
                            itemEntity);
                    }
                    final MediaInventoryHelper.EntityItemSnapshot sourceBefore =
                        MediaInventoryHelper.snapshotEntity(itemEntity);
                    final ItemStack heldBefore = bottle.copy();
                    vm.addRollbackAction(() -> {
                        sourceBefore.restore();
                        player.setHeldItem(hand, heldBefore.copy());
                    });
                    vm.consumeMedia(matchedCustomRecipe.getMediaCost());
                    ItemStack droppedInput = matchedCustomRecipe.getDroppedInput();
                    source.shrink(droppedInput.getCount());
                    itemEntity.setItem(source);
                    if (source.isEmpty()) {
                        itemEntity.setDead();
                    }
                    bottle.shrink(customHeldInput.getCount());
                    ItemStack heldRemainder = bottle;
                    ItemStack output = matchedCustomRecipe.getOutput();
                    if (heldRemainder.isEmpty()) {
                        player.setHeldItem(hand, output);
                    } else if (ItemStack.areItemsEqual(heldRemainder, output)
                        && ItemStack.areItemStackTagsEqual(heldRemainder, output)
                        && heldRemainder.getCount() + output.getCount()
                            <= heldRemainder.getMaxStackSize()) {
                        heldRemainder.grow(output.getCount());
                    } else if (!player.inventory.addItemStackToInventory(output.copy())) {
                        player.dropItem(output.copy(), false);
                    }
                    return;
                }
                if (bottle == null || bottle.isEmpty()
                    || bottle.getItem() != net.minecraft.init.Items.GLASS_BOTTLE
                    || bottle.getCount() != 1 || hand == null) {
                    throw Mishap.badOffhandItem("hexcasting.error.craft_battery_base");
                }
                if (!MediaInventoryHelper.isBatteryMediaItem(source)) {
                    throw Mishap.badItem("hexcasting.error.craft_battery_media_item",
                        itemEntity);
                }
                long sourceMedia = MediaInventoryHelper.extractMedia(
                    source, -1L, true, true);
                if (sourceMedia <= 0L) {
                    throw Mishap.badItem("hexcasting.error.craft_battery_media",
                        itemEntity);
                }
                // A survival phial is limited to the normal 64-crystal
                // capacity.  Creative players keep the complete media
                // amount, which is useful for testing and preserves the
                // old unrestricted behavior there.
                long maxBatteryMedia = player.capabilities.isCreativeMode
                    ? sourceMedia
                    : Math.min(sourceMedia,
                        at.petra_k.hexcasting.common.item.ItemMediaBattery.DEFAULT_MAX_MEDIA);
                long plannedDrain = MediaInventoryHelper.extractMediaAtMost(
                    itemEntity, maxBatteryMedia, true, true);
                if (plannedDrain <= 0L) {
                    throw Mishap.badItem("hexcasting.error.craft_battery_media",
                        itemEntity);
                }
                net.minecraft.item.ItemStack result = new net.minecraft.item.ItemStack(
                    at.petra_k.hexcasting.common.lib.HexItems.BATTERY, 1);
                at.petra_k.hexcasting.common.item.ItemMediaBattery battery =
                    at.petra_k.hexcasting.common.lib.HexItems.BATTERY;
                vm.consumeMedia(MediaConstants.CRYSTAL_UNIT);
                final MediaInventoryHelper.EntityItemSnapshot sourceBefore =
                    MediaInventoryHelper.snapshotEntity(itemEntity);
                final net.minecraft.item.ItemStack bottleBefore = bottle.copy();
                vm.addRollbackAction(() -> {
                    sourceBefore.restore();
                    player.setHeldItem(hand, bottleBefore.copy());
                });
                // Withdraw only what fits.  Media holders keep the remainder
                // on the item stack, so an over-capacity entity is not lost.
                // ItemMediaMaterial performs the exact per-item split used by
                // the modern static-media adapter: a stack of n items with b
                // media each loses floor(c / b) complete items and stores the
                // fractional remainder on one separate item.
                long drained = MediaInventoryHelper.extractMediaAtMost(
                    itemEntity, maxBatteryMedia, true, false);
                if (drained <= 0L || !player.capabilities.isCreativeMode
                    && drained > at.petra_k.hexcasting.common.item.ItemMediaBattery.DEFAULT_MAX_MEDIA) {
                    throw Mishap.badItem("hexcasting.error.craft_battery_media",
                        itemEntity);
                }
                battery.setMaxMedia(result, drained);
                battery.setMedia(result, drained);
                player.setHeldItem(hand, result);
            }
        });

    /** Package a spell list into a registered spell container item. */
    private static HexAction packagedSpellAction(
        final net.minecraft.item.Item output,
        final long mediaCost,
        final String errorKey) {
        return packagedSpellAction(
            candidate -> candidate != null && !candidate.isEmpty()
                && candidate.getItem() == output,
            mediaCost, errorKey);
    }

    private static HexAction packagedSpellAction(
        final java.util.function.Predicate<net.minecraft.item.ItemStack> outputPredicate,
        final long mediaCost,
        final String errorKey) {
        final String itemErrorKey = errorKey.replace("_context", "_item");
        final String mediaErrorKey = errorKey.replace("_context", "_media");
        return new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext(errorKey);
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext(errorKey);
                }
                // The arguments are [media item entity, program list].  The
                // list is on top of the casting stack, so pop it before the
                // entity, matching the argument order used by modern Hex.
                ListIota spell = stack.pop(ListIota.class, 0);
                EntityIota entityIota = stack.pop(EntityIota.class, 1);
                net.minecraft.entity.Entity source = resolveEntity(entityIota, vm);
                if (!(source instanceof net.minecraft.entity.item.EntityItem)) {
                    throw Mishap.badEntity(mediaErrorKey).withTarget(source);
                }
                net.minecraft.item.ItemStack target = vm.getHeldItemToOperateOn(
                    candidate -> outputPredicate.test(candidate)
                        && ItemPackagedSpell.getPackagedIotas(candidate).isEmpty());
                if (target == null || target.isEmpty() || !outputPredicate.test(target)
                    || !ItemPackagedSpell.getPackagedIotas(target).isEmpty()) {
                    throw Mishap.badOffhandItem(itemErrorKey);
                }
                net.minecraft.entity.item.EntityItem sourceEntity =
                    (net.minecraft.entity.item.EntityItem) source;
                requireEntityInRange(vm, vm.getPlayer(), sourceEntity, mediaErrorKey);
                if (!MediaInventoryHelper.isBatteryMediaEntity(sourceEntity)) {
                    throw Mishap.badItem(mediaErrorKey, sourceEntity);
                }
                long available = MediaInventoryHelper.extractMedia(
                    sourceEntity, -1L, true, true);
                if (available <= 0L) {
                    throw Mishap.badItem(mediaErrorKey, sourceEntity);
                }
                net.minecraft.entity.player.EntityPlayer otherName =
                    Mishap.findOtherPlayer(spell.getItems(), vm.getPlayer());
                if (otherName != null) {
                    throw Mishap.othersName(otherName);
                }

                // The fixed cost is paid by the casting environment.  The
                // media item itself supplies the package's stored capacity,
                // just as OpMakePackagedSpell does in 1.20.1.
                vm.consumeMedia(mediaCost);
                final MediaInventoryHelper.EntityItemSnapshot sourceBefore =
                    MediaInventoryHelper.snapshotEntity(sourceEntity);
                final net.minecraft.item.ItemStack targetBefore = target.copy();
                vm.addRollbackAction(() -> {
                    sourceBefore.restore();
                    MediaInventoryHelper.restoreStack(target, targetBefore);
                });
                long captured = MediaInventoryHelper.extractMedia(
                    sourceEntity, -1L, true, false);
                if (captured <= 0L) {
                    throw Mishap.badItem(mediaErrorKey, sourceEntity);
                }
                ItemPackagedSpell.writePackagedProgram(target, spell.getItems(), captured);
                HexPigmentSource pigment = castingPigmentSource(vm);
                if (pigment != null) {
                    ItemPackagedSpell.setPigment(target, pigment.getColor(),
                        pigment.getVariant(), pigment.getOwner());
                }
            }
        };
    }

    public static final ResourceLocation CRAFT_CYPHER_ID =
        new ResourceLocation(HexAPI.MOD_ID, "craft/cypher");
    public static final HexPattern CRAFT_CYPHER_PATTERN =
        pattern(HexDir.EAST, "waqqqqq");
    public static final HexAction CRAFT_CYPHER = register(
        CRAFT_CYPHER_ID, CRAFT_CYPHER_PATTERN,
        packagedSpellAction(
            candidate -> candidate != null && !candidate.isEmpty()
                && (candidate.getItem() == HexItems.CYPHER
                    || candidate.getItem() == HexItems.ANCIENT_CYPHER),
            MediaConstants.CRYSTAL_UNIT,
            "hexcasting.error.craft_cypher_context"));

    public static final ResourceLocation CRAFT_TRINKET_ID =
        new ResourceLocation(HexAPI.MOD_ID, "craft/trinket");
    public static final HexPattern CRAFT_TRINKET_PATTERN =
        pattern(HexDir.EAST, "wwaqqqqqeaqeaeqqqeaeq");
    public static final HexAction CRAFT_TRINKET = register(
        CRAFT_TRINKET_ID, CRAFT_TRINKET_PATTERN,
        packagedSpellAction(HexItems.TRINKET, 5L * MediaConstants.CRYSTAL_UNIT,
            "hexcasting.error.craft_trinket_context"));

    public static final ResourceLocation CRAFT_ARTIFACT_ID =
        new ResourceLocation(HexAPI.MOD_ID, "craft/artifact");
    public static final HexPattern CRAFT_ARTIFACT_PATTERN =
        pattern(HexDir.EAST,
            "wwaqqqqqeawqwqwqwqwqwwqqeadaeqqeqqeadaeqq");
    public static final HexAction CRAFT_ARTIFACT = register(
        CRAFT_ARTIFACT_ID, CRAFT_ARTIFACT_PATTERN,
        packagedSpellAction(HexItems.ARTIFACT, 10L * MediaConstants.CRYSTAL_UNIT,
            "hexcasting.error.craft_artifact_context"));

    /** Read a stored iota from the world-persistent Akashic bridge. */
    public static final ResourceLocation AKASHIC_READ_ID =
        new ResourceLocation(HexAPI.MOD_ID, "akashic/read");
    public static final HexPattern AKASHIC_READ_PATTERN =
        pattern(HexDir.WEST, "qqqwqqqqqaq");
    public static final HexAction AKASHIC_READ = register(
        AKASHIC_READ_ID, AKASHIC_READ_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.akashic_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.akashic_context");
                }
                PatternIota key = stack.pop(PatternIota.class, 0);
                Vec3Iota position = stack.pop(Vec3Iota.class, 1);
                net.minecraft.util.math.Vec3d rawPosition = position.getValue();
                vm.recordMishapLocation(rawPosition.x, rawPosition.y, rawPosition.z,
                    vm.getPlayer().world.provider == null
                        ? Integer.MIN_VALUE : vm.getPlayer().world.provider.getDimension());
                net.minecraft.util.math.BlockPos target = blockPosition(
                    vm, vm.getPlayer(), position, "hexcasting.error.akashic_read_range");
                net.minecraft.block.Block targetBlock =
                    vm.getPlayer().world.getBlockState(target).getBlock();
                if (!(targetBlock instanceof at.petra_k.hexcasting.common.block.BlockAkashicRecord)) {
                    throw Mishap.noAkashicRecord();
                }
                net.minecraft.nbt.NBTTagCompound stored =
                    ((at.petra_k.hexcasting.common.block.BlockAkashicRecord) targetBlock)
                        .lookupPattern(vm.getPlayer().world, target, key.getPattern());
                vm.consumeMedia(MediaConstants.DUST_UNIT);
                if (stored == null) {
                    stack.push(new NullIota());
                } else {
                    stack.push(HexIotaTypes.deserialize(stored));
                }
            }
        });

    /** Write an iota to the world-persistent Akashic bridge. */
    public static final ResourceLocation AKASHIC_WRITE_ID =
        new ResourceLocation(HexAPI.MOD_ID, "akashic/write");
    public static final HexPattern AKASHIC_WRITE_PATTERN =
        pattern(HexDir.EAST, "eeeweeeeede");
    public static final HexAction AKASHIC_WRITE = register(
        AKASHIC_WRITE_ID, AKASHIC_WRITE_PATTERN, new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.akashic_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm)
                throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.akashic_context");
                }
                Iota value = stack.pop();
                PatternIota key = stack.pop(PatternIota.class, 1);
                Vec3Iota position = stack.pop(Vec3Iota.class, 2);
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                requireVecInRange(vm, player, position.getValue(),
                    "hexcasting.error.akashic_write_range");
                net.minecraft.util.math.BlockPos target = blockPosition(
                    vm, player, position, "hexcasting.error.akashic_write_range");
                net.minecraft.block.Block targetBlock =
                    player.world.getBlockState(target).getBlock();
                if (!(targetBlock instanceof at.petra_k.hexcasting.common.block.BlockAkashicRecord)) {
                    throw Mishap.noAkashicRecord();
                }
                at.petra_k.hexcasting.common.block.BlockAkashicRecord record =
                    (at.petra_k.hexcasting.common.block.BlockAkashicRecord) targetBlock;
                vm.consumeMedia(MediaConstants.DUST_UNIT);
                final at.petra_k.hexcasting.common.block.BlockAkashicRecord.MappingSnapshot before =
                    record.captureMappings(player.world, target);
                vm.addRollbackAction(() -> before.restore(player.world, target));
                // Modern Hex delegates the duplicate/open-slot decision to
                // the Akashic record during the rendered spell.  A full or
                // already-used record is therefore a no-op here, rather than
                // a BAD_BLOCK Mishap that would trigger an explosion.
                if (record.addNewDatum(player.world, target, key.getPattern(), value)) {
                    player.world.playSound(null, target,
                        HexSounds.SCROLL_SCRIBBLE,
                        net.minecraft.util.SoundCategory.BLOCKS, 1.0F, 0.8F);
                }
            }
        });

    private HexActions() {
    }

    /** Restore a set of block mutations in reverse order after a failed cast. */
    private static void restoreBlockSnapshots(
        java.util.List<BlockSnapshot> snapshots) {
        for (int i = snapshots.size() - 1; i >= 0; i--) {
            snapshots.get(i).restore();
        }
    }

    private static java.util.Set<java.util.UUID> snapshotEntityIds(
        net.minecraft.world.World world) {
        java.util.Set<java.util.UUID> result = new java.util.HashSet<>();
        if (world == null) {
            return result;
        }
        for (net.minecraft.entity.Entity entity : world.loadedEntityList) {
            if (entity != null && entity.getUniqueID() != null) {
                result.add(entity.getUniqueID());
            }
        }
        return result;
    }

    private static java.util.List<net.minecraft.entity.item.EntityItem> findNewItemEntities(
        net.minecraft.world.World world, java.util.Set<java.util.UUID> existingEntities) {
        java.util.List<net.minecraft.entity.item.EntityItem> result =
            new java.util.ArrayList<>();
        if (world == null) {
            return result;
        }
        for (net.minecraft.entity.Entity entity : world.loadedEntityList) {
            if (entity instanceof net.minecraft.entity.item.EntityItem
                && entity.getUniqueID() != null
                && (existingEntities == null
                    || !existingEntities.contains(entity.getUniqueID()))) {
                result.add((net.minecraft.entity.item.EntityItem) entity);
            }
        }
        return result;
    }

    /** A 1.12 block state plus its optional block-entity NBT. */
    private static final class BlockSnapshot {
        private final net.minecraft.world.World world;
        private final net.minecraft.util.math.BlockPos position;
        private final net.minecraft.block.state.IBlockState state;
        private final net.minecraft.nbt.NBTTagCompound tileData;

        private BlockSnapshot(net.minecraft.world.World world,
                              net.minecraft.util.math.BlockPos position,
                              net.minecraft.block.state.IBlockState state,
                              net.minecraft.nbt.NBTTagCompound tileData) {
            this.world = world;
            this.position = position;
            this.state = state;
            this.tileData = tileData;
        }

        private static BlockSnapshot capture(
            net.minecraft.world.World world,
            net.minecraft.util.math.BlockPos position) {
            net.minecraft.tileentity.TileEntity tile =
                world == null ? null : world.getTileEntity(position);
            return new BlockSnapshot(
                world,
                position,
                world == null ? net.minecraft.init.Blocks.AIR.getDefaultState()
                    : world.getBlockState(position),
                tile == null ? null
                    : tile.writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
        }

        private void restore() {
            if (world == null || position == null || state == null
                || world.isRemote) {
                return;
            }
            world.setBlockState(position, state, 3);
            net.minecraft.tileentity.TileEntity tile =
                world.getTileEntity(position);
            if (tileData != null && tile != null) {
                tile.readFromNBT(tileData.copy());
                tile.markDirty();
            } else if (tileData == null && tile != null
                && !state.getBlock().hasTileEntity(state)) {
                world.removeTileEntity(position);
            }
            world.notifyBlockUpdate(position, state, state, 3);
        }
    }

    /** Restore a bounded multi-block growth operation after a failed cast. */
    private static final class BlockRegionSnapshot {
        private final java.util.List<BlockSnapshot> blocks;

        private BlockRegionSnapshot(java.util.List<BlockSnapshot> blocks) {
            this.blocks = blocks;
        }

        private static BlockRegionSnapshot capture(
            net.minecraft.world.World world,
            net.minecraft.util.math.BlockPos first,
            net.minecraft.util.math.BlockPos second) {
            java.util.List<BlockSnapshot> blocks = new java.util.ArrayList<>();
            if (world == null || first == null || second == null) {
                return new BlockRegionSnapshot(blocks);
            }
            int minX = Math.min(first.getX(), second.getX());
            int maxX = Math.max(first.getX(), second.getX());
            int minY = Math.max(0, Math.min(first.getY(), second.getY()));
            int maxY = Math.min(world.getHeight() - 1,
                Math.max(first.getY(), second.getY()));
            int minZ = Math.min(first.getZ(), second.getZ());
            int maxZ = Math.max(first.getZ(), second.getZ());
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        blocks.add(BlockSnapshot.capture(world,
                            new net.minecraft.util.math.BlockPos(x, y, z)));
                    }
                }
            }
            return new BlockRegionSnapshot(blocks);
        }

        private void restore() {
            restoreBlockSnapshots(blocks);
        }
    }

    /** Restore the mutable state changed by the greater-teleport action. */
    private static final class EntitySnapshot {
        private final net.minecraft.entity.Entity entity;
        private final double x;
        private final double y;
        private final double z;
        private final double motionX;
        private final double motionY;
        private final double motionZ;
        private final float yaw;
        private final float pitch;
        private final float fallDistance;
        private final boolean onGround;
        private final net.minecraft.entity.Entity vehicle;
        private final java.util.List<net.minecraft.entity.Entity> passengers;

        private EntitySnapshot(net.minecraft.entity.Entity entity) {
            this.entity = entity;
            this.x = entity.posX;
            this.y = entity.posY;
            this.z = entity.posZ;
            this.motionX = entity.motionX;
            this.motionY = entity.motionY;
            this.motionZ = entity.motionZ;
            this.yaw = entity.rotationYaw;
            this.pitch = entity.rotationPitch;
            this.fallDistance = entity.fallDistance;
            this.onGround = entity.onGround;
            this.vehicle = entity.getRidingEntity();
            this.passengers = new java.util.ArrayList<>(entity.getPassengers());
        }

        private static EntitySnapshot capture(net.minecraft.entity.Entity entity) {
            return new EntitySnapshot(entity);
        }

        private void restore() {
            if (entity == null || entity.isDead) {
                return;
            }
            entity.dismountRidingEntity();
            for (net.minecraft.entity.Entity passenger
                : new java.util.ArrayList<>(entity.getPassengers())) {
                passenger.dismountRidingEntity();
            }
            if (entity instanceof net.minecraft.entity.player.EntityPlayer) {
                ((net.minecraft.entity.player.EntityPlayer) entity)
                    .setPositionAndUpdate(x, y, z);
            } else {
                entity.setPosition(x, y, z);
            }
            entity.setPositionAndRotation(x, y, z, yaw, pitch);
            entity.motionX = motionX;
            entity.motionY = motionY;
            entity.motionZ = motionZ;
            entity.fallDistance = fallDistance;
            entity.onGround = onGround;
            if (vehicle != null && !vehicle.isDead) {
                entity.startRiding(vehicle, true);
            }
            for (net.minecraft.entity.Entity passenger : passengers) {
                if (passenger != null && !passenger.isDead) {
                    passenger.startRiding(entity, true);
                }
            }
        }
    }

    private static void restoreFire(net.minecraft.entity.Entity entity,
                                    int fireTicks) {
        if (entity == null || entity.isDead) {
            return;
        }
        if (fireTicks > 0) {
            entity.setFire((fireTicks + 19) / 20);
        } else {
            entity.extinguish();
        }
    }

    /** Restore only velocity for actions that do not teleport an entity. */
    private static final class MotionSnapshot {
        private final net.minecraft.entity.Entity entity;
        private final double motionX;
        private final double motionY;
        private final double motionZ;
        private final boolean velocityChanged;

        private MotionSnapshot(net.minecraft.entity.Entity entity) {
            this.entity = entity;
            this.motionX = entity.motionX;
            this.motionY = entity.motionY;
            this.motionZ = entity.motionZ;
            this.velocityChanged = entity.velocityChanged;
        }

        private static MotionSnapshot capture(net.minecraft.entity.Entity entity) {
            return new MotionSnapshot(entity);
        }

        private void restore() {
            if (entity == null || entity.isDead) {
                return;
            }
            entity.motionX = motionX;
            entity.motionY = motionY;
            entity.motionZ = motionZ;
            entity.velocityChanged = velocityChanged;
        }
    }

    /** Restore the weather timers changed by the weather actions. */
    private static final class WeatherSnapshot {
        private final net.minecraft.world.storage.WorldInfo info;
        private final boolean raining;
        private final boolean thundering;
        private final int rainTime;
        private final int thunderTime;
        private final int cleanWeatherTime;

        private WeatherSnapshot(net.minecraft.world.storage.WorldInfo info) {
            this.info = info;
            this.raining = info.isRaining();
            this.thundering = info.isThundering();
            this.rainTime = info.getRainTime();
            this.thunderTime = info.getThunderTime();
            this.cleanWeatherTime = info.getCleanWeatherTime();
        }

        private static WeatherSnapshot capture(
            net.minecraft.world.storage.WorldInfo info) {
            return new WeatherSnapshot(info);
        }

        private void restore() {
            if (info == null) {
                return;
            }
            info.setRaining(raining);
            info.setThundering(thundering);
            info.setRainTime(rainTime);
            info.setThunderTime(thunderTime);
            info.setCleanWeatherTime(cleanWeatherTime);
        }
    }

    /** Restore player flight capability and movement state after a failure. */
    private static final class FlightSnapshot {
        private final net.minecraft.entity.player.EntityPlayer player;
        private final IHexCastingData data;
        private final int flightTicks;
        private final boolean flightActive;
        private final int flightDimension;
        private final double flightOriginX;
        private final double flightOriginY;
        private final double flightOriginZ;
        private final double flightRadius;
        private final int altioraTicks;
        private final boolean altioraActive;
        private final boolean allowFlying;
        private final boolean isFlying;
        private final double motionX;
        private final double motionY;
        private final double motionZ;
        private final boolean velocityChanged;
        private final float fallDistance;

        private FlightSnapshot(net.minecraft.entity.player.EntityPlayer player) {
            this.player = player;
            this.data = player == null || HexCapabilities.CASTING_DATA == null
                ? null : player.getCapability(HexCapabilities.CASTING_DATA, null);
            this.flightTicks = data == null ? 0 : data.getFlightTicks();
            this.flightActive = data != null && data.isFlightActive();
            this.flightDimension = data == null ? 0 : data.getFlightDimension();
            this.flightOriginX = data == null ? 0.0D : data.getFlightOriginX();
            this.flightOriginY = data == null ? 0.0D : data.getFlightOriginY();
            this.flightOriginZ = data == null ? 0.0D : data.getFlightOriginZ();
            this.flightRadius = data == null ? -1.0D : data.getFlightRadius();
            this.altioraTicks = data == null ? 0 : data.getAltioraTicks();
            this.altioraActive = data != null && data.isAltioraActive();
            this.allowFlying = player != null && player.capabilities.allowFlying;
            this.isFlying = player != null && player.capabilities.isFlying;
            this.motionX = player == null ? 0.0D : player.motionX;
            this.motionY = player == null ? 0.0D : player.motionY;
            this.motionZ = player == null ? 0.0D : player.motionZ;
            this.velocityChanged = player != null && player.velocityChanged;
            this.fallDistance = player == null ? 0.0F : player.fallDistance;
        }

        private static FlightSnapshot capture(
            net.minecraft.entity.player.EntityPlayer player) {
            return new FlightSnapshot(player);
        }

        private void restore() {
            if (player == null) {
                return;
            }
            if (data != null) {
                data.setFlightActive(flightActive);
                data.setFlightTicks(flightTicks);
                data.setFlightDimension(flightDimension);
                data.setFlightOrigin(flightOriginX, flightOriginY, flightOriginZ);
                data.setFlightRadius(flightRadius);
                data.setAltioraActive(altioraActive);
                data.setAltioraTicks(altioraTicks);
            }
            player.capabilities.allowFlying = allowFlying;
            player.capabilities.isFlying = isFlying;
            player.motionX = motionX;
            player.motionY = motionY;
            player.motionZ = motionZ;
            player.velocityChanged = velocityChanged;
            player.fallDistance = fallDistance;
            if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
                ((net.minecraft.entity.player.EntityPlayerMP) player)
                    .sendPlayerAbilities();
            }
            at.petra_k.hexcasting.common.capability.HexCapabilitySync.send(player);
        }
    }

    private static boolean containsTolerant(java.util.List<Iota> values, Iota needle) {
        for (Iota value : values) {
            if (Iota.tolerates(value, needle)) {
                return true;
            }
        }
        return false;
    }

    private static HexAction compareBlockAction(final boolean strict) {
        return new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.compare_block_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                if (vm == null || vm.getPlayer() == null) {
                    throw Mishap.invalidContext("hexcasting.error.compare_block_context");
                }
                Vec3Iota first = stack.pop(Vec3Iota.class, 0);
                Vec3Iota second = stack.pop(Vec3Iota.class, 1);
                net.minecraft.entity.player.EntityPlayer player = vm.getPlayer();
                net.minecraft.util.math.BlockPos firstPos = blockPosition(
                    vm, player, first, "hexcasting.error.compare_block_range");
                net.minecraft.util.math.BlockPos secondPos = blockPosition(
                    vm, player, second, "hexcasting.error.compare_block_range");
                requireVecInRange(vm, player, new net.minecraft.util.math.Vec3d(
                    firstPos.getX() + 0.5D, firstPos.getY() + 0.5D,
                    firstPos.getZ() + 0.5D), "hexcasting.error.compare_block_range");
                requireVecInRange(vm, player, new net.minecraft.util.math.Vec3d(
                    secondPos.getX() + 0.5D, secondPos.getY() + 0.5D,
                    secondPos.getZ() + 0.5D), "hexcasting.error.compare_block_range");
                net.minecraft.block.state.IBlockState firstState = player.world
                    .getBlockState(firstPos);
                net.minecraft.block.state.IBlockState secondState = player.world
                    .getBlockState(secondPos);
                boolean matches = strict
                    ? firstState.equals(secondState)
                    : firstState.getBlock() == secondState.getBlock();
                stack.push(new BooleanIota(matches));
            }
        };
    }

    private static HexAction compareItemAction(final boolean strict) {
        return new HexAction() {
            @Override
            public void execute(CastingStack stack) throws CastingException {
                throw Mishap.invalidContext("hexcasting.error.compare_item_context");
            }

            @Override
            public void execute(CastingStack stack, CastingVM vm) throws CastingException {
                net.minecraft.item.ItemStack right = itemStack(stack.pop(), vm, 0);
                net.minecraft.item.ItemStack left = itemStack(stack.pop(), vm, 1);
                boolean matches;
                if (strict) {
                    matches = net.minecraft.item.ItemStack.areItemStacksEqual(left, right);
                } else if (left.isEmpty() || right.isEmpty()) {
                    matches = left.isEmpty() && right.isEmpty();
                } else {
                    matches = left.getItem() == right.getItem()
                        && left.getMetadata() == right.getMetadata();
                }
                stack.push(new BooleanIota(matches));
            }
        };
    }

    private static net.minecraft.item.ItemStack itemStack(Iota value, CastingVM vm,
                                                          int reverseIndex)
        throws CastingException {
        if (value instanceof ItemIota) {
            return ((ItemIota) value).getStack();
        }
        if (!(value instanceof EntityIota)) {
            throw Mishap.invalidIota(value, reverseIndex, "entity.item_holder");
        }
        net.minecraft.item.ItemStack result = entityItemIfPresent(
            value, vm, reverseIndex, "entity.item_holder");
        if (result == null || result.isEmpty()) {
            throw Mishap.invalidIota(value, reverseIndex, "entity.item_holder");
        }
        return result.copy();
    }

    private static net.minecraft.item.ItemStack findPlaceableBlockStack(
        net.minecraft.entity.player.EntityPlayer player, CastingVM vm) {
        net.minecraft.util.EnumHand otherHand = vm.getOtherHand();
        net.minecraft.item.ItemStack other = player.getHeldItem(otherHand);
        if (other != null && !other.isEmpty()
            && other.getItem() instanceof net.minecraft.item.ItemBlock) {
            return other;
        }

        // Match Hex's QUERY stack discovery: the hand opposite the focus is
        // considered first, followed by the hotbar.  The selected slot is
        // skipped when the focus is in the main hand so a staff is never
        // accidentally used as the block source.
        int anchor = vm.getCastingHand() != net.minecraft.util.EnumHand.OFF_HAND
            ? (player.inventory.currentItem + 1) % 9 : 0;
        for (int delta = 0; delta < 9; delta++) {
            int slot = (anchor + delta) % 9;
            net.minecraft.item.ItemStack candidate =
                player.inventory.getStackInSlot(slot);
            if (candidate != null && !candidate.isEmpty()
                && candidate.getItem() instanceof net.minecraft.item.ItemBlock) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * Consume the placed block using Hex's EXTRACTION order rather than the
     * stack returned by the QUERY pass.  Query and extraction intentionally
     * have different orders: this is observable when several matching block
     * stacks are present in the inventory.
     */
    private static boolean withdrawPlaceableBlock(
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.item.ItemStack expected) {
        if (player == null || expected == null || expected.isEmpty()
            || player.capabilities.isCreativeMode) {
            return true;
        }

        for (int i = player.inventory.mainInventory.size() - 1; i >= 0; i--) {
            if (i == player.inventory.currentItem) {
                continue;
            }
            net.minecraft.item.ItemStack candidate =
                player.inventory.mainInventory.get(i);
            if (sameItemAndTags(candidate, expected)) {
                candidate.shrink(1);
                return true;
            }
        }

        for (net.minecraft.item.ItemStack candidate
            : player.inventory.offHandInventory) {
            if (sameItemAndTags(candidate, expected)) {
                candidate.shrink(1);
                return true;
            }
        }

        net.minecraft.item.ItemStack selected =
            player.inventory.getCurrentItem();
        if (sameItemAndTags(selected, expected)) {
            selected.shrink(1);
            return true;
        }
        return false;
    }

    private static boolean sameItemAndTags(
        net.minecraft.item.ItemStack left, net.minecraft.item.ItemStack right) {
        return left != null && right != null && !left.isEmpty() && !right.isEmpty()
            && net.minecraft.item.ItemStack.areItemStacksEqual(left, right);
    }

    /**
     * 1.12.2 has no BlockPlaceContext.  Combine its replaceability check with
     * the placement predicate used by ItemBlock so custom blocks and collision
     * boxes are validated before the spell consumes media.
     */
    private static boolean canReplaceWithBlock(
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.util.math.BlockPos position,
        net.minecraft.item.ItemBlock blockItem,
        net.minecraft.util.EnumFacing facing) {
        if (player == null || player.world == null || position == null
            || blockItem == null || facing == null) {
            return false;
        }
        net.minecraft.block.state.IBlockState current =
            player.world.getBlockState(position);
        return current != null
            && current.getBlock().isReplaceable(player.world, position)
            && player.world.mayPlace(blockItem.getBlock(), position,
                false, facing, player);
    }

    private static boolean isAnimalEntity(net.minecraft.entity.Entity entity) {
        return entity instanceof net.minecraft.entity.passive.EntityAnimal
            || entity instanceof net.minecraft.entity.passive.EntityWaterMob;
    }

    private static boolean isLivingEntity(net.minecraft.entity.Entity entity) {
        return !(entity instanceof net.minecraft.entity.item.EntityArmorStand)
            && (entity instanceof net.minecraft.entity.EntityLivingBase
                || entity instanceof net.minecraft.entity.MultiPartEntityPart);
    }

    private static boolean isReasonablySelectable(
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.entity.Entity entity) {
        if (player == null || entity == null || entity.isDead
            || entity.world != player.world) {
            return false;
        }
        return !(entity instanceof net.minecraft.entity.player.EntityPlayer
            && ((net.minecraft.entity.player.EntityPlayer) entity).isSpectator())
            && isVecInRange(player, new net.minecraft.util.math.Vec3d(
                entity.posX, entity.posY, entity.posZ));
    }

    /**
     * Avoid the vanilla explosion edge case where a blast is centered exactly
     * on an entity's eye position and therefore misses that entity's damage
     * check.  This is the same one-microblock nudge used by modern Hex.
     */
    private static net.minecraft.util.math.Vec3d avoidExplosionEyePosition(
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.util.math.Vec3d position) {
        if (player == null || position == null) {
            return position;
        }
        final double epsilon = 0.01D;
        net.minecraft.util.math.AxisAlignedBB area =
            new net.minecraft.util.math.AxisAlignedBB(
                position.x - epsilon, position.y - epsilon, position.z - epsilon,
                position.x + epsilon, position.y + epsilon, position.z + epsilon);
        java.util.List<net.minecraft.entity.Entity> entities =
            player.world.getEntitiesWithinAABB(net.minecraft.entity.Entity.class,
                area, entity -> isReasonablySelectable(player, entity));
        for (net.minecraft.entity.Entity entity : entities) {
            net.minecraft.util.math.Vec3d eye = entity.getPositionEyes(1.0F);
            if (eye.squareDistanceTo(position) == 0.0D) {
                return position.add(new net.minecraft.util.math.Vec3d(
                    0.0D, 0.000001D, 0.0D));
            }
        }
        return position;
    }

    private static boolean isFiniteVector(net.minecraft.util.math.Vec3d vector) {
        return vector != null
            && !Double.isNaN(vector.x) && !Double.isInfinite(vector.x)
            && !Double.isNaN(vector.y) && !Double.isInfinite(vector.y)
            && !Double.isNaN(vector.z) && !Double.isInfinite(vector.z);
    }

    /** Match the modern raycast helper's zero-vector normalization behavior. */
    private static net.minecraft.util.math.Vec3d raycastEnd(
        net.minecraft.util.math.Vec3d origin,
        net.minecraft.util.math.Vec3d direction,
        double distance) {
        double length = direction.lengthVector();
        if (length < 1.0E-4D) {
            return origin;
        }
        return origin.add(direction.scale(distance / length));
    }

    private static double castingRange(
        net.minecraft.entity.player.EntityPlayer player) {
        double range = ambitRange(player);
        SentinelData.State sentinel = getActiveSentinel(player);
        if (sentinel != null) {
            double sentinelRadius = player.getEntityAttribute(HexAttributes.SENTINEL_RADIUS)
                .getAttributeValue();
            if (!Double.isNaN(sentinelRadius) && !Double.isInfinite(sentinelRadius)
                && sentinelRadius >= 0.0D) {
                double dx = sentinel.x - player.posX;
                double dy = sentinel.y - player.posY;
                double dz = sentinel.z - player.posZ;
                range = Math.max(range, Math.sqrt(dx * dx + dy * dy + dz * dz)
                    + sentinelRadius);
            }
        }
        return range;
    }

    private static double ambitRange(
        net.minecraft.entity.player.EntityPlayer player) {
        if (player != null && player.getAttributeMap()
            .getAttributeInstance(HexAttributes.AMBIT_RADIUS) != null) {
            double value = player.getEntityAttribute(HexAttributes.AMBIT_RADIUS)
                .getAttributeValue();
            if (!Double.isNaN(value) && !Double.isInfinite(value) && value >= 0.0D) {
                return value;
            }
        }
        return RAYCAST_DISTANCE;
    }

    private static SentinelData.State getActiveSentinel(
        net.minecraft.entity.player.EntityPlayer player) {
        if (player == null || player.world == null) {
            return null;
        }
        SentinelData.State state = SentinelData.get(player.world)
            .get(player.getUniqueID());
        return state != null && state.extendedRange
            && state.dimension == player.dimension ? state : null;
    }

    private static boolean isInSentinelRange(
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.util.math.Vec3d position) {
        SentinelData.State sentinel = getActiveSentinel(player);
        if (sentinel == null || player.getEntityAttribute(HexAttributes.SENTINEL_RADIUS) == null) {
            return false;
        }
        double radius = player.getEntityAttribute(HexAttributes.SENTINEL_RADIUS)
            .getAttributeValue();
        if (Double.isNaN(radius) || Double.isInfinite(radius) || radius < 0.0D) {
            return false;
        }
        double dx = position.x - sentinel.x;
        double dy = position.y - sentinel.y;
        double dz = position.z - sentinel.z;
        return dx * dx + dy * dy + dz * dz <= radius * radius + 1.0E-8D;
    }

    private static boolean isVecInRange(
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.util.math.Vec3d position) {
        if (player == null || position == null
            || Double.isNaN(position.x) || Double.isInfinite(position.x)
            || Double.isNaN(position.y) || Double.isInfinite(position.y)
            || Double.isNaN(position.z) || Double.isInfinite(position.z)) {
            return false;
        }
        if (isInSentinelRange(player, position)) {
            return position.y >= 0.0D && position.y < 256.0D
                && Math.abs(position.x) <= 30000000.0D
                && Math.abs(position.z) <= 30000000.0D
                && player.world != null
                && player.world.getWorldBorder().contains(
                    new net.minecraft.util.math.BlockPos(position.x, position.y, position.z));
        }
        double dx = position.x - player.posX;
        double dy = position.y - player.posY;
        double dz = position.z - player.posZ;
        double range = ambitRange(player);
        return dx * dx + dy * dy + dz * dz <= range * range + 1.0E-8D
            && position.y >= 0.0D && position.y < 256.0D
            && Math.abs(position.x) <= 30000000.0D
            && Math.abs(position.z) <= 30000000.0D
            && player.world != null
            && player.world.getWorldBorder().contains(
                new net.minecraft.util.math.BlockPos(position.x, position.y, position.z));
    }

    /** Check only the caster's ambit, leaving world-boundary checks separate. */
    private static boolean isWithinCastingRange(
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.util.math.Vec3d position) {
        if (player == null || position == null || !isFiniteVector(position)) {
            return false;
        }
        if (isInSentinelRange(player, position)) {
            return true;
        }
        double dx = position.x - player.posX;
        double dy = position.y - player.posY;
        double dz = position.z - player.posZ;
        double range = ambitRange(player);
        return dx * dx + dy * dy + dz * dz <= range * range + 1.0E-8D;
    }

    /** Check the 1.12 world border independently of vanilla Y/X/Z bounds. */
    private static boolean isWithinWorldBorder(
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.util.math.Vec3d position) {
        return player != null && player.world != null && position != null
            && player.world.getWorldBorder().contains(
                new net.minecraft.util.math.BlockPos(position.x, position.y, position.z));
    }

    private static boolean isVecInWorld(net.minecraft.util.math.Vec3d position) {
        if (position == null
            || Double.isNaN(position.x) || Double.isInfinite(position.x)
            || Double.isNaN(position.y) || Double.isInfinite(position.y)
            || Double.isNaN(position.z) || Double.isInfinite(position.z)) {
            return false;
        }
        return position.y >= 0.0D && position.y < 256.0D
            && Math.abs(position.x) <= 30000000.0D
            && Math.abs(position.z) <= 30000000.0D;
    }

    /** Validate a raw vector before converting it to a legacy BlockPos. */
    private static void requireFiniteWorldVector(
        CastingVM vm,
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.util.math.Vec3d position,
        String errorKey)
        throws CastingException {
        if (vm != null && player != null && position != null && isFiniteVector(position)) {
            vm.recordMishapLocation(position.x, position.y, position.z,
            player.world == null || player.world.provider == null
                    ? Integer.MIN_VALUE : player.world.provider.getDimension());
        }
        if (!isVecInWorld(position)) {
            throw Mishap.badLocation(errorKey).withLocationType("out_of_world");
        }
    }

    private static void requireVecInRange(
        CastingVM vm,
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.util.math.Vec3d position,
        String errorKey) throws CastingException {
        if (vm != null && position != null && player != null) {
            vm.recordMishapLocation(position.x, position.y, position.z,
                player.world == null || player.world.provider == null
                    ? Integer.MIN_VALUE : player.world.provider.getDimension());
        }
        if (!isVecInWorld(position)) {
            throw Mishap.badLocation(errorKey).withLocationType("out_of_world");
        }
        if (player == null || !isWithinCastingRange(player, position)) {
            throw Mishap.badLocation(errorKey).withLocationType("too_far");
        }
        if (!isWithinWorldBorder(player, position)) {
            throw Mishap.badLocation(errorKey).withLocationType("out_of_world");
        }
    }

    /**
     * Check the same edit permission used by world-mutating actions and keep
     * the result in the VM so a resulting Mishap can explain the denial.
     */
    private static boolean hasEditPermission(
        CastingVM vm,
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.util.math.BlockPos position) {
        boolean allowed = player != null && player.world != null && position != null
            && isVecInRange(player, new net.minecraft.util.math.Vec3d(
                position.getX() + 0.5D, position.getY() + 0.5D,
                position.getZ() + 0.5D))
            && player.world.isBlockModifiable(player, position)
            && player.canPlayerEdit(position, net.minecraft.util.EnumFacing.UP,
                net.minecraft.item.ItemStack.EMPTY);
        if (vm != null) {
            vm.recordMishapPermission(allowed);
        }
        return allowed;
    }

    /** Require an editable position, preserving the permission result for Mishap. */
    private static void requireEditPermission(
        CastingVM vm,
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.util.math.BlockPos position,
        String errorKey) throws CastingException {
        if (vm != null && player != null && position != null) {
            vm.recordMishapLocation(position.getX() + 0.5D,
                position.getY() + 0.5D, position.getZ() + 0.5D,
                player.world == null || player.world.provider == null
                    ? Integer.MIN_VALUE : player.world.provider.getDimension());
        }
        if (!hasEditPermission(vm, player, position)) {
            throw Mishap.permissionDenied(errorKey);
        }
    }

    private static boolean isCheapBreakable(
        net.minecraft.block.state.IBlockState state) {
        return state != null
            && state.getBlock() instanceof at.petra_k.hexcasting.common.block.BlockConjured;
    }

    /** Match Forge's distinction between tool-required and tool-free blocks. */
    private static boolean isCorrectBreakTier(
        net.minecraft.block.state.IBlockState state) {
        if (state == null || state.getBlock() == null) {
            return false;
        }
        net.minecraft.block.Block block = state.getBlock();
        String harvestTool = block.getHarvestTool(state);
        return harvestTool == null || harvestTool.isEmpty()
            || block.getHarvestLevel(state) <= HexConfig.opBreakHarvestLevel();
    }

    /** Drain a Forge fluid capability at the target before flood filling. */
    private static boolean tryDrainFluidHandler(
        net.minecraft.world.World world,
        net.minecraft.util.math.BlockPos position) {
        net.minecraftforge.fluids.capability.IFluidHandler handler =
            net.minecraftforge.fluids.FluidUtil.getFluidHandler(
                world, position, net.minecraft.util.EnumFacing.UP);
        if (handler == null) {
            return false;
        }
        boolean drainedAny = false;
        net.minecraftforge.fluids.capability.IFluidTankProperties[] tanks =
            handler.getTankProperties();
        if (tanks != null) {
            for (net.minecraftforge.fluids.capability.IFluidTankProperties tank : tanks) {
                net.minecraftforge.fluids.FluidStack contents =
                    tank == null ? null : tank.getContents();
                if (contents == null || contents.amount <= 0) {
                    continue;
                }
                net.minecraftforge.fluids.FluidStack drained =
                    handler.drain(contents, true);
                drainedAny |= drained != null && drained.amount > 0;
            }
        }
        if (!drainedAny) {
            net.minecraftforge.fluids.FluidStack drained =
                handler.drain(Integer.MAX_VALUE, true);
            drainedAny = drained != null && drained.amount > 0;
        }
        return drainedAny;
    }

    /** Fill a Forge fluid handler without awarding a bucket-use statistic. */
    private static boolean tryPlaceFluidHandler(
        net.minecraft.world.World world,
        net.minecraft.util.math.BlockPos position,
        net.minecraftforge.fluids.Fluid fluid) {
        if (fluid == null) {
            return false;
        }
        net.minecraftforge.fluids.capability.IFluidHandler handler =
            net.minecraftforge.fluids.FluidUtil.getFluidHandler(
                world, position, net.minecraft.util.EnumFacing.UP);
        if (handler == null) {
            return false;
        }
        net.minecraftforge.fluids.FluidStack requested =
            new net.minecraftforge.fluids.FluidStack(fluid, 1000);
        if (handler.fill(requested, false) <= 0) {
            return false;
        }
        return handler.fill(requested, true) > 0;
    }

    private static boolean isFluidBlock(net.minecraft.block.Block block) {
        return block instanceof net.minecraft.block.BlockLiquid
            || block instanceof net.minecraftforge.fluids.IFluidBlock;
    }

    private static boolean isFilledCauldron(
        net.minecraft.block.state.IBlockState state) {
        if (state == null || !(state.getBlock() instanceof net.minecraft.block.BlockCauldron)) {
            return false;
        }
        return state.getValue(net.minecraft.block.BlockCauldron.LEVEL) > 0;
    }

    /** Approximation of the modern WATER_PLANTS tag for 1.12 registries. */
    private static boolean isWaterPlant(
        net.minecraft.block.state.IBlockState state) {
        if (state == null) {
            return false;
        }
        net.minecraft.block.Block block = state.getBlock();
        net.minecraft.util.ResourceLocation id = block.getRegistryName();
        if (id == null) {
            return false;
        }
        String path = id.getResourcePath().toLowerCase(java.util.Locale.ROOT);
        return path.contains("kelp") || path.contains("seagrass")
            || path.contains("water_plant") || path.contains("waterplant");
    }

    private static boolean canBreakBlock(
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.util.math.BlockPos position,
        net.minecraft.block.state.IBlockState state) {
        return state != null && player != null && player.world != null
            && state.getBlock().canEntityDestroy(
                state, player.world, position, player)
            && !net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
                new net.minecraftforge.event.world.BlockEvent.BreakEvent(
                    player.world, position, state, player));
    }

    /** Forge equivalent of Hex's platform placement permission hook. */
    private static boolean isPlacingAllowed(
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.util.math.BlockPos position,
        net.minecraft.item.ItemStack stack) {
        if (player == null || player.world == null || position == null
            || stack == null || stack.isEmpty()) {
            return false;
        }
        net.minecraft.item.ItemStack previous = player.getHeldItemMainhand();
        player.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, stack.copy());
        try {
            net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event =
                net.minecraftforge.common.ForgeHooks.onRightClickBlock(
                    player, net.minecraft.util.EnumHand.MAIN_HAND, position,
                    net.minecraft.util.EnumFacing.DOWN,
                    new net.minecraft.util.math.Vec3d(
                        position.getX() + 0.5D, position.getY() + 0.5D,
                        position.getZ() + 0.5D));
            return event == null || !event.isCanceled();
        } finally {
            player.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, previous);
        }
    }

    private static void emitFluidRemovalFeedback(
        net.minecraft.world.World world,
        net.minecraft.util.math.BlockPos position) {
        world.spawnParticle(net.minecraft.util.EnumParticleTypes.SMOKE_NORMAL,
            position.getX() + 0.5D, position.getY() + 0.5D,
            position.getZ() + 0.5D, 0.0D, 0.05D, 0.0D, 2);
    }

    /** Compatibility equivalent of Hex's cannot_teleport entity tag. */
    private static boolean isTeleportImmune(net.minecraft.entity.Entity entity) {
        if (entity == null) {
            return true;
        }
        net.minecraft.util.ResourceLocation id =
            net.minecraft.entity.EntityList.getKey(entity);
        if (id == null) {
            return false;
        }
        String namespace = id.getResourceDomain();
        String path = id.getResourcePath();
        if ("minecraft".equals(namespace)) {
            return "ender_crystal".equals(path)
                || "item_frame".equals(path)
                || "painting".equals(path)
                || "leash_knot".equals(path)
                || "marker".equals(path)
                || "fishing_bobber".equals(path)
                || "fishing_hook".equals(path)
                || "ender_dragon".equals(path)
                || "wither".equals(path);
        }
        // Forge's optional boss tags cannot be queried by the 1.12 runtime;
        // accept the conventional boss entity id suffix used by backports
        // while leaving ordinary mod entities teleportable.
        return path.endsWith("_boss") || path.endsWith("_boss_entity");
    }

    private static boolean canTeleportInDimension(net.minecraft.world.World world) {
        return world != null && world.provider != null
            && HexConfig.canTeleportInDimension(
                world.provider.getDimension(),
                world.provider.getDimensionType().getName(),
                world.provider.getClass().getName());
    }

    /** Compatibility equivalent of Hex's sticky_teleporters entity tag. */
    private static boolean isStickyTeleporter(net.minecraft.entity.Entity entity) {
        net.minecraft.util.ResourceLocation id = entity == null
            ? null : net.minecraft.entity.EntityList.getKey(entity);
        if (id == null || !"minecraft".equals(id.getResourceDomain())) {
            return false;
        }
        String path = id.getResourcePath();
        return "pig".equals(path) || "horse".equals(path)
            || "skeleton_horse".equals(path) || "zombie_horse".equals(path)
            || "mule".equals(path) || "donkey".equals(path)
            || "llama".equals(path) || "trader_llama".equals(path)
            || "strider".equals(path);
    }

    /** Detach riders only when the target is not a sticky teleporter. */
    private static void prepareTeleport(net.minecraft.entity.Entity target) {
        target.dismountRidingEntity();
        if (isStickyTeleporter(target)) {
            return;
        }
        for (net.minecraft.entity.Entity passenger
            : new java.util.ArrayList<>(target.getPassengers())) {
            passenger.dismountRidingEntity();
        }
    }

    public static void requireEntityInRange(
        CastingVM vm,
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.entity.Entity entity,
        String errorKey) throws CastingException {
        if (vm != null) {
            vm.recordMishapTarget(entity);
        }
        if (player == null || entity == null) {
            throw Mishap.badEntity(errorKey);
        }
        if (entity.world != player.world
            || !isVecInRange(player, new net.minecraft.util.math.Vec3d(
                entity.posX, entity.posY, entity.posZ))) {
            throw Mishap.entityTooFar(entity);
        }
    }

    private static boolean tryIgnitionItem(
        net.minecraft.entity.player.EntityPlayer player,
        net.minecraft.util.math.BlockPos position,
        net.minecraft.item.Item item) {
        if (!isPlacingAllowed(player, position,
            new net.minecraft.item.ItemStack(item))) {
            return false;
        }
        net.minecraft.item.ItemStack previous = player.getHeldItemMainhand();
        net.minecraft.item.ItemStack ignition = new net.minecraft.item.ItemStack(item);
        player.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, ignition);
        try {
            return item.onItemUse(player, player.world, position,
                net.minecraft.util.EnumHand.MAIN_HAND,
                net.minecraft.util.EnumFacing.UP, 0.5F, 0.5F, 0.5F)
                == net.minecraft.util.EnumActionResult.SUCCESS;
        } finally {
            player.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, previous);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static boolean extinguishBlock(
        net.minecraft.world.World world,
        net.minecraft.util.math.BlockPos position) {
        net.minecraft.block.state.IBlockState state = world.getBlockState(position);
        net.minecraft.block.Block block = state.getBlock();
        if (block == net.minecraft.init.Blocks.FIRE
            || block instanceof net.minecraft.block.BlockFire
            || block == net.minecraft.init.Blocks.PORTAL) {
            world.setBlockToAir(position);
            return true;
        }

        net.minecraft.util.ResourceLocation id = block.getRegistryName();
        String path = id == null ? "" : id.getResourcePath();
        if (!path.contains("campfire") && !path.contains("candle")) {
            return false;
        }
        for (net.minecraft.block.properties.IProperty<?> property
            : state.getPropertyKeys()) {
            if (!"lit".equals(property.getName())
                || property.getValueClass() != Boolean.class
                || !Boolean.TRUE.equals(state.getValue(property))) {
                continue;
            }
            world.setBlockState(position,
                state.withProperty((net.minecraft.block.properties.IProperty) property,
                    Boolean.FALSE), 3);
            return true;
        }
        return false;
    }

    public static void touch() {
        // Referencing a static field forces class initialization and registry population.
        if (DUPLICATE == null || SWAP == null || ADD == null || NOT == null
            || EMPTY_LIST == null || SINGLETON == null || SPLAT == null
            || EQUALITY == null || TYPE_EQUALITY == null || COERCE_TO_BOOL == null
            || BOOL_IF == null || GREATER == null || LESS == null || GREATER_EQ == null
            || LESS_EQ == null || APPEND == null || UNAPPEND == null || INDEX == null
            || REVERSE == null || LAST_N_LIST == null || RAYCAST == null || RAYCAST_AXIS == null
            || GET_CASTER == null || ENTITY_HEIGHT == null || ENTITY_POS_EYE == null
            || ENTITY_POS_FOOT == null || GET_ENTITY_LOOK == null || GET_ENTITY_VELOCITY == null
            || BREAK_BLOCK == null || EXPLODE == null || EXPLODE_FIRE == null || SUMMON_RAIN == null || DISPEL_RAIN == null || BEEP == null || ADD_MOTION == null || IGNITE == null || EXTINGUISH == null || RAYCAST_ENTITY == null || COMPARE_ENTITY == null || GET_MEDIA == null || HALT == null || BLINK == null || BRAINSWEEP == null) {
            throw new IllegalStateException("Hex action registry failed to initialize");
        }
    }

    private static boolean isVariantItem(net.minecraft.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return stack.getItem() instanceof ItemHexFocus
            || stack.getItem() instanceof ItemSpellbook
            || stack.getItem() instanceof ItemPackagedSpell;
    }

    private static int getVariant(net.minecraft.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        if (stack.getItem() instanceof ItemHexFocus) {
            return ItemHexFocus.getVariant(stack);
        }
        if (stack.getItem() instanceof ItemSpellbook) {
            return ItemSpellbook.getVariant(stack);
        }
        if (stack.getItem() instanceof ItemPackagedSpell) {
            return ItemPackagedSpell.getVariant(stack);
        }
        return 0;
    }

    private static void setVariant(net.minecraft.item.ItemStack stack, int variant) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        if (stack.getItem() instanceof ItemHexFocus) {
            ItemHexFocus.setVariant(stack, variant);
        } else if (stack.getItem() instanceof ItemSpellbook) {
            ItemSpellbook.setVariant(stack, variant);
        } else if (stack.getItem() instanceof ItemPackagedSpell) {
            ItemPackagedSpell.setVariant(stack, variant);
        }
    }

    private static void cycleVariant(net.minecraft.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        if (stack.getItem() instanceof ItemHexFocus) {
            setVariant(stack, (ItemHexFocus.getVariant(stack) + 1) % ItemHexFocus.VARIANT_COUNT);
        } else if (stack.getItem() instanceof ItemSpellbook) {
            ItemSpellbook.cycleVariant(stack);
        } else if (stack.getItem() instanceof ItemPackagedSpell) {
            ItemPackagedSpell.cycleVariant(stack);
        }
    }

    public static net.minecraft.entity.Entity resolveEntity(EntityIota entityIota, CastingVM vm)
        throws CastingException {
        if (entityIota == null) {
            throw Mishap.invalidValue("hexcasting.error.entity_data_expected");
        }
        net.minecraft.entity.Entity entity = entityIota.getEntity();
        net.minecraft.entity.player.EntityPlayer player = vm == null
            ? null : vm.getPlayer();
        net.minecraft.world.World currentWorld = player == null ? null : player.world;
        if (currentWorld == null && vm != null
            && vm.getMediaHolder() instanceof at.petra_k.hexcasting.common.block.TileEntityImpetus) {
            currentWorld = ((at.petra_k.hexcasting.common.block.TileEntityImpetus)
                vm.getMediaHolder()).getWorld();
        }

        // Entity Iotas are serialized between individual staff patterns.  The
        // live reference may therefore belong to a previous world instance
        // even though the UUID still identifies the entity in the current
        // world.  Never operate on that stale reference.
        boolean liveInCurrentWorld = entity != null && !entity.isDead
            && entity.world != null
            && (currentWorld == null || entity.world == currentWorld);
        if (!liveInCurrentWorld && currentWorld != null) {
            for (net.minecraft.entity.Entity candidate : currentWorld.loadedEntityList) {
                if (entityIota.getUuid().equals(candidate.getUniqueID())) {
                    entity = candidate.isDead || candidate.world != currentWorld
                        ? null : candidate;
                    break;
                }
            }
        }
        if (entity == null || entity.isDead || entity.world == null
            || currentWorld != null && entity.world != currentWorld) {
            throw Mishap.badEntity("hexcasting.error.entity_unavailable");
        }
        if (vm != null) {
            vm.recordMishapTarget(entity);
        }
        return entity;
    }

    private static HexAction register(ResourceLocation id, HexPattern pattern, HexAction action) {
        return HexActionRegistry.register(id, pattern, action);
    }

    private static int requireRoundedInteger(DoubleIota value) throws CastingException {
        double raw = value.getValue();
        if (Double.isNaN(raw) || Double.isInfinite(raw)) {
            throw Mishap.invalidIota(value, 0, "int");
        }
        long rounded = Math.round(raw);
        if (Math.abs(raw - rounded) > DoubleIota.TOLERANCE) {
            throw Mishap.invalidIota(value, 0, "int");
        }
        if (rounded <= Integer.MIN_VALUE) {
            return Integer.MIN_VALUE;
        }
        if (rounded >= Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return (int) rounded;
    }

    private static int requireInteger(DoubleIota value, int maxInclusive) throws CastingException {
        return requireInteger(value, maxInclusive, 0);
    }

    private static int requireInteger(DoubleIota value, int maxInclusive,
                                      int reverseIndex) throws CastingException {
        double raw = value.getValue();
        long rounded = Math.round(raw);
        if (Double.isNaN(raw) || Double.isInfinite(raw)
            || Math.abs(raw - rounded) > DoubleIota.TOLERANCE
            || rounded < 0L || rounded > maxInclusive
            || rounded > Integer.MAX_VALUE) {
            throw Mishap.invalidIota(value, reverseIndex,
                "int.positive.less.equal", maxInclusive);
        }
        return (int) rounded;
    }

    private static int requireListIndex(DoubleIota value, int size,
                                        int reverseIndex) throws CastingException {
        double raw = value.getValue();
        long rounded = Math.round(raw);
        if (Double.isNaN(raw) || Double.isInfinite(raw)
            || Math.abs(raw - rounded) > DoubleIota.TOLERANCE
            || rounded < 0L || rounded >= size
            || rounded > Integer.MAX_VALUE) {
            throw Mishap.invalidIota(value, reverseIndex,
                "int.positive.less.equal", Math.max(0, size));
        }
        return (int) rounded;
    }

    private static int requireSignedInteger(DoubleIota value, int maxAbs) throws CastingException {
        double raw = value.getValue();
        long rounded = Math.round(raw);
        if (Double.isNaN(raw) || Double.isInfinite(raw)
            || Math.abs(raw - rounded) > DoubleIota.TOLERANCE
            || rounded < -maxAbs || rounded > maxAbs) {
            throw Mishap.invalidIota(value, 0, "int.between", -maxAbs, maxAbs);
        }
        return (int) rounded;
    }

    private static double requirePositiveFlightArgument(DoubleIota value)
        throws CastingException {
        double raw = value.getValue();
        if (Double.isNaN(raw) || Double.isInfinite(raw) || raw <= 0.0D) {
            throw Mishap.invalidIota(value, 0, "double.positive");
        }
        return raw;
    }

    private static long flightCost(DoubleIota amountIota, boolean minimumOneUnit,
                                   int reverseIndex)
        throws CastingException {
        double amount = amountIota.getValue();
        double rawCost = amount * 2.0D * MediaConstants.DUST_UNIT;
        if (Double.isNaN(rawCost) || Double.isInfinite(rawCost)
            || rawCost > Long.MAX_VALUE) {
            throw Mishap.invalidIota(amountIota, reverseIndex, "double.positive");
        }
        long rounded = Math.round(rawCost);
        return minimumOneUnit
            ? Math.max(2L * MediaConstants.DUST_UNIT, rounded) : rounded;
    }

    private static net.minecraft.entity.player.EntityPlayer requireFlightTarget(
        EntityIota entityIota, CastingVM vm) throws CastingException {
        return requireFlightTarget(entityIota, vm, 0);
    }

    private static net.minecraft.entity.player.EntityPlayer requireFlightTarget(
        EntityIota entityIota, CastingVM vm, int reverseIndex) throws CastingException {
        net.minecraft.entity.Entity entity = resolveEntity(entityIota, vm);
        if (!(entity instanceof net.minecraft.entity.player.EntityPlayer)) {
            throw Mishap.invalidIota(entityIota, reverseIndex, "entity.player");
        }
        net.minecraft.entity.player.EntityPlayer target =
            (net.minecraft.entity.player.EntityPlayer) entity;
        requireEntityInRange(vm, vm.getPlayer(), target,
            "hexcasting.error.flight_range");
        return target;
    }

    private static HexPattern pattern(HexDir start, HexAngle... angles) {
        return new HexPattern(start, Arrays.asList(angles));
    }

    /**
     * Parse the same keyboard notation used by Hex Casting's 1.20.1 source.
     * The six keys form the relative-turn wheel: w/e/d/s/a/q.
     */
    private static HexPattern pattern(HexDir start, String angleChars) {
        HexAngle[] angles = new HexAngle[angleChars.length()];
        for (int i = 0; i < angleChars.length(); i++) {
            switch (angleChars.charAt(i)) {
                case 'w':
                    angles[i] = HexAngle.FORWARD;
                    break;
                case 'e':
                    angles[i] = HexAngle.RIGHT;
                    break;
                case 'd':
                    angles[i] = HexAngle.RIGHT_BACK;
                    break;
                case 's':
                    angles[i] = HexAngle.BACK;
                    break;
                case 'a':
                    angles[i] = HexAngle.LEFT_BACK;
                    break;
                case 'q':
                    angles[i] = HexAngle.LEFT;
                    break;
                default:
                    throw new IllegalArgumentException("Unknown Hex angle character: "
                        + angleChars.charAt(i));
            }
        }
        return pattern(start, angles);
    }
}
