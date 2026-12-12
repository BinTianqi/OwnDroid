package com.bintianqi.owndroid

import android.app.admin.IDevicePolicyManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.ServiceManager
import android.util.Log
import androidx.annotation.Keep
import com.bintianqi.owndroid.utils.ACTIVATE_DEVICE_OWNER_COMMAND
import kotlin.system.exitProcess

@Keep
class ActivationService : IActivationService.Stub() {
    override fun execute(command: String): Bundle? {
        if (!checkUid()) return null
        return runCommand(command)
    }

    override fun activateDeviceOwner(): Bundle? {
        if (!checkUid()) return null
        return activateDeviceOwnerAsShell()
    }

    /** Used by Shizuku */
    override fun destroy() {
        exitProcess(0)
    }
}

/**
 * Activates device owner in a process that Shizuku starts with `app_process`, so it runs as
 * shell or root. Prints what `dpm` said and exits with its exit code.
 *
 * This is not a Shizuku user service. On some MediaTek ROMs, `LoadedApk.makeApplication` calls
 * `Application.getProcessName()` without a null check. It is null in the process Shizuku's
 * user service starter creates, so the starter crashes before loading [ActivationService], and
 * Shizuku never reports it.
 */
@Keep
object ActivationMain {
    @JvmStatic
    fun main(args: Array<String>) {
        if (!checkUid()) {
            System.err.println("Must run as shell or root")
            exitProcess(1)
        }
        val result = activateDeviceOwnerAsShell()
        if (result == null) {
            System.err.println("Failed to run dpm")
            exitProcess(1)
        }
        print(result.getString("output", ""))
        System.err.print(result.getString("error", ""))
        System.out.flush()
        System.err.flush()
        exitProcess(result.getInt("code", 1))
    }
}

private const val TAG = "ActivationService"

private fun checkUid(): Boolean {
    val uid = Process.myUid()
    return uid == 0 || uid == 2000
}

private fun runCommand(command: String): Bundle? {
    try {
        val bundle = Bundle()
        val process = Runtime.getRuntime().exec(command)
        val exitCode = process.waitFor()
        bundle.putInt("code", exitCode)
        bundle.putString("output",  process.inputStream.readBytes().decodeToString())
        bundle.putString("error", process.errorStream.readBytes().decodeToString())
        return bundle
    } catch(e: Exception) {
        Log.e(TAG, null, e)
        return null
    }
}

private fun activateDeviceOwnerAsShell(): Bundle? {
    var bypassed = false
    Log.d(TAG, "Trying to bypass restriction")
    val getProc = Runtime.getRuntime().exec("settings get secure user_setup_complete")
    val getOutput = getProc.inputStream.readBytes().decodeToString()
    if (getOutput == "1" || getOutput == "1\n") {
        val putProc = Runtime.getRuntime().exec("settings put secure user_setup_complete 0")
        val exitCode = putProc.waitFor()
        Log.d(TAG, "Setting user_setup_complete, exit code $exitCode")
        bypassed = exitCode == 0
    } else {
        Log.w(TAG, "Get user_setup_complete, expected 1, actual $getOutput")
    }

    if (bypassed) forceUpdateSetupComplete()

    Log.d(TAG, "Setting device owner")
    val setOwnerResult = runCommand(ACTIVATE_DEVICE_OWNER_COMMAND)

    if (bypassed) {
        Log.d(TAG, "Restoring user_setup_complete")
        val putProc = Runtime.getRuntime().exec("settings put secure user_setup_complete 1")
        putProc.waitFor()
        forceUpdateSetupComplete()
    }
    return setOwnerResult
}

private fun forceUpdateSetupComplete() {
    try {
        Log.d(TAG, "Trying to force update DPMS state")
        val binder = ServiceManager.getService(Context.DEVICE_POLICY_SERVICE)
        val dpm = IDevicePolicyManager.Stub.asInterface(binder)
        if (Build.VERSION.SDK_INT >= 31) {
            dpm.forceUpdateUserSetupComplete(0)
        } else {
            dpm.forceUpdateUserSetupComplete()
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to force update DPMS state", e)
    }
}
