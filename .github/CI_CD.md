# CI/CD (`void/.github`)

```text
.github/
├── dependabot.yml
├── workflows/ci-cd.yml      develop + master
├── workflows/stage.yml      stage branch debug pre-release
└── README.md
```

## Branching

- `develop` — integration
- `stage` — staging debug builds (`stage.yml`)
- `master` — production
- `release/void/<version>+<run-number>` — unique rollback snapshot for each stable build

## Jobs (`ci-cd.yml`)

| Job | Trigger | Purpose |
|---|---|---|
| `test` | push to develop/master, PRs into develop/master | unit tests + lint |
| `dependency-review` | PRs into develop/master | high-severity advisory gate |
| `debug-release` | push to develop | debug APK pre-release |
| `pr-summary` | PRs into develop/master | sticky CI comment |
| `stable-release` | push to master | signed APK/AAB, unique GitHub release/tag, optional Play internal |

Stable builds add the GitHub Actions run number to the base `versionCode` and use
`v<version>+<run-number>` tags. This keeps Play version codes monotonic and avoids
replacing assets on an older release when the Gradle `versionName` has not changed.
Play publishing is skipped unless `PLAY_CONSOLE_JSON` is configured.

Actions are SHA-pinned. Default workflow permissions are `contents: read`.
