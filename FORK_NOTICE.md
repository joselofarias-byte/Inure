# Inure JoseloFarias fork notice

Upstream project: Inure App Manager, build107.3.4
Upstream license: GNU General Public License version 3  
Modified flavor: `joselofarias`  
Application ID: `app.simple.inure.joselofarias`  
Display name: `Inure JoseloFarias`

## Functional changes

- The upstream `github` flavor was renamed to the independent `joselofarias` flavor.
- Full-version feature gates are enabled when `BuildConfig.JOSELOFARIAS_UNLOCKED` is true.
- Commercial unlocker, trial and external licence verification are removed from this fork build.
- The upstream `play` flavor and Play-only dependencies were removed.
- APK discovery runs when opening the APK browser and is limited to `Download` by default and any user-selected local folders.
- The launcher icon uses a soft green fork identity.
- The version label includes the `joselofarias` marker.

Redistribution of binaries or modified source must comply with GPLv3, include corresponding source, preserve upstream notices, and identify the build as modified.
