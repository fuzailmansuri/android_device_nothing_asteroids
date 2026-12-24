/*
 * Copyright (C) 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.qualcomm.qti;

import android.app.ActivityThread;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Log;
import android.util.SparseIntArray;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * The Nothing Camera looks up this class by name and asks it for short processor boosts: when it
 * opens, takes a photo, changes the lens or mode, zooms, and starts or stops a video.
 *
 * Only the Nothing Camera can use it. Every boost ends by itself: a request without an end is
 * refused and none lasts longer than {@link #MAX_DURATION_MS}. The perf HAL is called on a thread
 * of its own, so a slow, missing or refusing HAL never holds up the camera.
 */
public class Performance {

    private static final String TAG = "CameraBoost";

    private static final String CAMERA_PACKAGE = "com.nothing.camera";

    private static final String DESCRIPTOR = "vendor.qti.hardware.perf2.IPerf";
    private static final String SERVICE = DESCRIPTOR + "/default";
    // int perfLockAcquire(int handle, int duration, int[] boosts, int[] {tid, pid})
    private static final int TRANSACTION_PERF_LOCK_ACQUIRE = IBinder.FIRST_CALL_TRANSACTION + 10;
    // void perfLockRelease(int handle, int[] {tid, pid})
    private static final int TRANSACTION_PERF_LOCK_RELEASE = IBinder.FIRST_CALL_TRANSACTION + 12;

    private static final int REQUEST_FAILED = -1;
    private static final int REQUEST_SUCCEEDED = 0;

    // The longest boost the Nothing Camera asks for, while it processes a photo.
    private static final int MAX_DURATION_MS = 6000;

    private static final AtomicInteger sNextId = new AtomicInteger(1);
    // Our id to the handle of the HAL, for boosts that still run. Only used on the worker thread.
    private static final SparseIntArray sHandles = new SparseIntArray();
    private static Handler sWorker;

    private volatile int mLastId = REQUEST_FAILED;

    public int perfLockAcquire(int duration, int... list) {
        if (duration <= 0 || list == null || list.length < 2 || !isNothingCamera()) {
            return REQUEST_FAILED;
        }
        final int id = sNextId.getAndIncrement();
        final int time = Math.min(duration, MAX_DURATION_MS);
        final int tid = Process.myTid();
        mLastId = id;
        getWorker().post(() -> acquire(id, time, list, tid));
        return id;
    }

    public int perfLockRelease() {
        return perfLockReleaseHandler(mLastId);
    }

    public int perfLockReleaseHandler(int id) {
        if (id <= 0 || !isNothingCamera()) {
            return REQUEST_FAILED;
        }
        final int tid = Process.myTid();
        getWorker().post(() -> release(id, tid));
        return REQUEST_SUCCEEDED;
    }

    private static boolean isNothingCamera() {
        return CAMERA_PACKAGE.equals(ActivityThread.currentPackageName());
    }

    private static synchronized Handler getWorker() {
        if (sWorker == null) {
            final HandlerThread thread =
                    new HandlerThread(TAG, Process.THREAD_PRIORITY_DISPLAY);
            thread.start();
            sWorker = new Handler(thread.getLooper());
        }
        return sWorker;
    }

    private static void acquire(int id, int duration, int[] list, int tid) {
        final Parcel data = Parcel.obtain();
        final Parcel reply = Parcel.obtain();
        try {
            final IBinder hal = ServiceManager.checkService(SERVICE);
            if (hal == null) {
                return;
            }
            data.writeInterfaceToken(DESCRIPTOR);
            data.writeInt(0);
            data.writeInt(duration);
            data.writeIntArray(list);
            data.writeIntArray(new int[] {tid, Process.myPid()});
            hal.transact(TRANSACTION_PERF_LOCK_ACQUIRE, data, reply, 0);
            reply.readException();
            final int handle = reply.readInt();
            if (handle > 0) {
                sHandles.put(id, handle);
                // The HAL ends it on time, after that the handle may belong to somebody else.
                getWorker().postDelayed(() -> sHandles.delete(id), duration);
            }
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "Boost failed", e);
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    private static void release(int id, int tid) {
        final int handle = sHandles.get(id, 0);
        if (handle <= 0) {
            return;
        }
        sHandles.delete(id);
        final Parcel data = Parcel.obtain();
        final Parcel reply = Parcel.obtain();
        try {
            final IBinder hal = ServiceManager.checkService(SERVICE);
            if (hal == null) {
                return;
            }
            data.writeInterfaceToken(DESCRIPTOR);
            data.writeInt(handle);
            data.writeIntArray(new int[] {tid, Process.myPid()});
            hal.transact(TRANSACTION_PERF_LOCK_RELEASE, data, reply, 0);
            reply.readException();
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "Ending a boost failed", e);
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    // The app gives up on the whole class when one of these is missing. It doesn't need them.

    public int perfHint(int hint, String userDataStr, int userData1, int userData2) {
        return REQUEST_FAILED;
    }

    public int perfHintRelease() {
        return REQUEST_FAILED;
    }

    public int perfHintAcqRel(int handle, int hint, String pkgName, int duration, int hintType,
            int numArgs, int... list) {
        return REQUEST_FAILED;
    }

    public int perfHintRenew(int handle, int hint, String pkgName, int duration, int hintType,
            int numArgs, int... list) {
        return REQUEST_FAILED;
    }

    public int perfLockAcqAndRelease(int handle, int duration, int numArgs, int reserveNumArgs,
            int... list) {
        return REQUEST_FAILED;
    }

    public void perfEvent(int eventId, String pkgName, int numArgs, int... list) {
    }

    public String perfSyncRequest(int opcode) {
        return "";
    }

    public int perfGetFeedback(int req, String pkgName) {
        return REQUEST_FAILED;
    }

    public int perfGetFeedbackExtn(int req, String pkgName, int numArgs, int... list) {
        return REQUEST_FAILED;
    }

    public String perfGetProp(String propName, String defaultVal) {
        return defaultVal;
    }

    public int perfIOPrefetchStart(int pid, String pkgName, String codePath) {
        return REQUEST_FAILED;
    }

    public int perfIOPrefetchStop() {
        return REQUEST_FAILED;
    }
}
