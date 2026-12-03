# Packaged-JAR verification and operating notes

## Current verification status

**Beta.2 passed the scoped world-visible UI check** in
[run 46941183918](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46941183918),
tested commit `88218c9ef527a87c6263a789da7e4130d3f34930`. The new JAR is
**84,146 bytes**, SHA-256
`c66ac44f1209ea4041a9f36c906fad16807d94673f91984098644b63f9bbd4f5`.
It changes only Viewpoint-owned screen presentation. Native input at normal and
compact sizes passed with 23 original captures and unchanged exact integrations;
all 32 non-UI classes match beta.1 byte for byte. The
[UI report](UI_VISIBILITY.md) records the exact candidate, original images and
limits. That UI run skipped the unchanged collision/combat matrices.

**The unchanged beta.2 JAR also passed the standalone Better Combat/F5 case**
in [run 47031440934](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/47031440934),
test commit `fb9db6aaa94da95c845ffc0b5ee7e487e9768e53`. This single newly covered
case produced 17 original screenshots, with the same native active attack
object retained across each of four F5 inputs. Front and both-shoulder phase
captures, clear returned first person, unchanged third-person filtering count
and original Lua health passed. The existing approved gameplay driver, source,
dependencies and Jackalope were unchanged; no production JAR was rebuilt.
See [the exact beta.2 combat result](BETA2_COMBAT_F5.md). Other camera owners,
their collision cases, UI, cap and reconnect matrices were not rerun by that
combat check.

**The exact beta.2 SSR fallback OFF/ON comparison is complete, with PARTIAL
results and failed strict-clearance acceptance** in
[run 47089742394](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/47089742394),
test commit `f1d0c6e2742b89e89c6c3f88faa789a1c6b14be5`. Both clients and servers
completed successfully, producing 11 original captures with the unchanged
candidate and exact SSR 5.2.0 / required Camera Fixes 2.1.1. Enabling only the
documented constrained-space fallback clears the settled first-person view and
automatically restores the selected shoulder view after native movement out.
Ten enabled entry-transition frames still fail the camera-volume probe; six
also fail the eye-to-camera line probe. No unsafe enabled exit was observed.
The workflow therefore correctly fails acceptance. See
[the exact result, hashes and original evidence](BETA2_SSR_FALLBACK.md).
This completed comparison is not a repair of native collision or permission to
remove cameras. No combined/Zume, combat, UI, cap or reconnect case was repeated.

The retained results below continue to identify beta.1; they are not new beta.2
runtime results.

## Retained beta.1 baseline and follow-up

The **prior beta.1 candidate retains the passing baseline below**. A December 2
follow-up passed active-combat F5 and front/both-shoulder animation coverage.
Final [run 46849548919](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46849548919),
test commit `c9165e4188141fb5bb32f36a05b5a02b9a82f6dd`, completes 26 matching
static comparisons for exact SSR/Camera Fixes, Zume and their combined stack.
All three pairs retain a strict wall-clearance failure with and without Studio.
Its 96 original captures include 27 new frames and 69 reused frames with their
original run/commit identity. It is not an overall passing compatibility run. The
[follow-up record](FOLLOWUP.md) identifies original runs, retained diagnostic
failures and remaining safety limits; no camera-removal clearance is granted.

**All three original baseline runtime scenarios passed** in
[run 46541752203](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46541752203),
testing commit `6ec62ef604475165eb16c865ef03bc8ba6c23f03`. All **30 unit tests**
passed. The run produced **70 original framebuffer captures**; the downloaded
JAR and all 70 PNG hashes were checked against the manifest. Representative
original camera, UI and Jackalope captures were visually reviewed.

The beta.1 production source is unchanged from `a30024953dc7fa652de8800f16ad55e900b01d28`.
That original baseline test commit changes only the hosted driver's avatar-reselection check
and evidence wording. Its production JAR is byte-identical to the preceding
run's binary. This is a tested beta candidate for the documented scope, not
certification to replace cameras in the full live pack.

The [named evidence artifact](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46541752203/artifacts/15436164018)
contains the exact JAR, checksum file, original captures, provenance, client and
server reports, logs and unit-test results. It uses the configured 30-day Actions
retention period; no release was created.

| Final scenario | Client | Server | Original captures |
| --- | --- | --- | ---: |
| No integrations / no server companion | PASS | PASS; Studio absence verified | 22 |
| Exact integrations / synthetic obstruction / server cap | PASS | PASS | 24 |
| Exact integrations / unchanged Jackalope / server cap | PASS | PASS | 24 |

The preceding [run 46539866312](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46539866312)
passed the baseline and exact synthetic-integration scenarios, and captured the
Jackalope views, attacks, bow use and cap reconnect. It stopped at the final
test-driver assertion about explicitly selecting the avatar again. That failed
run is diagnostic evidence, not an overall passing acceptance run.

## Exact retained beta.1 production artifact

- Filename: `Viewpoint-Figura-Support-Studio-1.21.1-neoforge-0.1.0-beta.1.jar`
- Size: **82,710 bytes**
- SHA-256: `fb5c9ab93f78582969bbdf6e2004bbde078b8500ca8f8609e8f7f8abc467dd46`
- Minecraft: **1.21.1**
- NeoForge: **21.1.249**
- Observed game JVM: **Eclipse Adoptium 21.0.13.1+2-LTS**, Java 21.

The test driver reads the mod file selected by NeoForge, verifies that it is a
regular JAR at the expected output path, and hashes those loaded bytes. It does
not use loose production class directories as a substitute. The same output JAR
is used on cooperating test servers. The no-companion scenario separately
asserts that its server does not contain Studio.

The sole distributed Studio JAR contains neither the test driver nor Figura,
Better Combat, their libraries, or the Jackalope avatar. Existing integration
mods remain separate, unchanged upstream dependencies in the user's pack.

## Hosted execution and evidence scope

All compilation, unit tests and game launches take place on standard
[free public-repository GitHub-hosted Ubuntu runners](https://docs.github.com/en/actions/how-tos/write-workflows/choose-where-workflows-run/choose-the-runner-for-a-job)
in the existing public repository. Real Minecraft
client and dedicated-server JVMs use the exact NeoForge target through its
development launcher. Native keyboard/mouse input is sent to the Minecraft
window through XTEST. Scene setup and fixed test poses are explicitly fixture
operations; they are not asserted to be player input.

The client renders under Xvfb and Mesa software OpenGL. Every supplied PNG is
an unchanged Minecraft main-framebuffer capture. Its manifest records the
scenario, capture time/frame, source commit, run, JAR identity and PNG SHA-256,
with actual camera, target, policy and animation state. No screenshot is a
rendering of a headless unit-test result. Headless server and unit-test results
are provided as logs and structured reports.

Three independent scenarios are defined:

1. **No integrations, no server companion:** real local camera use against a
   separate dedicated server with Studio absent.
2. **Exact integrations and server cap:** a synthetic geometric avatar makes
   selective obstruction filtering and restoration directly observable.
3. **Exact integrations and unchanged Jackalope Purple:** the user's authorized
   archive is selected through Figura's native Wardrobe, with original models,
   textures, nine Lua files and 36 animations intact.

The representative integration set is pinned by exact public file IDs and
SHA-256: Figura 0.1.6+1.21.1, Better Combat 2.4.0+1.21.1, Player Animator
2.0.4+1.21.1, Figura Better Combat compatibility 1.0.0, Cloth Config 15.0.140 and
Architectury 13.0.11. The [client audit](CLIENT_AUDIT.md) and
[pin manifest](../ci/integration-pins.json) provide exact filenames and hashes.

## Findings from the original Jackalope captures

With Studio's optional body enabled and its avatar filter deliberately disabled,
the idle first-person reference is filled by the avatar's head and hair. The
local selection of `/models/models/model/whole/body/head` clears that obstruction
and reveals the original picked target and held item. The avatar archive,
Figura's native part-visibility fields and Lua are not rewritten by that preference.

The unfiltered Better Combat swing reference is already clear. Its original
scripts and native animation path handle that render context differently from
the idle extra-body pass. The filtered early, middle and late attack captures
remain clear and retain an active native attack animation. This is evidence of
preserving the avatar's working swing, not a claim that the unfiltered swing was
blocked. The unfiltered reference and filtered middle capture in run 46539866312
both record the same rightward slash at keyframe tick 13.

Front-view captures with the local head rule off and on retain the same authored
face, horns, hair, arms and clothing. Native model visibility maps are equal in
that comparison, and the first-person filter counter does not increase during
third-person rendering. Rear attack frames show the weapon, arm and body moving
while the full head and body remain present. These are local third-person
observations; no second observing client was run.

The native bow-use capture shows the bow fully drawn and the target unobstructed.
Figura reports no script error and no denied permissions at the final avatar
checkpoint. Its scripts can still hide geometry in particular render contexts;
Studio respects those authored decisions.

The final run also verifies actual disconnect, cleared policy, reconnect and a
new native Wardrobe selection. The second physical selection produces a new
Avatar object with the same content fingerprint and the saved head rule still
enabled. All original source-file hashes, nine Lua files and 36 animations match
after reselection, with no script error. The separate checkpoint before that
selection records Figura's avatar as absent. Studio does not add automatic
avatar reload.

## Using the settings

Open **Mods → Viewpoint Figura Support Studio → Config**, or assign **Open
Viewpoint Studio** under Controls. F5 uses the existing vanilla perspective
binding, including an input layer that drives that mapping. Studio's extra
controls start unbound.

The default cycle is first person, rear third person, front-facing third person
and shoulder. The cycle screen can exclude and reorder views; first person
remains available. Distance, shoulder side, horizontal/vertical offsets, zoom
smoothing and the optional body are configurable. Normal scrolling retains its
hotbar function unless the user holds the separately assigned zoom modifier.

**Project shoulder crosshair** keeps the original reticle/attack-indicator
rendering and places it over the existing native picked point. Camera and player
rotation stay unchanged. It performs no extra picking or reach extension. Turning
the setting off retains a centered crosshair. Invalid or offscreen projection
falls back to the centered native draw.

Collision shortens the camera immediately along its eye-to-camera direction;
outward recovery and zoom can be smoothed. It does not orbit around a wall.
Shoulder offsets count toward a connected server's full radial maximum. The
avatar remains intact in third person, so large hair or horns can occupy the
view at close distances; offsets remain user-adjustable.

### Jackalope's local body preference

Optional body rendering is **off by default**. The generic Head-tag rule is
insufficient for this avatar because its smooth-head script retags the broad
authored head branch to `None`.

Before enabling the optional body for Jackalope:

1. Select the original avatar in Figura.
2. Open **Figura: choose hidden parts** in Studio.
3. Search for `model/whole/body/head`.
4. Enable the local filter and mark that one parent branch **Hidden**. Its
   descendants inherit the rule.
5. Enable **Visible first-person body** if desired.

The preference is stored by the avatar's content fingerprint. This test choice
is not an embedded preset in the production JAR. It affects the user's local
first-person draw only, and it does not upload a modified avatar.

### Vanilla reset and the optional server policy

**Vanilla reset** disables Studio's custom cycle, optional body and avatar
filter, and restores the ordinary three-view cycle. An active server maximum
remains independent until leaving the connection.

For a future authorized dedicated-server setup, the same JAR can optionally
publish a maximum using the world's `serverconfig/viewpointstudio-server.toml`:

```toml
[companion]
publishZoomCap = true
maxThirdPersonDistance = 8.0
```

Publication is disabled by default. Cooperating clients clamp received values
safely, retain close zoom and tighter wall limits, and clear connection-specific
policy on leaving. No server component is required for ordinary local use.
This is cooperative Studio policy, not anti-cheat or a limit on other clients.

## Pack parity and conservative swap policy

The static audit inspected 390 of 391 exact artifacts in the supplied Unyielding
1.0.15 manifest, including nested dependency metadata. The unavailable Unyielding
companion pin returned HTTP 403 and was not replaced with another version. The
supplied November 28 client log and pack configuration are not a fresh inventory
of the current physical client.

No existing camera JAR is certified removable from the complete pack on this
evidence. In a future disposable replacement test, the candidates are:

- `ShoulderSurfing-NeoForge-1.21.1-5.2.0.jar` together with its required client
  addon `ssrcamerafixes-neoforge-1.21.1-2.1.1.jar`.
- `zume-1.2.2.jar`, whose FOV-zoom behavior requires separate parity checking.

Keep Figura, Better Combat, Player Animator, the Figura/Better Combat bridge,
their shared libraries, Just Zoom, Chloride, ControlFlex and the other render
helpers. Studio does not establish replacement parity for SSR's decoupled aim,
overhead mode or optional pack integrations, or for Zume's FOV zoom.

A future authorized swap should first preserve an untouched profile copy, exact
old JARs and configs, then test the single verified Studio JAR in that disposable
copy. A rollback restores those exact old camera files/configs and removes
Studio from the disposable copy, or uses Vanilla reset for its local controls.
This is a proposed recovery sequence only: no existing profile was changed and
no live/TEST installation was performed.

Remaining gaps include complete Unyielding runtime parity, a fresh physical
client inventory, a second observing client, physical controller input, shaders
and the complete render stack, unsupported future integration versions, runtime
dynamic cap changes, scripted Figura camera interactions, every collision shape
or player pose, and measured performance. See the
[acceptance matrix](ACCEPTANCE_COVERAGE.md) for the individual limits.
