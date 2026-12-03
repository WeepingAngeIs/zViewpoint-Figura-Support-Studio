# Acceptance coverage and remaining gaps

**Current beta.2 UI scope passed** in
[run 46941183918](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46941183918),
tested commit `88218c9ef527a87c6263a789da7e4130d3f34930`, JAR SHA-256
`c66ac44f1209ea4041a9f36c906fad16807d94673f91984098644b63f9bbd4f5`.
The new normal/compact native-input case retained the exact integrations and
original Jackalope, with 23 original captures and both client/server PASS.
All 32 non-UI classes match beta.1 byte for byte. See
[the UI result](UI_VISIBILITY.md).

**The same beta.2 JAR also passed standalone Better Combat/F5** in
[run 47031440934](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/47031440934),
test commit `fb9db6aaa94da95c845ffc0b5ee7e487e9768e53`, with 17 new original
captures and both client/server PASS. Four native F5 inputs retained their
active attack object across each transition, with front/both-shoulder phases,
clear returned first person and original Lua health. See
[the exact combat result](BETA2_COMBAT_F5.md). Earlier matrix entries retain
their beta.1 identity except the explicitly identified beta.2 UI, combat and
SSR-fallback coverage below. Unrelated matrices were not repeated or relabeled.

**The same beta.2 JAR completed the newly authorized SSR fallback OFF/ON check**
in [run 47089742394](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/47089742394),
test commit `f1d0c6e2742b89e89c6c3f88faa789a1c6b14be5`. Both clients/servers
completed with 11 original captures. Fallback ON clears the settled wall view
and automatically restores shoulder view after native movement out, but ten
entry-transition frames fail strict clearance. The result is PARTIAL and the
workflow fails acceptance. See [the exact result](BETA2_SSR_FALLBACK.md).

**Hosted run [46541752203](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46541752203) passed all three defined runtime scenarios and 30 unit tests** for the exact packaged JAR at test commit `6ec62ef604475165eb16c865ef03bc8ba6c23f03`. Its 70 original captures and JAR hash were checked, and representative originals were visually reviewed. This matrix distinguishes those verification paths from remaining gaps; a passing fixture does not prove an untested path. The generated world, original synthetic Figura obstruction fixture and unchanged authorized Jackalope scenario are labeled separately. No existing live world or player files are used. See [the final verification report](VERIFICATION.md) for the binary, results and image interpretation.

The December 2 follow-up reuses that exact JAR. The standalone active-combat
case passed in [run 46845481311](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46845481311),
adding 17 original frames and same-animation evidence across each physical F5
transition. Final [run 46849548919](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46849548919)
completes all 26 matching static camera comparisons and retains 96 original
frames, including 27 newly captured frames. All three camera-owner pairs fail
strict native-wall safety with and without Studio; this is not an overall
passing acceptance run. Completed passing checks are reused, while original
failed diagnostics retain their failed status. See
[the follow-up record](FOLLOWUP.md).

| Requested behavior | Current verification path | Material limit / remaining gap |
| --- | --- | --- |
| Viewpoint-owned menus keep the world visible (new beta.2 result) | Native F9 entry, clicks, search, wheel, Done/Escape and compact window resize; settings/cycle/own Figura editor at 1280x800 GUI 2 and 1280x720 GUI 3. Ten original UI/reference pairs, zero changed pixels in 108,800 sampled world-margin pixels, widget bounds/labels pass, original configuration and native camera pose restored. | Generated open-scene first-person fixture, not the complete pack. Normal captures include ordinary vanilla toasts; long avatar paths use existing shortened labels/tooltips. Other resolutions/languages, shaders and full keyboard-only navigation are not established. Native-owner collision cases were not rerun. |
| Exact Minecraft 1.21.1 / NeoForge 21.1.249 / Java 21 | Hosted loader startup and exact packaged-JAR path/hash verification in client and dedicated-server processes; observed game JVM Eclipse Adoptium 21.0.13.1+2-LTS | No live server JVM or launcher configuration was changed. |
| Standalone local use without a server companion | Baseline client connects to a separate dedicated NeoForge server with Studio absent; absence is asserted server-side | This is an actual TCP loopback connection between separate JVMs on the hosted runner, not a WAN session or the live server. |
| Missing Figura and Better Combat | Baseline launch, player join, camera inputs and captures with integration set empty | Does not exercise every unsupported future version. |
| Exact supplied Figura / Better Combat / Player Animator / bridge | Public artifacts pinned by file ID and SHA; integration fixture asserts loaded versions | This is a representative integration subset, not the complete Unyielding pack. Figura and its client bridge belong in the client fixture; Figura's exact common entrypoint has unguarded client-event linkage on a server without the pack's optimizer. |
| Four-view F5 cycle | Physical XTEST F5 events through the existing Minecraft mapping reach first, rear, front, shoulder and wrap; native cycle UI disables rear view, and subsequent F5 inputs verify the edited cycle skips it while retaining front, shoulder and first person | Arbitrary ordering and malformed cycles have pure unit tests. The current UI sequence tests inclusion/exclusion rather than every reorder-button combination. |
| F5 during Better Combat (direct beta.2 result) | All four physical transitions pass on the unchanged beta.2 JAR in run 47031440934 while the same native attack object remains active across each individual input; actual held attack state is true in the captured frames | Standalone Studio-owned camera fixture. Different transitions can occur during successive attacks; later attacks are air swings after the target dies. This does not establish other camera owners, every weapon, attack speed, pose or server combat extension. |
| Shoulder swap | Physical assigned key, opposite offset sign, player yaw/pitch unchanged, original captures | Does not test a physical gamepad. |
| Preserve controller / keyboard assignments | Production retains vanilla perspective mapping; supplied ControlFlex profile is statically audited | Hosted extra keys are rebound only inside the disposable fixture. A real ControlFlex/gamepad session and complete pre-existing keyboard mapping set are not exercised. |
| Close and wide distance zoom | Physical held zoom inputs, actual camera-distance checks, unchanged configured FOV | Default/windowed FOV only; no exhaustive sprint/potion/custom-FOV or ultrawide test. |
| Preserve native target selection | Same block is selected through the four-view cycle, shoulder swap and zoom | No complete block/entity reach-boundary matrix, server-specific targeting mod, or all pack aiming extensions. |
| Shoulder crosshair | Reuses and translates the original vanilla crosshair and attack-indicator draw onto the native picked point through the actual frame's view/projection matrices; no new pick or camera rotation | Visual review is required for reticle appearance and aim. Invalid, behind-camera or off-screen projections retain the original centered draw. Complete shader and replacement-HUD parity is not established. |
| Wall collision | Solid rear wall, both shoulders, independent COLLIDER line sweep and small camera-volume overlap check; camera rotation is preserved with default projected crosshair enabled | No runtime diagonal corner, fence, pane, stair, slab, moving block or ungenerated-chunk-edge scenario yet. Production also sweeps expanded visual-shape boxes. |
| Ceiling collision | Low solid ceiling while looking down; camera pitch remains tied to player with default projected crosshair enabled | No exhaustive crouching/swimming/crawling/riding/lying-down matrix. |
| Safe fallback around other camera owners | Exact SSR 5.2.0 plus required Camera Fixes 2.1.1, Zume 1.2.2 and the combined stack complete Studio-absent/present controls with the original avatar. All 26 static camera/target/reach/FOV/571-part visibility comparisons match; native owner controls and Studio's paused-settings UI are captured. | Strict native-wall collision fails in both clients of every pair; safe-collision acceptance remains blocked. In the combined stack SSR retains position ownership, so Zume's distance inputs do not move that camera in either client. Active attack frames are not paired as identical poses. First Person, Real Camera and Better Third Person remain static fallback checks. No removal clearance. |
| SSR constrained-space fallback OFF/ON (direct beta.2 result) | Exact SSR 5.2.0 / required Camera Fixes 2.1.1, original Jackalope and unchanged beta.2 JAR; only the generated ON copy enables the supported flag. OFF reproduces the wall failure. ON switches to a clear settled first-person view and automatically returns to the selected shoulder view after native D/W movement, without F5 or a camera setter. Eleven original captures; both clients/servers complete. | PARTIAL: ten observed entry frames still fail the unchanged 0.075-block camera-volume probe; six also fail the eye-to-camera line. No unsafe enabled exit observed. Workflow correctly fails strict acceptance. One wall pose, Studio deferred; not native-collision repair, combined/Zume or full-pack acceptance, or removal clearance. This comparison is complete; do not repeat unchanged. |
| Optional visible first-person body | Persisted setting enabled, vanilla downward view captured; actual Jackalope idle head/hair obstruction removed by its explicit local head rule | Avatar scripts may intentionally hide their own body. Jackalope's complete pose matrix is not tested. |
| Figura obstruction filtering | Deliberately unfiltered synthetic-head and visor reference, head/branch filters enabled, actual render-hook counter and unchanged native visibility flags; native search and buttons toggle the visor branch's rule off and on | Current synthetic fixture does not prove all arbitrary part selections, duplicate names, avatar switching or preference persistence across a full client restart. |
| Per-avatar settings UI | Physical input opens the native part editor, types a part-name query, edits its explicit rule and verifies compact GUI-scale-3 widget bounds | Mid-query editing, complete keyboard-only navigation and every parent/inherited-rule combination are not separately exercised. |
| Supplied avatar scenario | Unchanged authorized Jackalope archive selected through the native Wardrobe; nine Lua files and 36 animations retained; original first/rear/front/shoulder, active attack and bow captures reviewed | This establishes the supplied artifact and named scenes, not the user's currently selected live avatar or complete pack. |
| Better Combat swing stays active (direct beta.2 coverage) | Physical mouse attack and native animation query on beta.2; original front and both-shoulder early/middle/late captures, active first/rear transitions and clear active first-person view after the full F5 cycle. Earlier beta.1 baseline references retain their own identity. | The beta.1 unfiltered Jackalope swing was already clear; that reference was not repeated. The observed original fix is idle optional-body head/hair obstruction. The dying target and combat particles partly obscure front beta.2 captures. Not every attack, weapon, pose or frame is tested. |
| Normal hand use | Physical right-button bow draw and screenshot of active item use | Offhand shield/block, food, dual-wield and modded ranged items are not separately tested. |
| Normal third-person appearance (direct beta.2 coverage) | Front, rear and both-shoulder active attack frames retain the authored geometry; first-person filtering counter stays at 9,212 throughout the third-person combat sequence; all 571 indexed native visibility entries are recorded | Standalone Studio-owned camera fixture. No second observing client; unchanged appearance to another player is supported by render scoping/static review, not an actual remote-view screenshot. |
| Same-JAR server cap | Real integration server publishes a configured 3-block cap; camera distance is bounded while zooming out | Dynamic lowering/disabling, invalid values and stale identities have pure unit tests; current runtime scenario uses one static cap. |
| Disconnect and reconnect | Actual disconnect menu, empty connection policy asserted, second real join and server-side join count | Reconnect is to the same server; an uncapped second server and intentionally delayed old packet are not injected at runtime. |
| Per-avatar persistence after reselection | After reconnect, an explicit second physical Wardrobe selection replaces the Avatar object; the same content fingerprint and saved explicit head rule remain, with all original source-file hashes unchanged | Same client process; a full client shutdown/restart is not separately tested. Studio does not add automatic avatar reload. |
| Cap during vanilla reset | Physical settings pagination and the actual Vanilla reset button disable Studio camera/body/filter controls while connected; subsequent real F5 inputs verify vanilla first/rear/front order and the active 3-block cap remains effective on the capped server | This runtime design covers the reset path with the static cap. Dynamic policy changes remain a separate gap. |
| Cap during scripted Figura camera | Production fallback clamps an existing third-person camera along its current direction; exact-source and mixin-order review | The original synthetic avatar has no camera-control script. This path has not been established by a hosted runtime scenario. |
| Straightforward settings / pagination | Actual settings key, native buttons and footer pagination are exercised; normal and compact GUI-scale screenshots and widget-bound assertions cover the settings, cycle and part editors | The sequence does not click every setting, complete keyboard-only navigation, or reopen the whole client to prove on-disk persistence. |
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
