# The release key

`yoder-release.p12` signs every build of Yoder. `keystore.properties` holds its credentials.
Both are committed to this repository on purpose.

## Why it is here

Because the alternative is worse for this project. A key kept in a secret store has to be
fetched by somebody every time a build runs, and this project is built from a sandbox that
gets thrown away. Committed, any machine at any time can produce an update the unit will
accept. Nothing to remember, nothing to lose, no step that can be skipped.

## What that costs

The key is public. Anyone can sign a build that calls itself Yoder, and a unit will accept it
as an update **if it is delivered to the unit**. Delivering it needs either write access to
this repository — which is what the updater reads — or physically sideloading the file. The
key alone grants neither.

If that ever stops being acceptable, the answer is not to rotate the key but to stop
publishing from the repo and sign in CI from a secret, using this same key.

## Never rotate it

Android identifies an app by its signing certificate. An update signed with a different key is
refused (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`) and the only remedy is to uninstall Yoder and
install the new build, which takes the launcher's settings with it. There is no reason to
rotate: the certificate is good until 2126, and the fingerprint below is what every future
build has to match.

## If it is lost anyway

Uninstall Yoder on the unit, install the new build, pick the theme again. Nothing else is
affected — map tiles and other files will live on shared storage, not in the app's private
data.

## Identity

| | |
| --- | --- |
| alias | `yoder` |
| key | RSA 4096, SHA256withRSA |
| valid until | 2126-11-30 |
| SHA-256 | `1B:53:80:71:6C:18:BB:E1:D4:BC:57:AF:C0:DD:85:37:AB:98:DA:25:06:9A:29:41:C0:55:3A:6F:67:08:10:C3` |
