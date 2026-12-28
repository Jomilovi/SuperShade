package com.supershade.shizuku;

import android.content.Context;
import androidx.annotation.Keep;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

@Keep
public class ShadeCommanderService extends IShadeCommander.Stub {

    private final Context context;

    @Keep
    public ShadeCommanderService() {
        this.context = null;
    }

    @Keep
    public ShadeCommanderService(Context context) {
        this.context = context;
    }

    /**
     * Enciende o apaga la zona Wi-Fi con el servicio de anclaje del sistema.
     * Android 11+; este proceso corre como "shell", que tiene TETHER_PRIVILEGED.
     */
    @Override
    public boolean setHotspot(boolean enabled) {
        if (context == null) return false;
        try {
            Context shell = context.createPackageContext("com.android.shell", 0);
            Object manager = shell.getSystemService("tethering");
            if (manager == null) return false;
            Class<?> type = Class.forName("android.net.TetheringManager");
            final int wifi = 0; // TETHERING_WIFI
            if (!enabled) {
                type.getMethod("stopTethering", int.class).invoke(manager, wifi);
                return true;
            }
            Class<?> callbackType = Class.forName("android.net.TetheringManager$StartTetheringCallback");
            final CountDownLatch done = new CountDownLatch(1);
            final boolean[] started = {false};
            Object callback = Proxy.newProxyInstance(
                    callbackType.getClassLoader(),
                    new Class<?>[]{callbackType},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "onTetheringStarted":
                                started[0] = true;
                                done.countDown();
                                return null;
                            case "onTetheringFailed":
                                done.countDown();
                                return null;
                            case "hashCode":
                                return System.identityHashCode(proxy);
                            case "equals":
                                return proxy == args[0];
                            case "toString":
                                return "StartTetheringCallback";
                            default:
                                return null;
                        }
                    });
            Executor direct = Runnable::run;
            type.getMethod("startTethering", int.class, Executor.class, callbackType)
                    .invoke(manager, wifi, direct, callback);
            return done.await(8, TimeUnit.SECONDS) && started[0];
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean exec(String[] cmd) {
        try {
            Process process = new ProcessBuilder(cmd).start();
            try {
                return process.waitFor() == 0;
            } finally {
                process.getInputStream().close();
                process.getErrorStream().close();
                process.getOutputStream().close();
                process.destroy();
            }
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public String execForOutput(String[] cmd) {
        try {
            Process process = new ProcessBuilder(cmd).start();
            try {
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    if (sb.length() > 0) sb.append("\n");
                    sb.append(line);
                }
                return sb.toString().trim();
            } finally {
                process.getInputStream().close();
                process.getErrorStream().close();
                process.getOutputStream().close();
                process.destroy();
            }
        } catch (Exception e) {
            return "";
        }
    }

    public void destroy() {
        System.exit(0);
    }
}
