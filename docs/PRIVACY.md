# Data handling in development builds

[Overview](../README.md) · [Verification](VERIFICATION.md)

| Data | Destination and control |
| --- | --- |
| Scroll distance by package, hour and date | Local Room database. Clear earlier app history in Settings. Today remains. |
| Daily totals | Local storage and personal Firestore backup. Deleting app storage alone leaves remote data. |
| Display name, group membership, dated scores, weekly aggregates and records | Shared through Firestore. Protect invite codes. Anyone with a valid code and account can attempt to join. |
| Sign-in, service health and crash diagnostics | Firebase services. Treat diagnostics as account linked. |
| CSV and shared recap | Review before sending. Other apps can keep their copies. |

Android accessibility access is sensitive. The service uses scroll events with window retrieval disabled. Disable access in system settings to stop receiving events. Detailed history has no automatic expiry. Development builds exclude app data from Android backup and transfer and use account-specific Room files. Signing out keeps that account’s local file. An older unassigned database stays isolated. Clearing app storage removes local files for every account on that installation.

Deletion requests fresh Google authentication and records a pending flag before cleanup. Failed cleanup can require another attempt from Settings. Network timeouts do not guarantee cancellation of an outstanding server operation. Group records created without owner identifiers, unlinked data, shared exports and diagnostic retention require separate review. The app cannot promise erasure of all copies.

The [rules](../firestore/firestore.rules) are a local proposal. Check deployed policy independently. The published 1.0.227 build predates these safeguards.
