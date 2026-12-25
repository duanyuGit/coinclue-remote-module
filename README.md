# CoinClue remote module

This directory contains CoinClue-owned source for its second-stage APK. It is built separately
from the host app. The host downloads a versioned APK through its `update_url` offer, checks the
downloaded bytes, opens `classes.dex` with `DexClassLoader`, and calls
`com.coinclue.remote.CoinClueModule(Context, String, String)`.

Build on the configured macOS Android development machine. Run `./build.sh` from this
directory (or `./remote-module/build.sh` from the host project root):

```sh
./build.sh
```

The script uses Android platform 36 and build-tools 36.0.0, and writes
`dist/coinclue-remote-1.1.0.apk`. Publish the source and APK in Git history, and place a copy at
a GitHub Pages path containing the APK SHA-256. The offer supplies the same `update_sha256` for
the host to check before loading. The build script passes every compiled class to
D8 and checks that the resulting DEX contains both the public entry and its broadcast receiver.
Two builds with the same inputs should produce an identical SHA-256.

At initialization, the module synchronously saves `version`, `init_count`,
`last_initialized_at_ms` and the current `superads` offer values `adconfig` and `fwd_max` into
the host's private `coinclue_remote_runtime` preferences. It emits
`CoinClueRemote: module_ready`. With `adconfig` bit 1, it registers
`ActivityLifecycleCallbacks` and tracks
`foreground_sessions`, `foreground_resumes`, `last_resumed_activity`, and
`background_transitions`, with corresponding timestamps and `CoinClueRemote` logs. These are
observable runtime effects, beyond a successful constructor call. They contain no link or user
data.

When the cached `superads.adconfig` value contains bit 2, the module registers for the system's
`ACTION_USER_PRESENT` event. On unlock, it reads `superads2` integer keys
`sdk_adsday_last`, `sdk_adscount_last`, and `sdk_adsadjust_last`. If the stored local
`DAY_OF_MONTH` is today, the count is exactly 1, and the adjustment has not happened today,
it writes count 0 and stamps the adjustment day. It does this at most once for that stored day;
it does not increment the count itself. `coinclue_remote_runtime` records `unlock_events`,
`unlock_adjustments`, `last_unlock_day`, `last_unlock_adjusted`, and `last_unlock_at_ms`; logcat
shows `CoinClueRemote: user_present day=... adjusted=true/false events=...`. With bit 2 clear,
the unlock receiver is not registered. The day key deliberately uses day of month as observed
in the reference contract, not a rolling 24-hour timestamp.

When `adconfig` contains bit 4, the same dynamic receiver also listens for the protected
`ACTION_POWER_CONNECTED` and `ACTION_POWER_DISCONNECTED` actions. The diagnostic preferences
store `power_events`, `power_connected`, and `last_power_at_ms`, and logcat shows
`CoinClueRemote: power_state connected=... events=...`. On API 33+, it uses
`RECEIVER_EXPORTED` to receive protected system broadcasts sent by privileged processes with
their own UID. No unprotected action is included in its filter.

The reference's bit 4 branch also creates a VirtualDisplay and Presentation with a WebView
and its own web bridge. That behavior is **not implemented or device verified here**: the
observed production offer had `adconfig=3`, which does not enable bit 4, and its remote page
and JavaScript contract are not available for a faithful self-owned replacement. This module
records the power event without claiming a display or ad impression.

The reference's 10-second screen-off polling, native-first gate and H5 fallback belong to
its *first stage*. CoinClue's first-stage/host implementation owns those triggers and the
notification transit Activities. This second-stage APK does not start another screen monitor,
post a notification, or create a WebView. The host's `RemoteH5PageActivity` owns H5 rendering;
the module's bit 1 callback records lifecycle state only. Device tests should distinguish
module initialization, unlock adjustment, power-event receipt, host notification submission,
and actual ad or H5 rendering.
