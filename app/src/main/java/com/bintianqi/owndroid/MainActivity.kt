package com.bintianqi.owndroid

import android.Manifest
import android.content.BroadcastReceiver
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.bintianqi.owndroid.feature.applications.AppChooserViewModel
import com.bintianqi.owndroid.ui.ConfirmTextButton
import com.bintianqi.owndroid.ui.NavTransition
import com.bintianqi.owndroid.ui.navigation.Destination
import com.bintianqi.owndroid.ui.navigation.OverlaySceneStrategy
import com.bintianqi.owndroid.ui.navigation.myEntryProvider
import com.bintianqi.owndroid.ui.navigation.rememberSharedViewModelStoreNavEntryDecorator
import com.bintianqi.owndroid.ui.screen.AppLockDialog
import com.bintianqi.owndroid.ui.theme.OwnDroidTheme
import com.bintianqi.owndroid.utils.DhizukuError
import com.bintianqi.owndroid.utils.popToast
import com.bintianqi.owndroid.utils.registerPackageRemovedReceiver
import com.bintianqi.owndroid.utils.viewModelFactory
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    lateinit var appChooserVm: AppChooserViewModel
    lateinit var packageRemoveReceiver: BroadcastReceiver

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val context = this
        val myApp = (application as MyApplication)
        val settingsRepo = myApp.container.settingsRepo
        if (
            Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            val launcher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        appChooserVm = viewModels<AppChooserViewModel>(
            factoryProducer = {
                viewModelFactory { AppChooserViewModel(myApp, myApp.container.privilegeHelper) }
            }
        ).value
        if (
            myApp.container.privilegeState.value.work &&
            !settingsRepo.data.privilege.managedProfileActivated
        ) {
            myApp.container.privilegeHelper.dpm.setProfileEnabled(
                myApp.container.privilegeHelper.dar
            )
            settingsRepo.update {
                it.privilege.managedProfileActivated = true
            }
            context.popToast(R.string.work_profile_activated)
        }
        lifecycleScope.launch {
            while (true) {
                val text = myApp.container.toastChannel.channel.receive()
                context.popToast(text)
            }
        }
        setContent {
            val dhizukuError by myApp.container.dhizukuErrorState.collectAsState()
            var appLockDialog by rememberSaveable { mutableStateOf(false) }
            val theme by myApp.container.themeState.collectAsState()
            OwnDroidTheme(theme) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                )
                val backstack = rememberNavBackStack(Destination.Home)
                LaunchedEffect(Unit) {
                    if (!myApp.container.privilegeState.value.activated) {
                        backstack.add(Destination.WorkingModes(false))
                        while (backstack.size > 1) backstack.removeFirstOrNull()
                    }
                }
                val blurMod = if (appLockDialog) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(10.dp)
                    else Modifier.alpha(0F)
                } else Modifier
                val getEntry = remember {
                    myEntryProvider(backstack, appChooserVm, myApp.container)
                }
                NavDisplay(
                    backstack, blurMod,
                    onBack = {
                        backstack.removeLastOrNull()
                    },
                    sceneStrategies = listOf(OverlaySceneStrategy()),
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberSharedViewModelStoreNavEntryDecorator()
                    ),
                    transitionSpec = {
                        NavTransition.transition
                    },
                    popTransitionSpec = {
                        NavTransition.popTransition
                    },
                    predictivePopTransitionSpec = {
                        NavTransition.popTransition
                    }
                ) {
                    getEntry(it as Destination) as NavEntry<NavKey>
                }
                if (dhizukuError != null) DhizukuErrorDialog(
                    dhizukuError!!, {
                        myApp.container.dhizukuErrorState.value = null
                    }, {
                        myApp.container.dhizukuErrorState.value = null
                        settingsRepo.update { it.privilege.dhizuku = false }
                        backstack += Destination.WorkingModes(false)
                        repeat(backstack.size - 1) {
                            backstack.removeFirstOrNull()
                        }
                    }
                )
                val lifecycleOwner = LocalLifecycleOwner.current
                if (appLockDialog) {
                    AppLockDialog(
                        myApp.container.settingsRepo.data.appLock,
                        onSucceed = { appLockDialog = false },
                        onDismiss = { moveTaskToBack(true) }
                    )
                }
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (
                            (settingsRepo.data.appLock.isActive()) &&
                            (event == Lifecycle.Event.ON_CREATE ||
                                    (event == Lifecycle.Event.ON_RESUME &&
                                            settingsRepo.data.appLock.lockWhenLeaving))
                        ) {
                            appLockDialog = true
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        packageRemoveReceiver = registerPackageRemovedReceiver(this) {
            appChooserVm.onPackageRemoved(it)
        }
    }

    override fun onPause() {
        super.onPause()
        unregisterReceiver(packageRemoveReceiver)
    }
}

@Composable
private fun DhizukuErrorDialog(error: DhizukuError, onClose: () -> Unit, onDisable: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        confirmButton = {
            Button(onDisable) {
                Text(stringResource(R.string.disable))
            }
        },
        dismissButton = {
            ConfirmTextButton(onClick = onClose)
        },
        title = { Text(stringResource(R.string.error)) },
        text = {
            val text = stringResource(
                when (error) {
                    DhizukuError.Init -> R.string.failed_to_init_dhizuku
                    DhizukuError.Permission -> R.string.dhizuku_permission_not_granted
                    else -> R.string.failed_to_init_dhizuku
                }
            )
            Text(text)
        },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    )
}
