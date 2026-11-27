package com.midori.obbisolation;

public final class MountPolicyTest {
    public static void main(String[] args) {
        int installer = 2;
        require(MountPolicy.shouldRestrict(installer, installer, 10439, false), "ordinary installer");
        require(MountPolicy.shouldRestrict(installer, installer, 1010439, false), "secondary user");
        require(MountPolicy.shouldRestrict(installer, installer, 10000, false), "first app UID");
        require(MountPolicy.shouldRestrict(installer, installer, 19999, false), "last app UID");
        require(!MountPolicy.shouldRestrict(installer, installer, 10439, true), "privileged installer");
        require(!MountPolicy.shouldRestrict(installer, installer, 1000, false), "system UID");
        require(!MountPolicy.shouldRestrict(installer, installer, 101000, false), "secondary-user system UID");
        require(!MountPolicy.shouldRestrict(installer, installer, 99000, false), "isolated UID");
        require(!MountPolicy.shouldRestrict(installer, installer, 20000, false), "SDK sandbox UID");
        require(!MountPolicy.shouldRestrict(installer, installer, -1, false), "invalid UID");
        for (int mode : new int[]{0, 1, 3, 4, 5, 6, 99}) {
            require(!MountPolicy.shouldRestrict(mode, installer, 10439, false), "unrelated mount mode " + mode);
        }
        System.out.println("PASS: ordinary/multi-user apps, privileged/system/isolated UIDs, unrelated modes");
    }
    private static void require(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
    }
}
