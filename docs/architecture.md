# Architecture

Clean Architecture in six Gradle modules. `core` and `domain` are plain Kotlin/JVM with no
Android Gradle plugin, so an `androidx.*` import there fails the build.

```mermaid
flowchart TD
    app[app<br/>entry, Hilt, manifest, widget receivers, WorkManager]
    presentation[presentation<br/>ViewModels, Compose screens, Glance widget content]
    design[design-system<br/>Ko components, theme, tokens]
    data[data<br/>SAF, Lua, SQLite, EPUB, DataStore, Backup]
    domain[domain<br/>models, repository interfaces, use cases]
    core[core<br/>Try, AppError, DispatcherProvider]
    app --> presentation
    app --> data
    app --> domain
    app --> core
    presentation --> domain
    presentation --> design
    presentation --> core
    data --> domain
    data --> core
    domain --> core
```

## Modules

| Module | Holds | Notable packages |
| --- | --- | --- |
| `app` | `MainActivity`, Hilt modules, widget receivers and configure activities, `WidgetRefreshWorker`, system integrations | `widget`, `system`, `di`, `pin` |
| `core` | `Try<T>` / `AppError`, `DispatcherProvider`, time | `result`, `error`, `coroutines`, `time` |
| `domain` | Models, repository interfaces, use cases, pure rules | `page`, `model`, `library`, `appearance`, `apps`, `repository`, `usecase` |
| `data` | Repository implementations | `local` (Lua, SQLite, SAF), `library`, `repository`, `appearance`, `backup`, `apps` |
| `presentation` | ViewModels and screens | `settings`, `page`, `navigation`, `drawer`, `stats`, `vocabulary`, `widget` |
| `design-system` | Ko components and theme | `components`, `theme` |

## How a change flows

```mermaid
sequenceDiagram
    participant UI as Compose screen
    participant VM as ViewModel
    participant UC as Use case (domain)
    participant Repo as Repository interface (domain)
    participant Impl as Repository impl (data)
    UI->>VM: user action
    VM->>UC: invoke
    UC->>Repo: read / write
    Repo-->>Impl: bound by Hilt in app
    Impl-->>VM: Flow of state
    VM-->>UI: StateFlow
```

- ViewModels expose `StateFlow`; settings live in DataStore Preferences behind domain
  repositories (`AppearanceSettingsRepository`, `LauncherSettingsRepository`, ...).
- Failures cross layers as `Try<T>` with an `AppError`, not exceptions.
- Hilt wires interfaces to implementations in `app/di`.
- Architecture tests guard the dependency direction and the appearance model (see ADR 0006).

## Conventions

- Hairline design language and Ko components: ADR 0005.
- Reading widgets are hosted, so other launchers can show them: ADR 0003.
- Companion architecture as the base: ADR 0002.
