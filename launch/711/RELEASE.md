# Zombie City Atlas 7.1.1

[Download the Atlas 7.1.1 patch](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.1.1/ZombieCity-7.1.1.apk) · [Atlas source code](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.1.1/ZombieCitySandbox-7.1.1-source.zip)

**If you just want to play the new game**, [install Zombie City Streets 8.1 directly](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/ZombieCity-8.1.0.apk). It has its own icon and save. You can keep Atlas.

### Fixing the Atlas updater

Atlas 7.1 treated the newer Streets release as an Atlas update. Android uses separate app IDs for the two games and Atlas correctly rejected the package. This patch clears that prompt, filters out Streets during Atlas update checks and provides a separate, optional Streets installer.

1. Download the **Atlas 7.1.1 patch** above in your browser. Open the APK in Downloads and choose **Update**. Keep Atlas installed.
2. Open Atlas → Settings → Updates → **Download Streets**. Atlas checks the download size, SHA-256, app ID, version and release signer before offering installation.
3. Tap **Install Streets**. If Android asks for permission to install apps from Atlas, review the request. Return to Atlas and tap **Install Streets** again to continue.
4. Confirm in Android and select **Open Streets**. Future Streets updates are managed inside Streets.

The separate installer downloads Streets 8.1.0 only on request. If Streets is already installed, the button opens it. Cancelling the Android installer keeps the verified download available for retry. You can also use the browser download without granting Atlas installation permission.

### Verification

[Android test run](https://github.com/InstantAxtion/Zombie-city/actions/runs/51505933190) · [Updates screen](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.1.1/editions.png) · [After installation](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.1.1/installed.png)

An Android 15 emulator reproduced the incorrect release lookup in Atlas 7.1, upgraded Atlas, checked the corrected selection, downloaded Streets from GitHub, granted installation permission, cancelled, retried and opened Streets 8.1. Both apps remained installed. The Atlas source test suite also passed. Samsung hardware and Android 17 were not tested. This patch leaves Atlas gameplay and save formats unchanged.
