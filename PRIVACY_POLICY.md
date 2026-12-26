# VOID Privacy Policy

**Application:** VOID Launcher (`com.knownassurajit.app.launcher.voidlauncher`)<br>
**Developer:** Surajit Das<br>
**Effective and last updated:** December 18, 2026

## Overview

VOID is an Android launcher. The app is designed to process launcher information on your device. We do not operate an account system or a server that receives your launcher, notification, usage, or note data. The source repository is public; VOID does not copy your app data to that repository.

## Information processed on your device

Depending on the features you use, VOID may access or store:

- Installed app names, package identifiers, and icons to show the app drawer and launcher choices.
- Your launcher settings, pinned apps, widgets, private-space configuration, and notes, stored in the app's local storage.
- Notification content, only if you enable Android notification access, to display notifications and produce deterministic summaries on the device.
- App usage information, only if you grant Android usage access, to show screen-time information.
- Accessibility click-event information, only if you enable VOID's accessibility service, to recognize the configured lock-screen action. The service uses the event's source class and content description on the device.
- Note text and reminder times, to schedule and show local reminders.

VOID does not send this information to the developer. Notifications, summaries, usage information, accessibility events, and notes are not uploaded to a VOID server.

## Permissions and optional system services

App-list access supports the launcher. Android notification access, usage access, and accessibility access are optional and are used for the features described above. Notification and exact-alarm permissions support local note reminders. Android's system UI handles app-uninstall requests and supported Private Space, widget, and notification-panel actions.

Some optional fonts are requested from Google Play services when you use the font picker. The font family and style requested, and technical information needed to complete the request, may be processed by Google under Google's terms and privacy policy. Bundled fonts remain available without this service.

## Network, analytics, and advertising

VOID does not include an app backend, advertising SDK, analytics SDK, or crash-reporting service, and its app manifest does not declare the Internet permission. The optional downloadable-font service above is provided by Google Play services and is outside VOID's direct control.

## Storage, retention, and deletion

Launcher settings, notes, and related app data remain in local app storage until you clear VOID's app data or uninstall it. Android device backup or transfer features may back up or restore app data according to your device and account settings. Any copy managed by Android or a backup provider is subject to that provider's settings and privacy terms.

## Children

VOID does not knowingly collect personal information from children. The app has no account or online profile system.

## Public repository and policy hosting

VOID's source code and this policy are published in a public GitHub repository. Do not post personal information, notifications, notes, or other sensitive data in public issues or pull requests. This policy is hosted at [`/legal/privacy/`](https://knownassurajit.github.io/void/legal/privacy/). GitHub Pages may process technical request information, such as an IP address and browser information, when you visit the policy page; see GitHub's privacy statement for its practices.

## Changes and contact

We may update this policy when the app or its data practices change. Questions or privacy requests: **isurajit123@gmail.com**.

Repository: [github.com/knownassurajit/void](https://github.com/knownassurajit/void)
