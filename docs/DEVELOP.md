# Developing

This document contains 3 parts:

- [Build](#build). Compile this project.
- [Develop](#develop). An overview of the source tree.
- [Contribute](#contribute). Contribution guidelines.

## Build

You can build this project easily with [Android Studio](https://developer.android.com/studio).

Alternatively, read the sections below if you want to build it using commands.

First, install [Git](https://git-scm.com/) and clone this repository:

```text
git clone https://github.com/BinTianqi/OwnDroid.git
```

As of v8.4, this repo is smaller than 3MB, so it won't take much time to clone this repo without `--depth` option.

Make sure you have JDK (Java development kit) installed.

Then switch to the project directory and run:

```shell
# Use testkey for signing (default)
./gradlew build
# Use your custom .jks key for signing
./gradlew build -PStoreFile="/path/to/your/jks/file" -PStorePassword="YOUR_KEYSTORE_PASSWORD" -PKeyPassword="YOUR_KEY_PASSWORD" -PKeyAlias="YOUR_KEY_ALIAS"
```

(Use `./gradlew.bat` instead on Windows)

You are on the `master` branch by default, you may switch to `dev` branch, which reflects latest changes.

```shell
git checkout dev
```

Built APK files can be found at `app/build/outputs/apk`.

## Develop

This section helps you quickly understand the source code.

### Glossaries

- **DPM**: [DevicePolicyManager](https://developer.android.com/reference/android/app/admin/DevicePolicyManager) class, which contains a set of device policy APIs.
- **DAR**: [DeviceAdminReceiver](https://developer.android.com/reference/android/app/admin/DeviceAdminReceiver) class, inherited in [Receiver.kt](../app/src/main/java/com/bintianqi/owndroid/Receiver.kt). This is required for most DPM APIs.

### File structure

This project has the following structure:

```text
OwnDroid
├─ app
│  ├─ build.gradle.kts        // Module-level build configuration
│  ├─ proguard-rules.pro        // Proguard shrinking/obfuscation rules
│  ├─ src
│  │  └─ main
│  │     ├─ aidl        // Android Interface Definition Language, used for IPC
│  │     ├─ AndroidManifest.xml
│  │     ├─ java/        // Main source code, explained later
│  │     └─ res
│  │        ├─ drawable/        // Icon resources
│  │        ├─ mipmap-*        // App icon
│  │        └─ values-*        // Contain strings for multiple languages
│  └─ testkey.jks        // The default signing key
├─ build.gradle.kts        // Project-level build configuration
├─ docs        // README files for other languages
├─ fastlane        // Fastlane metadata used by IzzyOnDroid
├─ gradle
│  └─ libs.versions.toml        // Version catalog for dependencies
├─ gradlew        // Gradle wrapper script
├─ gradlew.bat        // Gradle wrapper for Windows
├─ hidden-api/        // Stub interface for certain Android APIs
└─ settings.gradle.kts
```

The main source code is located at `app/src/main/java/com/bintianqi/owndroid/`.

```text
.
├─ ActivationService.kt        // Used for Shizuku/Root activation flow
├─ ApiReceiver.kt        // Handles API broadcasts
├─ AppContainer.kt        // An container object, used for dependency injection 
├─ feature        // Contains feature groups
│  └─ FeatureEntry.kt        // A registry of all features
├─ MainActivity.kt        // MainActivity entry
├─ MyApplication.kt        // MyApplication entry
├─ MyDbHelper.kt        // Handles database schema creation
├─ MyViewModelFactory.kt        // Constructs ViewModels
├─ PrivilegeHelper.kt        // A wrapper of DPM and DAR
├─ Receiver.kt        // DeviceAdminReceiver
├─ ui
│  ├─ Components.kt        // Reusable UI components
│  ├─ navigation
│  │  ├─ Destination.kt        // Contains the Destination class and all navigation destinations
│  │  └─ EntryProvider.kt        // Maps destinations to corresponding Composable functions
│  ├─ screen
│     ├─ AppLock.kt
│     └─ Home.kt        // The home screen
└─ utils/        // Reusable utility functions
```

Only important files and folders are listed above, you may dig into the source tree for details.

This project uses an MVVM architecture (Model-View-ViewModel).
In each feature group (`feature/xxx`), you will find files like these:

- `ExampleScreen.kt`: Composable functions for UI.
- `ExampleViewModel.kt`: Receive data from UI and return data to UI. This is where DPM API calls are placed.
- `ExampleRepository.kt`: Run SQL queries and gather data, or write data to database.
- `ExampleModel.kt`: Data objects, used for communication between UI, ViewModel and Repository.

### Add a feature

There's an example of adding a new feature to OwnDroid.

Create `feature/system/ExampleFeature.kt`:

```kotlin
@Composable
fun ExampleScreen(vm: ExampleViewModel, onNavigateUp: () -> Unit) {
    MyScaffold(R.string.new_feature, onNavigateUp) {
        Text(vm.getData())
        Button({ vm.setPolicy() }) {
            Text("Set policy")
        }
    }
}
```

Create `feature/system/ExampleViewModel.kt`:

```kotlin
class ExampleViewModel(
    val application: MyApplication, // Context
    val ph: PrivilegeHelper,
    val tc: ToastChannel
) : ViewModel {
    fun getData(): String {
        return application.packageName
    }
    fun setPolicy() = ph.safeDpmCall {
        // `dpm` and `dar` variable is available in the `safeDpmCall` scope
        dpm.xxx(dar, "xxx") // A typical DPM API looks like this
        tc.sendStatus(true) // Make a "Success" toast
    }
}
```

Register this feature in [ui/navigation/Destination.kt](../app/src/main/java/com/bintianqi/owndroid/ui/navigation/Destination.kt):

```kotlin
sealed class Destination : NavKey {
    // ...
    
    @Serializable object Example : Destination()
}
```

Register this destination in [ui/navigation/EntryProvider.kt](../app/src/main/java/com/bintianqi/owndroid/ui/navigation/EntryProvider.kt):

```kotlin
fun myEntryProvider(
    // ...
) = entryProvider {
    myEntry<Destination.Example> {
        ExampleScreen(viewModel(getVm(vmf)), ::navigateUp)
    }
}
```

Construct `ExampleViewModel` in [MyViewModelFactory.kt](../app/src/main/java/com/bintianqi/owndroid/MyViewModelFactory.kt):

```kotlin

class MyViewModelFactory(
    // ...
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        // ...
        if (checkType(ExampleViewModel::class)) {
            return ExampleViewModel(app, ph, ts) as T
        }
    }
}
```

Register this feature in [feature/FeatureEntry.kt](../app/src/main/java/com/bintianqi/owndroid/feature/FeatureEntry.kt):

```kotlin
val SystemFeatures = listOf(
    FeatureEntry(
        Destination.Example,
        R.string.new_feature, R.drawable.tune_fill0
    ),
    // ...
)
```

Then build the project, the new feature will appear in System screen.

## Contribute

Contributions are welcome!

1. [Fork](https://github.com/BinTianqi/OwnDroid/fork) this repository (deselect "Copy the master branch only", which is selected by default)
2. Clone your own repository using git (please use the `dev` branch)
3. Make changes
4. Run the app on your device or emulator to test your changes (required for code contributions, optional for translation contributions)
5. Commit and push changes
6. Open a pull request in this repository
