# HHTransfer

Desktop host application for secure file transfer with an Android client over USB, using Android
Open Accessory (AOA) and the `secureqt-sdk-jvm` SDK. Built with Compose Multiplatform for Desktop (JVM).

## Architecture

Clean Architecture with MVVM. The Gradle modules enforce the dependency rule: `shared` cannot see
the SDK or usb4java, so only `desktopApp` can touch them.

```
shared/src/commonMain/.../
  domain/        Models, repository interfaces and use cases. Pure Kotlin. A use case exists only
                 where there's a rule to apply; otherwise ViewModels call the repository directly.
  presentation/  ViewModels and their UI state, plus ports for the file picker and formatter.
  ui/            Compose screens. They only read state and call ViewModels.
  ui/theme/      Colours, shapes and type for the light and dark themes.
  ui/components/ Shared pieces: status labels, empty states, banners and tooltip buttons.

desktopApp/src/main/.../
  data/repository/  Repository implementations backed by the SDK
  platform/         Swing file picker and display formatter
  di/AppModule      Koin modules that wire everything together
```

The SDK does the USB work. Its session manager finds phones, switches them to accessory mode and
performs the secure handshake, and `SdkConnectionRepository` turns each session's state into that
device's `ConnectionState`. Any number of phones can be connected at once. Files and Commands work
on the phone selected in the sidebar, each phone has its own transfer queue so phones transfer in
parallel, and SmartNav sends to every phone ticked under Target devices.

To update the SDK, build it with `./gradlew :secureqt-sdk:jvmJar` in the SDK project, then copy
`secureqt-sdk-jvm-1.0.0.jar` to `desktopApp/libs/`. Don't use the `-all` JAR here: it bundles older
Kotlin and coroutines, and Gradle loads it first, which crashes the app with `NoSuchMethodError`.

## Running

- Run the app: `./gradlew :desktopApp:run`
- Run the tests: `./gradlew :shared:jvmTest :desktopApp:test`
- Build an installer: `./gradlew :desktopApp:packageDistributionForCurrentOS`

## Linux USB permissions

Without this rule the app reports that it has no permission to access the device. Create
`/etc/udev/rules.d/51-hhtransfer.rules`, replacing `04e8` with your phone's vendor ID from `lsusb`:

```
SUBSYSTEM=="usb", ATTR{idVendor}=="04e8", MODE="0666"
SUBSYSTEM=="usb", ATTR{idVendor}=="18d1", ATTR{idProduct}=="2d00", MODE="0666"
SUBSYSTEM=="usb", ATTR{idVendor}=="18d1", ATTR{idProduct}=="2d01", MODE="0666"
```

The `18d1` lines cover the phone once it's in accessory mode. Apply the rule with
`sudo udevadm control --reload-rules && sudo udevadm trigger`, then reconnect the phone.

On GNOME, the Files app mounts a phone in File transfer mode and keeps it open, which can stop it
from switching to accessory mode: Connect then times out after 10 seconds. Either set the phone's
USB mode to No data transfer, or install `desktopApp/udev/70-hhtransfer-no-mtp.rules` the same
way. It covers Google/Pixel phones, and its comments say how to add others. Those phones then no
longer appear in the Files app.

## Android client requirements

- `res/xml/accessory_filter.xml` must match the identity the SDK announces:
  `manufacturer="AndroidOpenAccessory"`, `model="DataTransfer"`, `version="1.0"`.
- The client must call `performHandshake(isInitiator = false)`, because this host calls it with `true`.
- The client must use the same SDK protocol version.
- Remote paths start at `/sdcard`, because the sample client treats other absolute paths as relative
  to external storage.

## Known limits

- Only phones from the SDK's list of Android vendors appear in the device list.
- A connection attempt can't be cancelled. It ends within about 40 seconds.
- A phone already in accessory mode connects as soon as it's detected.
- On Windows, connecting stops any running `adb` server.
