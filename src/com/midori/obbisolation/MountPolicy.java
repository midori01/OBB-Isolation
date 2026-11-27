package com.midori.obbisolation;

/** Storage-only policy: the package installation app-op is never changed. */
final class MountPolicy {
    private MountPolicy() {}

    static boolean shouldRestrict(int mode, int installerMode, int uid,
                                  boolean holdsPrivilegedInstallPermission) {
        // Android allocates app IDs within each user's 100000-UID range.
        int appId = uid % 100000;
        return uid >= 0 && appId >= 10000 && appId <= 19999
                && mode == installerMode && !holdsPrivilegedInstallPermission;
    }
}
