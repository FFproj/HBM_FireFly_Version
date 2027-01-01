package org.ffp.hbm1201machine.common.ror;

import java.util.Locale;

/**
 * Old {@code api.hbm.redstoneoverradio.IRORInteractive}: named functions that change state.
 *
 * <p>Wire format is the old one: {@code name!param1:param2}. The controller torch prepends
 * {@link #PREFIX_FUNCTION} before calling {@link #runRORFunction}, so a keypad command such as
 * {@code setrods!50} arrives here as {@code FUN:setrods} with {@code ["50"]}.</p>
 */
public interface IRORInteractive extends IRORInfo {

    String NAME_SEPARATOR = "!";
    String PARAM_SEPARATOR = ":";

    String EX_NULL = "Exception: Null Command";
    String EX_NAME = "Exception: Multiple Name Separators";
    String EX_FORMAT = "Exception: Parameter in Invalid Format";

    /** Runs a function on the component. Returns are unused for now. */
    String runRORFunction(String name, String[] params);

    /** Extracts the command name from a full command string, lower-cased. */
    static String getCommand(String input) {
        if (input == null || input.isEmpty()) throw new RORFunctionException(EX_NULL);
        String[] parts = input.split(NAME_SEPARATOR);
        if (parts.length <= 0 || parts.length > 2) throw new RORFunctionException(EX_NAME);
        if (parts[0].isEmpty()) throw new RORFunctionException(EX_NULL);
        return parts[0].toLowerCase(Locale.US);
    }

    /** Extracts the parameter list from a full command string. */
    static String[] getParams(String input) {
        if (input == null || input.isEmpty()) throw new RORFunctionException(EX_NULL);
        String[] parts = input.split(NAME_SEPARATOR);
        if (parts.length <= 0 || parts.length > 2) throw new RORFunctionException(EX_NAME);
        if (parts.length == 1) return new String[0];
        return parts[1].split(PARAM_SEPARATOR);
    }

    static int parseInt(String val) {
        return parseInt(val, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    static int parseInt(String val, int min, int max) {
        int result;
        try {
            result = Integer.parseInt(val);
        } catch (Exception first) {
            try {
                result = (int) Math.round(Double.parseDouble(val));
            } catch (Exception second) {
                throw new RORFunctionException(EX_FORMAT);
            }
        }
        if (result < min || result > max) throw new RORFunctionException(EX_FORMAT);
        return result;
    }

    static long parseLong(String val, long min, long max) {
        long result;
        try {
            result = Long.parseLong(val);
        } catch (Exception first) {
            try {
                result = Math.round(Double.parseDouble(val));
            } catch (Exception second) {
                throw new RORFunctionException(EX_FORMAT);
            }
        }
        if (result < min || result > max) throw new RORFunctionException(EX_FORMAT);
        return result;
    }
}
