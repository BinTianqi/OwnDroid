[简体中文](docs/Readme-zh_CN.md) | [繁體中文](docs/Readme-zh_TW.md) | [日本語](docs/Readme-ja.md) | [Español](docs/Readme-es.md)

# OwnDroid

Use Android's DevicePolicyManager API to manage your device.

## Download

- [IzzyOnDroid F-Droid Repository](https://apt.izzysoft.de/fdroid/index/apk/com.bintianqi.owndroid)
- [Releases on GitHub](https://github.com/BinTianqi/OwnDroid/releases)

> [!NOTE]
> ColorOS users should download testkey version from releases on GitHub

## Features

- System: disable camera, disable screenshot, master volume mute, disable USB signal, lock task mode, wipe data...
- Network: add/modify/delete Wi-Fi, network stats, network logging...
- Applications: suspend/hide app, block app uninstallation, grant/revoke permissions, clear app storage, install/uninstall app...
- User restriction: disable SMS, disable outgoing call, disable bluetooth, disable NFC, disable USB file transfer, disable app installing/uninstalling...
- Users: user information, create/start/switch/stop/delete user...
- Password and keyguard: reset password, set screen timeout...

## Working modes

- Device owner (recommended)

  Activating methods:
  - Shizuku
  - Dhizuku
  - Root
  - ADB shell command `dpm set-device-owner com.bintianqi.owndroid/.Receiver`
- [Dhizuku](https://github.com/iamr0s/Dhizuku)
- Work profile

## FAQ

### Already some accounts on the device

```text
java.lang.IllegalStateException: Not allowed to set the device owner because there are already some accounts on the device
```

Since v8.4, OwnDroid will try to bypass this restriction automatically when activating device owner using Shizuku or root.

If you still see this error, you can try to freeze the accounts' holder apps, or delete those accounts.

### Already several users on the device

```text
java.lang.IllegalStateException: Not allowed to set the device owner because there are already several users on the device
```

Solution: Delete secondary users, including work profile, private space and app cloning.

### Device owner is already set

```text
java.lang.IllegalStateException: Trying to set the device owner (com.bintianqi.owndroid/.Receiver), but device owner (xxx) is already set.
```

Only one device owner can exist on a device. Please deactivate the existing device owner first.

### MIUI & HyperOS

```text
java.lang.SecurityException: Neither user 2000 nor current process has android.permission.MANAGE_DEVICE_ADMINS.
```

Solutions:
- Enable `USB debugging (Security setting)` in developer options.
- Or execute activating command in root shell.

### ColorOS

```text
java.lang.IllegalStateException: Unexpected @ProvisioningPreCondition
```

Solution: Use OwnDroid testkey version

The testkey and signed versions differ only in their signatures. There is no functional difference between them.

### Samsung

```text
user limit reached
```

Samsung restricts Android's multiple users feature. There is currently no solution.

### Create work profile / user

- On most devices, creating work profile is not allowed by the system when the device owner exist, because the system add `no_add_managed_profile` user restriction when a device owner is set.
- Device owner can't modify user restrictions set by the system.

Given the limitations, there are two approaches to achieve device owner and work profile co-existence.

#### Bypass

When the work profile exists, you can activate OwnDroid's device owner mode via Shizuku, it will automatically try to bypass this limitation.

#### Disable user restrictions

When the device owner exists, you can disable these restrictions by executing the following commands in adb shell.

```shell
pm set-user-restriction no_add_user 0
pm set-user-restriction no_add_managed_profile 0
pm set-user-restriction no_add_private_profile 0
pm set-user-restriction no_add_clone_profile 0
```

It only works when you run these commands in a rooted adb shell.

Some systems disable the feature of adding users in Android settings once a device owner is set.
You have to create users in OwnDroid. Or if you have root, run the above command in adb shell to remove that restriction.

#### Known issues

- The system may silently delete the user you just created during reboot.
- The device owner and the work profile owner can't be the same app, or the device owner will lose its privilege, or even get silently uninstalled during reboot.

Tip: You can create a work profile without profile owner app via ADB shell command `pm create-user --profileOf 0 --managed "User name"`

You should bypass the restrictions at your own risk.
These bypassing methods aren't officially supported by Android. It may work now, but Android can change its behavior at any time.

## For advanced users

### API

OwnDroid provides an Intent-based API. You need to set the API key in settings and enable the API. The numbers in brackets represent the minimum Android version required.

- HIDE(package: String)
- UNHIDE(package: String)
- SUSPEND(package: String) (7)
- UNSUSPEND(package: String) (7)
- DISABLE_METERED_DATA(package: String) (9)
- ENABLE_METERED_DATA(package: String) (9)
- DISABLE_USER_CONTROL(package: String) (11)
- ENABLE_USER_CONTROL(package: String) (11)
- BLOCK_UNINSTALL(package: String)
- UNBLOCK_UNINSTALL(package: String)
- CLEAR_APP_STORAGE(package: String) () (9)
- ADD_USER_RESTRICTION(restriction: Boolean)
- CLEAR_USER_RESTRICTION(restriction: Boolean)
- SET_PERMISSION_DEFAULT(package: String, permission: String) (6)
- SET_PERMISSION_GRANTED(package: String, permission: String) (6)
- SET_PERMISSION_DENIED(package: String, permission: String) (6)
- SET_SCREEN_CAPTURE_DISABLED()
- SET_SCREEN_CAPTURE_ENABLED()
- SET_CAMERA_DISABLED()
- SET_CAMERA_ENABLED()
- SET_USB_DISABLED() (12)
- SET_USB_ENABLED() (12)
- SET_ALWAYS_ON_VPN(package: String, lockdown: Boolean = false) (7)
- CLEAR_ALWAYS_ON_VPN() (7)
- LOCK()
- REBOOT() (7)

```shell
# An example of hiding app in ADB shell
am broadcast -a com.bintianqi.owndroid.action.HIDE -n com.bintianqi.owndroid/.ApiReceiver --es key abcdefg --es package com.example.app
```

```kotlin
// An example of hiding app in Kotlin
val intent = Intent("com.bintianqi.owndroid.action.HIDE")
    .setComponent(ComponentName("com.bintianqi.owndroid", "com.bintianqi.owndroid.ApiReceiver"))
    .putExtra("key", "abcdefg")
    .putExtra("package", "com.example.app")
context.sendBroadcast(intent)
```

[Available user restrictions](https://developer.android.com/reference/android/os/UserManager#constants_1)

## Build

You can use Gradle in command line to build OwnDroid.

```shell
# Use testkey for signing (default)
./gradlew build
# Use your custom .jks key for signing
./gradlew build -PStoreFile="/path/to/your/jks/file" -PStorePassword="YOUR_KEYSTORE_PASSWORD" -PKeyPassword="YOUR_KEY_PASSWORD" -PKeyAlias="YOUR_KEY_ALIAS"
```

(Use `./gradlew.bat` instead on Windows)

## Contribute

Contributions are welcome!

1. [Fork](https://github.com/BinTianqi/OwnDroid/fork) this repository (deselect "Copy the master branch only", which is selected by default)
2. Clone your own repository using git (please use the `dev` branch)
3. Make changes
4. Run the app on your device or emulator to test your changes (required for code contributions, optional for translation contributions)
5. Commit and push changes
6. Open a pull request in this repository

## Other resources

- [Telegram channel](https://t.me/BinTianqi_channel)
- [Telegram group](https://t.me/BinTianqi_chat)
- [Development guide](docs/DEVELOP.md)

## License

[License.md](LICENSE.md)

> Copyright (C)  2026  BinTianqi
>
> This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
>
> This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
>
> You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
