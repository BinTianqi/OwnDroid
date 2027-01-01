package com.bintianqi.owndroid

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.os.Build.VERSION
import android.os.UserHandle
import android.os.UserManager
import com.bintianqi.owndroid.utils.NotificationType
import com.bintianqi.owndroid.utils.NotificationUtils
import com.bintianqi.owndroid.utils.ShortcutUtils
import com.bintianqi.owndroid.utils.formatDate
import com.bintianqi.owndroid.utils.getPrivilegeStatus
import com.bintianqi.owndroid.utils.handlePrivilegeChange
import com.bintianqi.owndroid.utils.popToast
import com.bintianqi.owndroid.utils.retrieveNetworkLogs
import com.bintianqi.owndroid.utils.retrieveSecurityLogs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class Receiver : DeviceAdminReceiver() {
    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        super.onProfileProvisioningComplete(context, intent)
        context.popToast(R.string.create_work_profile_success)
    }

    override fun onNetworkLogsAvailable(
        context: Context, intent: Intent, batchToken: Long, networkLogsCount: Int
    ) {
        super.onNetworkLogsAvailable(context, intent, batchToken, networkLogsCount)
        if (VERSION.SDK_INT >= 26) {
            retrieveNetworkLogs(context.applicationContext as MyApplication, batchToken)
        }
    }

    override fun onSecurityLogsAvailable(context: Context, intent: Intent) {
        super.onSecurityLogsAvailable(context, intent)
        retrieveSecurityLogs(context.applicationContext as MyApplication)
    }

    override fun onPasswordChanged(context: Context, intent: Intent, userHandle: UserHandle) {
        super.onPasswordChanged(context, intent, userHandle)
        sendUserRelatedNotification(context, userHandle, NotificationType.PasswordChanged)
    }

    override fun onUserAdded(context: Context, intent: Intent, addedUser: UserHandle) {
        super.onUserAdded(context, intent, addedUser)
        sendUserRelatedNotification(context, addedUser, NotificationType.UserAdded)
    }

    override fun onUserStarted(context: Context, intent: Intent, startedUser: UserHandle) {
        super.onUserStarted(context, intent, startedUser)
        sendUserRelatedNotification(context, startedUser, NotificationType.UserStarted)
    }

    override fun onUserSwitched(context: Context, intent: Intent, switchedUser: UserHandle) {
        super.onUserSwitched(context, intent, switchedUser)
        sendUserRelatedNotification(context, switchedUser, NotificationType.UserSwitched)
    }

    override fun onUserStopped(context: Context, intent: Intent, stoppedUser: UserHandle) {
        super.onUserStopped(context, intent, stoppedUser)
        sendUserRelatedNotification(context, stoppedUser, NotificationType.UserStopped)
    }

    override fun onUserRemoved(context: Context, intent: Intent, removedUser: UserHandle) {
        super.onUserRemoved(context, intent, removedUser)
        sendUserRelatedNotification(context, removedUser, NotificationType.UserRemoved)
        val um = context.getSystemService(Context.USER_SERVICE) as UserManager
        ShortcutUtils.disableUserOperationShortcuts(
            context, um.getSerialNumberForUser(removedUser).toInt()
        )
    }

    override fun onBugreportShared(context: Context, intent: Intent, hash: String) {
        super.onBugreportShared(context, intent, hash)
        NotificationUtils.notifyEvent(
            context, getSr(context), NotificationType.BugReportShared, "SHA-256 hash: $hash"
        )
    }

    override fun onBugreportSharingDeclined(context: Context, intent: Intent) {
        super.onBugreportSharingDeclined(context, intent)
        NotificationUtils.notifyEvent(context, getSr(context), NotificationType.BugReportSharingDeclined, "")
    }

    override fun onBugreportFailed(context: Context, intent: Intent, failureCode: Int) {
        super.onBugreportFailed(context, intent, failureCode)
        val message = when (failureCode) {
            BUGREPORT_FAILURE_FAILED_COMPLETING -> R.string.bug_report_failure_failed_completing
            BUGREPORT_FAILURE_FILE_NO_LONGER_AVAILABLE -> R.string.bug_report_failure_no_longer_available
            else -> R.string.place_holder
        }
        NotificationUtils.notifyEvent(
            context, getSr(context), NotificationType.BugReportFailed, context.getString(message)
        )
    }

    override fun onSystemUpdatePending(context: Context, intent: Intent, receivedTime: Long) {
        super.onSystemUpdatePending(context, intent, receivedTime)
        val text = context.getString(R.string.received_time) + ": " + formatDate(receivedTime)
        NotificationUtils.notifyEvent(
            context, getSr(context), NotificationType.SystemUpdatePending, text
        )
    }

    private fun sendUserRelatedNotification(
        context: Context, userHandle: UserHandle, type: NotificationType
    ) {
        val um = context.getSystemService(Context.USER_SERVICE) as UserManager
        val serial = um.getSerialNumberForUser(userHandle)
        val text = context.getString(R.string.serial_number) + ": $serial"
        NotificationUtils.notifyEvent(context, getSr(context), type, text)
    }

    override fun onLockTaskModeEntering(context: Context, intent: Intent, pkg: String) {
        super.onLockTaskModeEntering(context, intent, pkg)
        MyDhizukuService.notifyLockTask(true, pkg)
    }

    override fun onLockTaskModeExiting(context: Context, intent: Intent) {
        super.onLockTaskModeExiting(context, intent)
        MyDhizukuService.notifyLockTask(false, null)
        LockTaskService.exitEventChannel.trySend(true)
    }

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        val cs = CoroutineScope(Dispatchers.IO)
        cs.launch {
            // Sometimes the system falsely triggers this, and the DO is not really activated
            delay(1000)
            val container = (context.applicationContext as MyApplication).container
            container.privilegeHelper.safeDpmCall {
                val state = getPrivilegeStatus(dpm, dar, container.privilegeHelper.dhizuku)
                container.privilegeState.value = state
                handlePrivilegeChange(
                    context, state, container.privilegeHelper, container.settingsRepo
                )
            }
        }
    }

    companion object {
        fun getSr(context: Context) =
            (context.applicationContext as MyApplication).container.settingsRepo
    }
}
