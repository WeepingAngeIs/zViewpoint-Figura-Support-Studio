# Viewpoint Figura Support Studio: client integration audit

## Evidence scope

The reviewed pack inputs are Cobblemon Unyielding 1.0.14 and 1.0.15 export manifests/configuration and a supplied November 28, 2026 client startup log. Both manifests target Minecraft 1.21.1 / NeoForge 21.1.249. The live server target supplied in the build order remains authoritative: Minecraft 1.21.1 / NeoForge 21.1.249 / Java 21.

These are **supplied client evidence**, not a fresh inventory of the user's currently running client. The read-only Stella bridge exposes server diagnostics, not client folders or settings. No live or TEST profile was changed. Public artifacts at exact CurseForge file IDs were downloaded only for static inspection, and checksums were verified. The supplied Figura and Figura/Better Combat bridge JARs also match those public pins byte for byte. The historical private avatar and supplied logs remain outside the source repository. The separately uploaded Jackalope Purple avatar has explicit permission for public hosted testing, as described below.

## Verified camera and integration inventory

| Installed filename in supplied client log | Version / mod ID | Exact public file | Side and decision |
| --- | --- | --- | --- |
| `figura-0.1.6+1.21.1-neoforge-mc.jar` | `0.1.6+1.21.1` / `figura` | [901503 / 8283217](https://www.curseforge.com/minecraft/mc-mods/figura/files/8283217) | Client rendering integration. **Keep.** |
| `bettercombat-neoforge-2.4.0+1.21.1.jar` | `2.4.0+1.21.1` / `bettercombat` | [639842 / 8430183](https://www.curseforge.com/minecraft/mc-mods/better-combat-by-daedelus/files/8430183) | Shared client/server combat. **Keep.** |
| `player-animation-lib-forge-2.0.4+1.21.1.jar` | `2.0.4+1.21.1` / `playeranimator` | [658587 / 7389814](https://www.curseforge.com/projects/658587/files/7389814) | Both-side dependency; animated rendering on client. **Keep.** |
| `figura_bettercombatpal_compat-1.0.0.jar` | `1.0.0` / `figura_bettercombatpal_compat` | [1630988 / 8589006](https://www.curseforge.com/minecraft/mc-mods/better-combat-to-figura-compatibility-layer/files/8589006) | Client weapon-pivot and animation compatibility. **Keep.** Studio's selective visibility layer is not a replacement for this bridge. |
| `ShoulderSurfing-NeoForge-1.21.1-5.2.0.jar` | `1.21.1-5.2.0` / `shouldersurfing` | [243190 / 9013811](https://www.curseforge.com/minecraft/mc-mods/shoulder-surfing-reloaded/files/9013811) | Client camera implementation. A candidate for an isolated replacement scenario only; not yet certified removable from the actual pack. |
| `ssrcamerafixes-neoforge-1.21.1-2.1.1.jar` | `2.1.1` / `ssrcamerafixes` | [1531224 / 8827465](https://www.curseforge.com/minecraft/mc-mods/shoulder-surfing-reloaded-camera-fixes-additions/files/8827465) | Client camera/aiming addon with a shared crossbow-yaw helper. Requires Shoulder Surfing on client. Treat with SSR as a dependency pair. |
| `zume-1.2.2.jar` | `1.2.2` / `zume` | [927564 / 7983502](https://www.curseforge.com/projects/927564/files/7983502) | Client FOV and third-person distance zoom. Overlaps Studio's distance camera; candidate for isolated replacement only. |
| `justzoom_neoforge_2.1.0_MC_1.21.1.jar` | `2.1.0` / `justzoom` | [561885 / 6290230](https://www.curseforge.com/minecraft/mc-mods/just-zoom/files/6290230) | Client FOV zoom, with a pack controller binding. **Keep unless its full behavior is separately replaced and tested.** |
| `chloride-NEOFORGE-mc1.21.1-v1.8.1.jar` | `1.8.1` / `chloride` | [931925 / 8462029](https://www.curseforge.com/projects/931925/files/8462029) | Client visual suite with another enabled FOV zoom. **Keep**; removing it changes many unrelated features. |
| `do_a_barrel_roll-neoforge-3.7.3+1.21.jar` | `3.7.3` / `do_a_barrel_roll` | [663658 / 6189476](https://www.curseforge.com/projects/663658/files/6189476) | Elytra flight/view controls; disabled in supplied client config. **Keep.** |
| `notenoughanimations-neoforge-1.12.4-mc1.21.1.jar` | `1.12.4` / `notenoughanimations` | [433760 / 8274908](https://www.curseforge.com/minecraft/mc-mods/not-enough-animations/files/8274908) | Client animation rendering. **Keep**, together with its EMF compatibility addon. |
| `Chat-Faces-1.1.4.jar` | `1.1.4` / `chatfaces` | [1799854 / 9585462](https://www.curseforge.com/projects/1799854/files/9585462) | Client Figura portraits; exact Figura dependency. **Keep.** |
| `controlflex-0.8.8.2-mc1.21.1-neoforge.jar` | Metadata `0.8.8.2` / `controlflex` | [1590666 / 8931627](https://www.curseforge.com/projects/1590666/files/8931627) | Client controller input layer. **Keep and preserve vanilla perspective binding.** Supplied log's optimizer table displays `8.8.2`; JAR metadata identifies `0.8.8.2`. |

Neither Better First Person nor First Person Model is present in either supplied manifest or the supplied November 28 client inventory. Do not invent an installed filename, dependency, or safe-removal claim for either. A stale Better Third Person config is present, but the launcher history records removal of `BetterThirdPerson-neoforge-1.9.0.jar` on October 5 and the November 28 log does not load it. Configuration presence alone does not establish installation.

## Declared dependency details

- Better Combat 2.4.0 requires `playeranimator [1,)` and `cloth_config [15.0.0,)` on both sides. Exact supplied pins are Player Animator 2.0.4+1.21.1 and Cloth Config 15.0.140 (`cloth-config-15.0.140-neoforge.jar`, CurseForge 348521/5729127).
- Figura Better Combat compatibility 1.0.0 requires Figura `[0.1.6,)` and Player Animator `[2.0.4,)` on the client, and declares Better Combat `[2.4.0,)` optional. Its two client mixins capture weapon transforms and apply Figura weapon pivots. Keep it when testing Studio with the actual integrations.
- Chat Faces 1.1.4 requires exact Figura `[0.1.6+1.21.1]` on the client. Upgrading Figura would break established parity and may break this dependency.
- SSR Camera Fixes 2.1.1 requires Shoulder Surfing `[1.21.1-4.22.0,)` on the client. Its numerous camera/aiming hooks include idle yaw, shoulder cycling, charged crossbows, attack facing and optional integrations. It includes a shared `MixinCrossbowServerHeadYaw`; do not label the JAR as purely client bytecode or assume that removing the client camera pair reproduces all its side effects.
- Just Zoom 2.1.0 requires Konkrete `[1.9.0,)`. The supplied log loads `konkrete_neoforge_1.9.9_MC_1.21.jar`. Konkrete is shared with other UI mods; it is not a camera-removal candidate.
- Chloride 1.8.1 requires Sodium `[0.8.12,)` on the client. Its zoom is one feature among fog, culling, nametags, display and UI settings.
- Do A Barrel Roll 3.7.3 declares Forgified Fabric API. No removal of that shared library is warranted by this camera work.

## Manifest-wide reverse dependency scan

A read-only scan fetched and hashed **390 of the 391 exact public artifacts** in the supplied 1.0.15 manifest and parsed their loader metadata, including nested Jar-in-Jar metadata. The one unavailable pin is the Unyielding companion, project/file `1766517/9807756`, whose public download returned HTTP 403. No alternate download route or substituted version was used. Its absence is a coverage gap, not proof that it can be omitted from the actual pack.

Among the 390 inspected artifacts:

| Target | Declared required dependents relevant to this audit |
| --- | --- |
| Shoulder Surfing | SSR Camera Fixes & Additions, client `[1.21.1-4.22.0,)` |
| Figura | Figura Better Combat compatibility, client `[0.1.6,)`; Chat Faces, client exact `[0.1.6+1.21.1]` |
| Player Animator | Better Combat `[1,)`, Emotecraft `[2.0.0,)`, Spell Engine `[1.9.0,)`, Entity Player Compat client `[2,)`, Figura Better Combat compatibility client `[2.0.4,)` |
| Not Enough Animations | EMF Compat: Not Enough Animations, client `[1.8,)` |
| Zume, Just Zoom, Chloride, SSR Camera Fixes | No declared required dependents found in the inspected 390 artifacts |

This is a **declared metadata graph**, not a proof that no optional runtime class linkage exists. The supplied startup log explicitly shows Spell Engine registering an SSR integration plugin and SSR registering Cobblemon/Curios callbacks. Their behavior still requires a runtime check without the candidate camera owners. No standalone first-person body mod ID was present in the inspected metadata.

The related animation/camera pins listed above are unchanged between the supplied 1.0.14 and 1.0.15 manifests. The complete packs differ at seven existing file pins and two added entries, so a test that downloads public 1.0.14 must be labeled as a derived fixture, not exact 1.0.15 pack parity.

## Behavior and settings that affect parity

| Source | Observed supplied setting | Implication |
| --- | --- | --- |
| Figura | Action wheel F6, popup keypad multiply | Do not steal these bindings for Studio. |
| Better Combat | `firstPersonAnimations=AUTO`; `isShowingArmsInFirstPerson=false`; `isShowingOtherHandFirstPerson=true`; weapon trails on | The exact integration scenario should preserve this configuration. Occlusion prevention must not disable the swing animation or offhand use. |
| Shoulder Surfing | Decoupled camera on; `turn_with_player=false`; offset X=-0.95, Y=0, Z=4.05; dynamic offsets on | Its idle view/aiming behavior differs from ordinary coupled vanilla third person. Studio must state any unimplemented free-look behavior. |
| Shoulder Surfing | Static crosshair; block/entity pick origin PLAYER; pick vector CAMERA; custom raytrace distance 400 | Preserve legitimate target/reach rules; do not convert this inspection-ray distance into interaction or attack reach. |
| Shoulder Surfing | First/front/rear all enabled; first-person default; remember perspective on | Cover the four Studio modes through the existing perspective input. |
| SSR Camera Fixes | Overhead Y=1.2, disable follow=true, idle `DECOUPLED` | Overhead preset and idle free-look are existing addon behaviors; a basic shoulder view alone does not prove equivalent replacement. |
| Zume | Third-person toggle mode on; zoom distance 0.5–15; smoothing 150 ms; cinematic FOV zoom on | It owns both FOV and distance zoom. Studio's third-person distance feature covers only part of this JAR's behavior. |
| Just Zoom | Smooth FOV transition, base modifier .25, scroll .05, sensitivity normalization on, retained zoom factor | Keep this behavior and its key/controller entry unless explicitly replacing it. |
| Chloride | Zoom enabled, max50 | Another independent zoom owner; coexistence needs testing. |
| ControlFlex | Active `unyielding_xbox`; perspective = right-stick click; Just Zoom = D-pad up toggle | Studio should reuse the existing vanilla perspective mapping instead of replacing/rebinding it. New optional keys should avoid conflicts. |
| Do A Barrel Roll | `mod_enabled=false` | Preserve disabled state; do not enable flight roll as a camera side effect. |
| Client Tweaks | Hide shield unless holding weapon=true; hide both hands=false; hide empty main hand=false | Existing hand/shield visibility behavior is unrelated and should remain intact. |
| Not Enough Animations | Offhand hiding on; in-world map rendering on; rotation lock NONE; bow animation VANILLA | First-person body and hand tests need to distinguish these renderer effects from Studio. |

## Historical bespoke avatar fix

A historical, separately supplied private avatar archive was inspected. Its bespoke first-person fix is an avatar Lua edit, not a mod JAR. It deliberately hides body geometry in first person, so an added local body pass cannot be assumed to make that geometry visible. Current activation is unknown. The archive name, private model structure and source remain outside the public repository. No avatar or Lua files are included in the supplied pack export.

Studio must not silently override an avatar script that deliberately hides geometry, change the author's permanent visibility flags, or publish the historical private avatar as a test asset. The original minimal fixture remains useful for an isolated obstruction test. It cannot establish the behavior of an arbitrary scripted avatar.

## Explicitly authorized Jackalope test avatar

During this build, Anya uploaded **Jackalope Purple.zip**, asked that it be used as the Figura test model, and explicitly authorized its use on public GitHub. The unchanged archive is recorded in [the test-asset provenance](../fixtures/avatar/README.md), SHA-256 `942033ac82cf7d3a8606f332a5baf2a4a93b00ebcfda618aebbc90440c543271`. It is separate from the historical private archive above and is not included in the production mod JAR.

The avatar contains two Blockbench models, textures, eighteen animations per model, and its own Figura scripts. Its scripts switch between world arms and dedicated first-person arms, hide the vanilla player/armor/elytra model, and use SquAPI to alter head parenting and visibility by render context. Studio must load these original scripts and respect their context-dependent visibility. Comparing all native visibility flags across different render contexts would be an invalid test; the relevant comparison is the same context with Studio's local filter disabled or enabled.

This supplied avatar now has a dedicated hosted verification scenario. It is not evidence that this is the avatar currently selected on the live client, and its result is distinct from the original synthetic obstruction fixture.

## Conservative swap and rollback policy

No camera JAR is certified removable from the actual client by this static audit. For a disposable Studio replacement fixture only, the candidate camera owners are Shoulder Surfing 5.2.0 plus its required Camera Fixes addon 2.1.1, and Zume 1.2.2. Do not remove SSR while leaving its required addon installed. Do not remove shared libraries or Figura/Better Combat/Player Animator/compatibility bridges. Keep Just Zoom, Chloride, ControlFlex, Chat Faces, Not Enough Animations and other avatar/render helpers unless a separate scenario verifies them.

A future authorized swap should first preserve the exact old JARs and configs, install only the tested Studio JAR, and use its vanilla reset or remove Studio and restore the exact old camera set if a regression occurs. This is a proposed rollback sequence only; no profile changes were performed during this audit.

## Remaining gaps

- No fresh physical-client inventory or active options.txt was available; pack defaults and a November 28 log are the source of settings/filename facts.
- The uploaded Jackalope avatar is available for testing, but no verified live-client avatar selection, shaders/resource-pack combination, or controller hardware session was available.
- Static metadata and declared dependencies do not prove runtime parity. SSR's decoupled aiming, overhead mode and broad optional aim integrations need explicit replacement tests before any full-equivalence claim.
- Public hosted test captures establish only their named synthetic or authorized Jackalope scenario, not the historical private avatar or complete live pack.
