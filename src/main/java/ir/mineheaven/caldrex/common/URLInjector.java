
package ir.mineheaven.caldrex.common;

import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Collection;

public abstract class URLInjector {
    private final URLClassLoader classLoader;

    protected URLInjector(URLClassLoader classLoader) {
        this.classLoader = classLoader;
    }

    public static URLInjector forClassLoader(URLClassLoader classLoader) {
        if (ReflectionAddUrlMethod.isAvailable()) {
            return new ReflectionAddUrlMethod(classLoader);
        } else {
            return UnsafeUrlInjector.isAvailable() ? new UnsafeUrlInjector(classLoader) : FailedInjector.INSTANCE;
        }
    }

    private static void throwInjectionFailure(Throwable cause) {
        throw new UnsupportedOperationException("Caldrex is unable to inject into the plugin URLClassLoader.\nYou may be able to fix this problem by adding the following command-line argument directly after the 'java' command in your start script: \n'--add-opens java.base/java.lang=ALL-UNNAMED'", cause);
    }

    public abstract void addUrl(URL url);

    private static class FailedInjector extends URLInjector {
        private static final FailedInjector INSTANCE = new FailedInjector();

        private FailedInjector() {
            super(null);
        }

        public void addUrl(URL url) {
            URLInjector.throwInjectionFailure((Throwable) null);
        }
    }

    private static class ReflectionAddUrlMethod extends URLInjector {
        private static final Method ADD_URL_METHOD;

        static {
            Method addUrlMethod;
            try {
                addUrlMethod = URLClassLoader.class.getDeclaredMethod("addURL", URL.class);
                addUrlMethod.setAccessible(true);
            } catch (Exception exception) {
                addUrlMethod = null;
            }

            ADD_URL_METHOD = addUrlMethod;
        }

        private ReflectionAddUrlMethod(URLClassLoader classLoader) {
            super(classLoader);
        }

        private static boolean isAvailable() {
            return ADD_URL_METHOD != null;
        }

        public void addUrl(URL url) {
            try {
                ADD_URL_METHOD.invoke(super.classLoader, url);
            } catch (ReflectiveOperationException exception) {
                URLInjector.throwInjectionFailure(exception);
            }

        }
    }

    private static class UnsafeUrlInjector extends URLInjector {
        private static final Unsafe UNSAFE;

        static {
            Unsafe unsafe;
            try {
                Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
                unsafeField.setAccessible(true);
                unsafe = (Unsafe) unsafeField.get(null);
            } catch (Throwable throwable) {
                unsafe = null;
            }

            UNSAFE = unsafe;
        }

        private final Collection<URL> unopenedUrls;
        private final Collection<URL> pathUrls;

        private UnsafeUrlInjector(URLClassLoader classLoader) {
            super(classLoader);

            Collection unopened;
            Collection path;
            try {
                Object urlClassPath = readField(URLClassLoader.class, classLoader, "ucp");
                unopened = (Collection) readField(urlClassPath.getClass(), urlClassPath, "unopenedUrls");
                path = (Collection) readField(urlClassPath.getClass(), urlClassPath, "path");
            } catch (Throwable throwable) {
                unopened = null;
                path = null;
            }

            this.unopenedUrls = unopened;
            this.pathUrls = path;
        }

        private static boolean isAvailable() {
            return UNSAFE != null;
        }

        private static Object readField(Class<?> type, Object instance, String fieldName) {
            try {
                Field field = type.getDeclaredField(fieldName);
                long offset = UNSAFE.objectFieldOffset(field);
                return UNSAFE.getObject(instance, offset);
            } catch (NoSuchFieldException exception) {
                throw new RuntimeException(exception);
            }
        }

        public void addUrl(URL url) {
            if (this.unopenedUrls == null || this.pathUrls == null) {
                URLInjector.throwInjectionFailure(new NullPointerException("unopenedURLs or pathURLs"));
            }

            synchronized (this.unopenedUrls) {
                this.unopenedUrls.add(url);
                this.pathUrls.add(url);
            }
        }
    }
}
