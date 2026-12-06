Adds a **Clock** page to the Quarkus Dev UI. It shows the live state of the injected `Clock` for every clock type. With `quarkus.clock.type=adjustable`, you can move the clock forward or back, travel to an instant, and reset it without writing code.

## What changed

- **deployment**: `ClockDevUIProcessor` (dev mode only) registers a `CardPageBuildItem` (`qwc-clock.js`, icon `font-awesome-solid:clock`, dynamic label from `getTypeLabel`) and a `JsonRPCProvidersBuildItem`. Adds `io.quarkus:quarkus-devui-deployment-spi`, which is the Quarkus 4 name for `quarkus-vertx-http-dev-ui-spi`.
- **runtime**: `io.quarkiverse.clock.devui.ClockJsonRpcService` provides `getTypeLabel`, `getState`, `forward(duration)`, `travelTo(instant)` and `reset()`. Bad input throws `IllegalArgumentException` with a readable message. Calls on a clock that can't be adjusted throw `IllegalStateException`. A rejected call leaves the clock unchanged.
- **`qwc-clock.js`** (Lit, `QwcHotReloadElement`, Vaadin, `qui-badge`, Lumo tokens):
  - Polls every 1 s while the page is visible.
  - Forward chips, plus an ISO-8601 duration field that accepts negative values.
  - Travel chips, computed in UTC from the clock instant. The instant field is prefilled with the current instant.
  - Reset button.
  - Validation on input and blur. Each action shows a toast. While a request is running, a spinner shows and all controls are disabled.
  - Read-only callout with a link to the Configuration editor, filtered to `quarkus.clock`.
  - Offline state, and a container-query layout below 720 px.
- **Docs**: new *Dev UI* section in `usage.adoc`. The Dev UI item in `TODO.md` is ticked.

### Behaviour decisions

1. **Clock can't be built** (for example `type=fixed` without `fixed-instant` after an edit): the status row shows `Cannot read the clock: <server message>` in red and the panels grey out. It does not show "Waiting for the application…", because the app is running.
2. **Requests lost during a dev-mode restart**: a poll with no reply within 3 s, or an action with no reply within 10 s, is abandoned so the page recovers by itself. A late reply never overwrites newer state.
3. **Negative custom duration**: the toast reads "Moved back **PT1H** → …".
4. **Difference highlight threshold**: 60 s. A frozen adjustable clock falls behind by 1 s per second, so a lower threshold would highlight it right after a reset. "Behind" has no sign and "ahead" has `+`.
5. **Narrow layout**: below 720 px, the System time / Difference rows stack label over value, so an ISO instant is never broken in the middle.

## Verification

- `mvn -B clean install` (formatter on): **BUILD SUCCESS**. runtime 7, deployment 6, integration-tests 3 tests passed.
  - `ClockJsonRpcServiceTest` (runtime): negative durations, invalid duration/instant keep the clock, overflow past `Instant.MAX`, fixed is read-only, system state, rounding of the difference.
  - `AdjustableClockDevUITest` and `FixedClockDevUITest` (deployment) call the real JSON-RPC endpoint through `DevUIJsonRPCTest` in a `QuarkusDevModeTest`.
- Manual run: `mvn quarkus:dev` on `integration-tests`, Quarkus 4.0.1, JDK 21.0.13, driven with Playwright (Chromium) in all three clock types. The screenshots below come from that run.

### Card appears in dev mode only, with the type label

The build steps use `@BuildStep(onlyIf = IsDevelopment.class)`.

| adjustable | fixed | system |
|---|---|---|
| ![card adjustable](https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/card.png) | ![card fixed](https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/card-fixed.png) | ![card system](https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/card-system.png) |

### State panel for each clock type

**system**: the instant ticks (`00:19:34Z → 00:19:36Z` over 2.5 s) and the difference reads "0s (same as system)". The read-only callout is shown.

![system](https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/system.png)

**fixed**: frozen at `2000-01-01T00:00:00Z`, "26y 11m behind system", with the configured value row. The read-only callout is shown.

![fixed](https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/fixed.png)

**adjustable**:

![adjustable](https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/adjustable.png)

### Adjustable controls change what application code sees

After each action, `GET /clock/now` (an endpoint in `integration-tests` that returns `clock.instant()`) was compared before and after. All 12 actions moved the application clock exactly as expected.

![toast](https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/toast.png)

<details>
<summary>Transcript: each action vs <code>GET /clock/now</code></summary>

```
+1 min: app 2026-12-06T00:11:31.044535Z -> 2026-12-06T00:12:31.044535Z | toast "Moved forward 1 min → 2026-12-06T00:12:31Z"
+1 h: app 2026-12-06T00:12:31.044535Z -> 2026-12-06T01:12:31.044535Z | toast "Moved forward 1 h → 2026-12-06T01:12:31Z"
+1 day: app 2026-12-06T01:12:31.044535Z -> 2026-12-07T01:12:31.044535Z | toast "Moved forward 1 day → 2026-12-07T01:12:31Z"
+7 days: app 2026-12-07T01:12:31.044535Z -> 2026-12-14T01:12:31.044535Z | toast "Moved forward 7 days → 2026-12-14T01:12:31Z"
+30 days: app 2026-12-14T01:12:31.044535Z -> 2027-01-13T01:12:31.044535Z | toast "Moved forward 30 days → 2027-01-13T01:12:31Z"
custom PT90M (Enter): app 2027-01-13T01:12:31.044535Z -> 2027-01-13T02:42:31.044535Z | toast "Moved forward PT90M → 2027-01-13T02:42:31Z"
custom -PT1H: app 2027-01-13T02:42:31.044535Z -> 2027-01-13T01:42:31.044535Z | toast "Moved back PT1H → 2027-01-13T01:42:31Z"
Start of today: app 2027-01-13T01:42:31.044535Z -> 2027-01-13T00:00:00Z | toast "Travelled to 2027-01-13T00:00:00Z"
Tomorrow 00:00: app 2027-01-13T00:00:00Z -> 2027-01-14T00:00:00Z | toast "Travelled to 2027-01-14T00:00:00Z"
Next month 1st: app 2027-01-14T00:00:00Z -> 2027-02-01T00:00:00Z | toast "Travelled to 2027-02-01T00:00:00Z"
travel 2027-01-01: app 2027-02-01T00:00:00Z -> 2027-01-01T00:00:00Z | toast "Travelled to 2027-01-01T00:00:00Z"
reset: app 2027-01-01T00:00:00Z -> 2026-12-06T00:12:11.380435Z | toast "Reset to system time → 2026-12-06T00:12:11Z"
forward disabled: true travel disabled: true
aria-invalid: true true
server error toast: Moving by P999999999999D goes past the supported range of Instant. | app unchanged: true
```

</details>

### Validation and error states

**Client-side validation**: the field turns red with `aria-invalid="true"`, the inline message replaces the hint, and the button is disabled.

![validation](https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/error-validation.png)

**Server error**: `P999999999999D` overflows `Instant`. The toast shows the server message and the application clock is unchanged.

![server error](https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/error-server.png)

**App unreachable** (dev mode stopped with the page open): the last state is kept, the panels grey out and the controls are disabled.

![offline](https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/offline.png)

**Config edited while the page is open** (adjustable → fixed): the page switches to read-only without a reload, and back again when the edit is reverted.

![live switch](https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/live-switch-fixed.png)

**Clock can't be built** (decision 1 above):

![broken config](https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/broken-config.png)

### Read-only callout links to the filtered Configuration editor

For system and fixed (see the screenshots above), the link opens `/q/dev-ui/configuration-form-editor?filter=quarkus.clock`:

![config link](https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/config-link-fixed.png)

### Layout at 420 px

The columns stack, reset is full width, the instant is 22 px, and there are no dangling `·` separators.

<img src="https://raw.githubusercontent.com/asakaxgit/quarkus-clock/pr-evidence/sak-576/narrow-420.png" alt="420px" width="420">

🤖 Generated with [Claude Code](https://claude.com/claude-code)
