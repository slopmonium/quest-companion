package net.slopmonium.questcompanion.core.concurrent;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;

/**
 * Wraps a port implementation so every call runs through a {@link TaskRunner}.
 * Keeps threading out of both the adapters (which can assume they are on the game thread)
 * and the web layer (which can call ports from any thread).
 */
public final class ThreadConfinement {

    private ThreadConfinement() {
    }

    public static <T> T confine(Class<T> portType, T target, TaskRunner runner) {
        if (!portType.isInterface() || !java.lang.reflect.Modifier.isPublic(portType.getModifiers())) {
            throw new IllegalArgumentException(portType + " must be a public interface");
        }
        Object proxy = Proxy.newProxyInstance(portType.getClassLoader(), new Class<?>[]{portType}, (self, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return method.invoke(target, args);
            }
            return runner.call(() -> {
                try {
                    return method.invoke(target, args);
                } catch (InvocationTargetException e) {
                    Throwable cause = e.getCause();
                    if (cause instanceof RuntimeException re) throw re;
                    if (cause instanceof Error err) throw err;
                    throw new IllegalStateException(cause);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            });
        });
        return portType.cast(proxy);
    }
}
