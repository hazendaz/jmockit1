/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package mockit.internal.util;

import static mockit.internal.util.Utilities.sameInstance;

import edu.umd.cs.findbugs.annotations.NonNull;
import edu.umd.cs.findbugs.annotations.Nullable;

/**
 * The Class ObjectMethods.
 */
public final class ObjectMethods {
    /**
     * Instantiates a new object methods.
     */
    private ObjectMethods() {
    }

    /**
     * Object identity.
     *
     * @param obj
     *            the obj
     *
     * @return the string
     */
    @NonNull
    public static String objectIdentity(@NonNull Object obj) {
        return obj.getClass().getName() + '@' + Integer.toHexString(System.identityHashCode(obj));
    }

    /**
     * Evaluate override.
     *
     * @param obj
     *            the obj
     * @param methodNameAndDesc
     *            the method name and desc
     * @param args
     *            the args
     *
     * @return the object
     */
    @Nullable
    public static Object evaluateOverride(@NonNull Object obj, @NonNull String methodNameAndDesc,
            @NonNull Object[] args) {
        if ("equals(Ljava/lang/Object;)Z".equals(methodNameAndDesc)) {
            return sameInstance(obj, args[0]);
        }
        if ("hashCode()I".equals(methodNameAndDesc)) {
            return System.identityHashCode(obj);
        }
        if ("toString()Ljava/lang/String;".equals(methodNameAndDesc)) {
            return objectIdentity(obj);
        }
        if (args.length == 1 && methodNameAndDesc.startsWith("compareTo(L") && methodNameAndDesc.endsWith(";)I")
                && obj instanceof Comparable<?>) {
            Object arg = args[0];

            if (sameInstance(obj, arg)) {
                return 0;
            }

            return System.identityHashCode(obj) > System.identityHashCode(arg) ? 1 : -1;
        }

        return null;
    }

    /**
     * Is method from object.
     *
     * @param name
     *            the name
     * @param desc
     *            the desc
     *
     * @return true, if successful
     */
    public static boolean isMethodFromObject(@NonNull String name, @NonNull String desc) {
        return ("equals".equals(name) && "(Ljava/lang/Object;)Z".equals(desc))
                || ("hashCode".equals(name) && "()I".equals(desc))
                || ("toString".equals(name) && "()Ljava/lang/String;".equals(desc))
                || ("finalize".equals(name) && "()V".equals(desc));
    }
}
