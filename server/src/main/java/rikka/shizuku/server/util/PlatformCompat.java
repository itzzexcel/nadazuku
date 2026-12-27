package rikka.shizuku.server.util;

import android.content.pm.IPackageManager;
import android.content.pm.PackageInfo;
import android.content.pm.ParceledListSlice;
import android.content.pm.UserInfo;
import android.os.Build;
import android.os.IUserManager;
import android.util.ArraySet;
import android.util.Log;

import androidx.annotation.NonNull;

import java.lang.reflect.InvocationTargetException;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import rikka.hidden.compat.PackageManagerApis;
import rikka.hidden.compat.UserManagerApis;
import rikka.hidden.compat.util.SystemServiceBinder;

/**
 * Hidden APIs whose signature changed in Android 17 and that hidden-compat 4.4.0 still calls the old way.
 * <p>
 * hidden-compat swallows the resulting NoSuchMethodError, so without this the server silently sees
 * no apps at all, and no user other than 0.
 */
public class PlatformCompat {

    private static final String TAG = "PlatformCompat";

    // Through SystemServiceBinder so that calls made in the manager app also go through the server.
    private static final SystemServiceBinder<IPackageManager> PACKAGE_MANAGER =
            new SystemServiceBinder<>("package", IPackageManager.Stub::asInterface);
    private static final SystemServiceBinder<IUserManager> USER_MANAGER =
            new SystemServiceBinder<>("user", IUserManager.Stub::asInterface);

    private PlatformCompat() {
    }

    /**
     * Android 17 returns PackageInfoList instead of ParceledListSlice. The return type is part of the
     * method reference in the bytecode, so the method has to be looked up by its parameters.
     */
    @SuppressWarnings("unchecked")
    @NonNull
    public static List<PackageInfo> getInstalledPackages(long flags, int userId) throws Throwable {
        ParceledListSlice<PackageInfo> slice;
        if (Build.VERSION.SDK_INT >= 37) {
            try {
                slice = (ParceledListSlice<PackageInfo>) IPackageManager.class
                        .getMethod("getInstalledPackages", long.class, int.class)
                        .invoke(PACKAGE_MANAGER.get(), flags, userId);
            } catch (InvocationTargetException e) {
                throw e.getCause() != null ? e.getCause() : e;
            }
        } else {
            slice = PackageManagerApis.getInstalledPackages(flags, userId);
        }
        List<PackageInfo> list = slice != null ? slice.getList() : null;
        return list != null ? list : Collections.emptyList();
    }

    @NonNull
    public static List<PackageInfo> getInstalledPackagesNoThrow(long flags, int userId) {
        try {
            return getInstalledPackages(flags, userId);
        } catch (Throwable tr) {
            Log.w(TAG, "getInstalledPackages for user " + userId, tr);
            return Collections.emptyList();
        }
    }

    /** Android 17 only has getUsers(boolean excludeDying). */
    @NonNull
    public static List<UserInfo> getUsers() throws Throwable {
        try {
            return UserManagerApis.getUsers(true, true, true);
        } catch (NoSuchMethodError e) {
            return USER_MANAGER.get().getUsers(true);
        }
    }

    @NonNull
    public static Collection<Integer> getUserIdsNoThrow() {
        Set<Integer> result = new ArraySet<>();
        try {
            for (UserInfo user : getUsers()) {
                result.add(user.id);
            }
        } catch (Throwable tr) {
            Log.w(TAG, "getUsers", tr);
            result.add(0);
        }
        return result;
    }
}
