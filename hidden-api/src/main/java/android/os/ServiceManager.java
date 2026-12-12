package android.os;

import androidx.annotation.Keep;

/**
 * Compile-time stub. At runtime, android.os.ServiceManager from the framework is used.
 * This must be a class: a static method of an interface is desugared into a ServiceManager$-CC
 * class that only exists in this APK, so callers would run this stub instead of the framework.
 */
@Keep
public final class ServiceManager {
    public static IBinder getService(String name) {
        throw new UnsupportedOperationException();
    }
}
