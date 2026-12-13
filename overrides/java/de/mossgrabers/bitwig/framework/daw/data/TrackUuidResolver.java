// Written by PUSHdriver project maintainers.
// Licensed under the same terms as the containing project.
package de.mossgrabers.bitwig.framework.daw.data;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.UUID;

/**
 * Extracts Bitwig's internal persistent channel UUID from a bank Track proxy.
 *
 * This deliberately uses undocumented Bitwig implementation details. It is
 * isolated here so incompatibilities can be detected and handled explicitly.
 */
public final class TrackUuidResolver
{
    private TrackUuidResolver ()
    {
        // Utility class.
    }


    /**
     * Resolve the UUID from a Bitwig API Track proxy.
     *
     * @param trackProxy The actual Track object returned by a track bank
     * @return The full UUID string, or null if the internal structure is not
     *         exactly what this resolver expects
     */
    public static String resolve (final Object trackProxy)
    {
        if (trackProxy == null)
            return null;

        try
        {
            final Method getTarget = trackProxy.getClass ().getMethod ("getTarget");
            if (getTarget.getParameterCount () != 0)
                return null;

            final Object target = getTarget.invoke (trackProxy);
            if (target == null)
                return null;

            Method uuidMethod = null;
            for (final Method method: target.getClass ().getMethods ())
            {
                if (method.getParameterCount () != 0 || Modifier.isStatic (method.getModifiers ()) || method.getReturnType () != UUID.class)
                    continue;

                // Ambiguity is treated as unsupported rather than guessing.
                if (uuidMethod != null)
                    return null;
                uuidMethod = method;
            }

            if (uuidMethod == null)
                return null;

            final Object value = uuidMethod.invoke (target);
            return value instanceof UUID ? ((UUID) value).toString () : null;
        }
        catch (final ReflectiveOperationException | SecurityException | RuntimeException ex)
        {
            // Fail closed. Never substitute a positional index here.
            return null;
        }
    }
}
