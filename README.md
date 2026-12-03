# Viewpoint Figura Support Studio

Original standalone camera mod for Minecraft **1.21.1**, NeoForge **21.1.249**, Java **21**. One JAR provides local camera features and an optional dedicated-server cooperative zoom policy. Better First Person is not a dependency.

## Controls and settings

Open **Mods → Viewpoint Figura Support Studio → Config**, or assign **Open Viewpoint Studio** under Minecraft Controls. The existing perspective key/controller binding cycles first person, rear third person, front-facing third person and over-the-shoulder view. Configure which views appear and their order. First person always remains available.

Viewpoint's own settings, cycle editor and Figura-part editor use a bounded
translucent panel in game, with clear world margins. They do not apply a
full-frame blur or dim background. Normal and compact native-input verification
is recorded in [the UI visibility report](docs/UI_VISIBILITY.md).

Extra keybinds start **unbound** to preserve pack controls: zoom closer, zoom farther, shoulder swap, settings, and a hold-to-scroll-zoom modifier. Regular scrolling still selects hotbar slots. Settings include distance (0.25–32 blocks), shoulder offset/height, smooth zoom, optional visible first-person body, projected shoulder crosshair, and a vanilla reset. No player rotation, target selection or interaction-reach code is replaced. Camera collision changes position without changing camera yaw or pitch. By default, shoulder mode translates the existing native crosshair and attack indicator onto the existing picked point using the actual frame's rendering matrices; its texture, highlighting and targeting stay intact. The crosshair can be kept centered instead. Invalid or off-screen projections fall back to the original centered draw, and Studio defers when another supported camera owner or Figura script controls the view.

Collision uses near-plane corner rays plus an expanded-voxel sweep along the camera path. Incoming obstructions shorten the camera immediately; returning outward is smoothed. It does not orbit around walls to search for another position. Unloaded chunks and extreme unsupported display geometry use a close fallback.

## Figura and Better Combat

The audited integration is Figura **0.1.6+1.21.1**, Better Combat **2.4.0+1.21.1**, Player Animator **2.0.4+1.21.1**, and Figura Better Combat compatibility **1.0.0**. Exact artifacts and hashes are pinned in `ci/integration-pins.json` and the client audit. Keep these mods and their shared libraries.

The Figura settings screen lists the loaded avatar's model branches. Hide head geometry and select additional branches only for your own first-person render. Preferences are stored by avatar-content fingerprint; model visibility fields, avatar Lua, animation and uploaded avatar data are not rewritten. Third-person and remote-player rendering do not use this filter. Existing avatar scripts can hide their own body; Studio does not force it visible. Studio's optional extra body pass yields to an active native Player Animator first-person body pass.

Missing Figura leaves ordinary camera use available. Unsupported Figura/render signatures disable its filter and defer camera ownership. A supported avatar's scripted camera is also respected. Detected competing distance-camera mods pause Studio controls rather than stack transforms: Shoulder Surfing, Zume, First Person Model, Real Camera and Better Third Person.

**Jackalope Purple:** optional body rendering is off by default. Before enabling it for the supplied avatar, search `model/whole/body/head` in the per-avatar editor and hide that single authored branch. Its script retags the broad head as `None`, so the generic Head-tag rule alone is insufficient. This is a local saved preference; the test profile is not embedded in the JAR. See [the verified avatar findings and operating notes](docs/VERIFICATION.md).

## Optional server companion

The same JAR can run on a dedicated server; ordinary local camera use does not require it. In the world's `serverconfig/viewpointstudio-server.toml`:

```toml
[companion]
publishZoomCap = true
maxThirdPersonDistance = 8.0
```

The server sends only to clients advertising Studio's optional channel. The limit covers the complete eye-to-camera distance, including shoulder offsets. Invalid/nonfinite received limits clamp conservatively; lowered caps apply immediately. Settings are bound to the current connection and cleared when leaving. The policy does not move first-person cameras, change reach, widen a tighter wall limit or affect clients without Studio. This is cooperative behavior, not an anti-cheat. Vanilla reset keeps a received server maximum for cooperating clients.

## Verification and pack scope

**Current candidate: beta.2, UI and standalone Better Combat/F5 scopes passed.**
[Hosted run 46941183918](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46941183918)
tested commit `88218c9ef527a87c6263a789da7e4130d3f34930` with exact retained
Figura/Better Combat, all three retained camera JARs and the original Jackalope.
The UI-only client/server case passed native input at 1280x800/GUI 2 and
1280x720/GUI 3, with 23 original captures. The JAR is **84,146 bytes**, SHA-256
`c66ac44f1209ea4041a9f36c906fad16807d94673f91984098644b63f9bbd4f5`.
All 32 non-UI classes are byte-identical to beta.1. Read the
[exact candidate, artifact and limits](docs/UI_VISIBILITY.md). The UI check did
not rerun native-camera collision cases.

The exact same beta.2 JAR subsequently passed the single standalone
Better Combat/F5 case in
[run 47031440934](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/47031440934),
test commit `fb9db6aaa94da95c845ffc0b5ee7e487e9768e53`. Four native F5 inputs
preserved the same active attack object across each transition, with 17 new
original captures covering front/both-shoulder animation phases and clear
returned first person. The original Jackalope retained nine scripts and 36
animations; first-person filtering did not increase during third-person
combat. Production, exact dependencies and the existing gameplay driver stayed
unchanged. See [the exact result, artifact and limits](docs/BETA2_COMBAT_F5.md).
This isolated case does not repeat or resolve other camera-owner checks.

The unchanged beta.2 JAR also completed the authorized SSR **5.2.0** / Camera
Fixes **2.1.1** constrained-space fallback OFF/ON comparison in
[run 47089742394](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/47089742394),
test commit `f1d0c6e2742b89e89c6c3f88faa789a1c6b14be5`, with 11 original captures.
Fallback ON clears the settled first-person wall view and automatically restores
the selected shoulder view after native movement out. **Ten entry-transition
frames still fail strict clearance**, so the result is PARTIAL and the workflow
correctly fails acceptance. The OFF control reproduces the failure. See
[the exact comparison and remaining blocker](docs/BETA2_SSR_FALLBACK.md).
No production JAR, original camera settings or dependencies were changed;
combined/Zume and prior passing cases were not repeated. No removal clearance.

The [December 2 targeted follow-up](docs/FOLLOWUP.md) uses the prior beta.1 candidate
and closes active-combat F5, adding front/both-shoulder animation captures. Exact
camera-owner comparisons now match across all 26 static frame pairs for SSR with
its required Camera Fixes, Zume and their combined stack. Their original
native-wall clearance failures also occur with Studio absent and remain
failed. The follow-up is not an overall safe-coexistence pass and grants no
camera-removal clearance. Its final artifact retains 96 original captures
with their original source runs and the unchanged production JAR.

**Prior beta.1 [hosted run 46541752203](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46541752203) passed:** 30 unit tests, three real client/server scenarios and 70 original framebuffer captures. The scenarios cover missing integrations/no companion, exact integrations with a synthetic obstruction, and the unchanged authorized Jackalope avatar. That JAR is 82,710 bytes, SHA-256 `fb5c9ab93f78582969bbdf6e2004bbde078b8500ca8f8609e8f7f8abc467dd46`. The [named evidence artifact](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46541752203/artifacts/15436164018) contains the exact prior JAR, original screenshots, reports, logs and provenance. These retained results keep their original binary identity; they are not new beta.2 runtime passes. Read [the verification report and limits](docs/VERIFICATION.md).

All builds and game tests ran on standard free GitHub-hosted Ubuntu Actions. The smoke harness is a separate **test source set**, not part of the distributed JAR. It verifies the loaded production mod's physical JAR path and SHA-256 before driving native player inputs. Only the expressly authorized Jackalope avatar is published as test data; the historical private avatar, credentials, player saves and whole pack archives remain outside the repository.

The client audit uses the supplied Unyielding 1.0.15 export and a November 28 startup log; this is **not a fresh current-client inventory**. Read [the audit and conservative swap/rollback notes](docs/CLIENT_AUDIT.md). Camera replacement remains conditional on actual pack runtime verification. No live/TEST profile is modified, no upstream mod is upgraded, and no default-branch merge or release is part of this branch.

## Development

Production source is original MIT-licensed code, copyright 2026 anya6666. Third-party runtime artifacts are fetched by exact public download ID with checked SHA-256 only inside the disposable hosted test environment and are not bundled. Gradle/ModDev and the loader version are pinned. Build and test instructions are implemented by `.github/workflows/verify.yml`; do not use local game/build runs for this work order.
