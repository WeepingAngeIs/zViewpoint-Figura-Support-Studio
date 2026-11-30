# Acceptance coverage and remaining gaps

This matrix records the **implemented verification design**, not a successful test result. A requirement is passed only when the named hosted run's evidence reports success for the exact packaged JAR and the original captures have been reviewed. The fixture uses a generated world and an original synthetic Figura avatar; it never loads the user's private avatar, player files or live worlds.

| Requested behavior | Current verification path | Material limit / remaining gap |
| --- | --- | --- |
| Exact Minecraft 1.21.1 / NeoForge 21.1.249 / Java 21 | Hosted loader startup and exact packaged-JAR path/hash verification in client and dedicated-server processes | Java vendor/patch comes from the hosted run and must be reported; it is not asserted to equal the live JVM patch. |
| Standalone local use without a server companion | Baseline client connects to a separate dedicated NeoForge server with Studio absent; absence is asserted server-side | This is an actual TCP loopback connection between separate JVMs on the hosted runner, not a WAN session or the live server. |
| Missing Figura and Better Combat | Baseline launch, player join, camera inputs and captures with integration set empty | Does not exercise every unsupported future version. |
| Exact supplied Figura / Better Combat / Player Animator / bridge | Public artifacts pinned by file ID and SHA; integration fixture asserts loaded versions | This is a representative integration subset, not the complete Unyielding pack. Figura and its client bridge belong in the client fixture; Figura's exact common entrypoint has unguarded client-event linkage on a server without the pack's optimizer. |
| Four-view F5 cycle | Physical XTEST F5 events through the existing Minecraft mapping reach first, rear, front, shoulder and wrap | Custom cycle ordering and malformed cycles have pure unit tests; the current UI smoke does not edit/reorder the cycle screen. |
| Shoulder swap | Physical assigned key, opposite offset sign, player yaw/pitch unchanged, original captures | Does not test a physical gamepad. |
| Preserve controller / keyboard assignments | Production retains vanilla perspective mapping; supplied ControlFlex profile is statically audited | Hosted extra keys are rebound only inside the disposable fixture. A real ControlFlex/gamepad session and complete pre-existing keyboard mapping set are not exercised. |
| Close and wide distance zoom | Physical held zoom inputs, actual camera-distance checks, unchanged configured FOV | Default/windowed FOV only; no exhaustive sprint/potion/custom-FOV or ultrawide test. |
| Preserve native target selection | Same block is selected through the four-view cycle, shoulder swap and zoom | No complete block/entity reach-boundary matrix, server-specific targeting mod, or all pack aiming extensions. |
| Shoulder crosshair | Reuses the original vanilla crosshair path while Studio owns shoulder mode; actual shoulder captures | Visual review is required for reticle appearance and aim. The default convergence setting rotates the rendered view toward the existing hit; strict collision rotation checks turn this setting off explicitly. |
| Wall collision | Solid rear wall, both shoulders, independent COLLIDER line sweep and small camera-volume overlap check | No runtime diagonal corner, fence, pane, stair, slab, moving block or ungenerated-chunk-edge scenario yet. Production also sweeps expanded visual-shape boxes. |
| Ceiling collision | Low solid ceiling while looking down; camera pitch remains tied to player with convergence disabled | No exhaustive crouching/swimming/crawling/riding/lying-down matrix. |
| Safe fallback around other camera owners | Static detection for Shoulder Surfing, Zume, First Person, Real Camera and Better Third Person | Exact original camera stack is audited but not loaded together in the current replacement fixture. Coexistence/defer behavior needs its own runtime scenario. |
| Optional visible first-person body | Persisted setting enabled, downward view captured | A screenshot demonstrates the named fixture only; private avatar scripts may intentionally hide their own body. |
| Figura obstruction filtering | Deliberately unfiltered synthetic-head reference, filter enabled, actual render-hook counter and unchanged native visibility flags | Current fixture tests one avatar and default head rule. It does not prove all arbitrary part selections, duplicate names, avatar switching or saved per-avatar preferences. |
| Better Combat swing stays active | Physical mouse attack, actual Better Combat active-animation query, screenshot during active state | Native visibility flags are checked after swing. Capture manifest must confirm attack remains active at capture time; counters alone are not proof of an unobstructed image. |
| Normal hand use | Physical right-button bow draw and screenshot of active item use | Offhand shield/block, food, dual-wield and modded ranged items are not separately tested. |
| Normal third-person appearance | Front-view screenshot, first-person filtering counter remains unchanged, native avatar part flags retained | No second observing client; unchanged appearance to another player is supported by render scoping/static review, not an actual remote-view screenshot. |
| Same-JAR server cap | Real integration server publishes a configured 3-block cap; camera distance is bounded while zooming out | Dynamic lowering/disabling, invalid values and stale identities have pure unit tests; current runtime scenario uses one static cap. |
| Disconnect and reconnect | Actual disconnect menu, empty connection policy asserted, second real join and server-side join count | Reconnect is to the same server; an uncapped second server and intentionally delayed old packet are not injected at runtime. |
| Cap during reset / scripted Figura camera | Production fallback clamps an existing third-person camera along its current direction; static source/mixin-order review | Current synthetic avatar has no camera-control script and current smoke does not press Vanilla reset while connected. These paths are not runtime-proved. |
| Straightforward settings / vanilla reset | Actual settings key and settings screenshot; pure config reset tests | Current smoke opens and closes settings but does not click every setting, navigate avatar UI, verify keyboard navigation, or reopen the whole client to prove on-disk persistence. |
| Full Unyielding parity | Static supplied client log/config audit and metadata scan of 390 of 391 exact 1.0.15 artifacts | No complete pack client runtime. One Unyielding companion download returned HTTP 403. Pack defaults/November 28 log are not a fresh client inventory. |
| Screenshot provenance | Original Minecraft framebuffer capture, scenario, commit/run ID, JAR hash and image hash recorded | Server/headless/unit tests have logs and results, not screenshots. Synthetic visual captures must not be presented as the user's live pack or avatar. |
| Performance | Bounded distance and narrow collision scan; no distance-cubed volume scan | No measured per-frame camera cost or hardware FPS benchmark. Do not make performance claims from code inspection. |

## Collision API verification

Static inspection of the official Minecraft 1.21.1 client bytecode and its mappings confirms:

- `ClipContext.Block.COLLIDER` queries block collision shapes.
- `ClipContext.Block.VISUAL` queries visual shapes, and vanilla `Camera.getMaxZoom` itself uses `VISUAL` with `Fluid.NONE`.
- The production swept-box APIs exist on this exact target: `BlockState.getVisualShape`, `VoxelShape.toAabbs`, `AABB.move(BlockPos)`, `AABB.inflate`, `AABB.contains`, `AABB.clip` and `CollisionContext.of(Entity)`.

Production's use of visual shapes matches vanilla camera obstruction semantics. The fixture's independent collider check is useful for its solid-wall/ceiling scenarios. It does not prove that all visual and physical shapes are identical in every modded block.

## Evidence interpretation

A successful unit test establishes its pure state/math contract. A successful hosted player-input check establishes its exact integration subset, scene and packaged binary. An original screenshot records the rendered appearance in its stated scenario. None of those, alone, establishes complete pack parity, physical-controller behavior or private-avatar compatibility.
