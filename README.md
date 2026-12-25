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
`dist/coinclue-remote-1.0.0.apk`. Publish the source and APK in Git history, and place a copy at
a GitHub Pages path containing the APK SHA-256. The offer supplies the same `update_sha256` for
the host to check before loading. The build script passes every compiled class to
D8 and checks that the resulting DEX contains both the public entry and its broadcast receiver.
Two builds with the same inputs should produce an identical SHA-256.

At initialization, the module synchronously saves `version`, `init_count`,
`last_initialized_at_ms` and the current `superads` offer values `adconfig` and `fwd_max` into
the host's private `coinclue_remote_runtime` preferences. It emits
`CoinClueRemote: module_ready`. It registers `ActivityLifecycleCallbacks` and tracks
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
shows `CoinClueRemote: user_present day=... adjusted=true/false events=...`. With bit 2 clear or
invalid config, the receiver is not registered. The day key deliberately uses day of month as
observed in the reference contract, not a rolling 24-hour timestamp.
On API 33+, this dynamic receiver uses `RECEIVER_EXPORTED` with a filter containing only the
protected system action `ACTION_USER_PRESENT`, because a privileged sender such as SystemUI can
have a UID other than the framework's system UID. This allows real device unlock delivery.

This first release exercises the remote loading contract, foreground lifecycle observation,
and the unlock adjustment of an existing daily counter.
It does not implement the reference app's second-stage advertising functions or prove that
its attribution callbacks have the same independent results or timing.
