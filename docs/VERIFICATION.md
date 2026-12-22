# Verification and release gates

[Build instructions](../README.md#setup) · [Workflow](../.github/workflows/android.yml)

Local Windows debug checks on 2026-12-22 used JDK 21 and non-production Firebase settings. The [debug generator](../tools/debug-config.py) supplies dummy client values for local builds and tests. Keep real service files and signing material out of Git.

| Source | Assembly | JVM | Lint errors / warnings |
| --- | --- | --- | --- |
| ebfd75b | Pass | 54/54 | 4 / 53 |
| 761ff65 | Pass | 222/222 | 4 / 91 |
| Development | Pass | 236/236 | 0 / 92 |

Inspect app/build/test-results/testDebugUnitTest and app/build/reports/lint-results-debug.xml. The 30 development suites include Room rollback, restored totals, consent, database separation, retry, date boundaries and ranking. No remote CI result or device coverage is implied.

## Rules emulator

Copy [rules](../firestore/firestore.rules) and [test](../firestore/rules.test.mjs) into an empty temporary directory. Use Node 24 and a current Java runtime (tested with 25). Create firebase.json there with the following loopback-only configuration.

```json
{"firestore":{"rules":"firestore.rules"},"emulators":{"firestore":{"host":"127.0.0.1","port":8187},"ui":{"enabled":false}}}
```

```sh
npm install --no-save firebase-tools@16.0.1 firebase@13.5.1 @firebase/rules-unit-testing@6.0.0
npx firebase emulators:exec --only firestore --project demo-scrolla "node --test rules.test.mjs"
```

The synthetic integration test passed locally. It checks owner and outsider access, group membership, malformed scores and cleanup. It does not exercise Android authentication or deployed infrastructure.

## Before release

Confirm the deployed Firebase configuration separately. Emulator checks cannot predict how each manufacturer handles background tracking.

- Review client and rule compatibility together, including existing groups, orphaned data, concurrent exits and upgrades from the shared database.
- Exercise two accounts offline and online, interrupted deletion at each step, widget refresh, process death, reboot, API 24 haptics and OEM power restrictions on approved devices.
- Verify CI on a clean host and check documentation rendering. Record the exact source SHA, version, signed APK digest and certificate fingerprint. Verify upgrades and existing download and invite URLs before changing any distribution channel.
