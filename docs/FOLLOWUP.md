# Targeted follow-up: active F5 and exact camera coexistence

This fixture-only continuation reuses the production JAR from green hosted run
[46541752203](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46541752203).
Its SHA-256 is `fb5c9ab93f78582969bbdf6e2004bbde078b8500ca8f8609e8f7f8abc467dd46`.
The original 30 unit tests, no-integration fallback, cap/reconnect, collision,
native settings and prior Jackalope results remain that run's evidence. They are
not repeated or relabeled as new tests.

The hosted workflow downloads that exact artifact, checks its bytes and hash,
and compiles the excluded follow-up fixture against unchanged production APIs.
It does not rebuild the production JAR. It checks production source
identity before using the reuse route. Any production-source change returns the
workflow to a fresh build and its original baseline tests. An unavailable prior
artifact is a blocker, not permission to substitute a new candidate.

## New checks

- Physical F5 during the same active Better Combat animation instance, through
  first person, rear, front and shoulder views and back to first person.
- Original Jackalope front-facing and both-shoulder attack phase captures, with
  its selected local head rule retained and no third-person filtering.
- Paired clients with Studio absent/present for exact Shoulder Surfing 5.2.0
  plus required SSR Camera Fixes 2.1.1, exact Zume 1.2.2, and both sets together.
- Native perspective cycling, native shoulder/zoom/FOV controls, active Better
  Combat, tight wall collision, and paused Studio keys/settings.
- Runtime-loaded integration file hashes, numeric native camera/target/reach/FOV
  comparisons and unchanged original avatar visibility, with original frame
  bytes available for visual review.

All clients retain exact Figura 0.1.6+1.21.1, Better Combat 2.4.0+1.21.1, Player
Animator 2.0.4+1.21.1 and Figura Better Combat compatibility 1.0.0, plus the prior
exact Cloth Config and Architectury pins. No optional version is substituted.

The three camera settings files in `ci/camera-configs` are unchanged camera-only
files from the previously supplied 1.0.15 export. They contain tuning options,
not a private profile, address, player data or account. Their original hashes
and lengths are recorded alongside them. Zume's documented configuration-path
override directs its native settings loader into each disposable profile.

## Scope limits

The first targeted attempt, run
[46834689334](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46834689334),
retained diagnostic logs but no new in-game captures. Its controls could not
register the legacy driver's Studio-typed callbacks with Studio absent
(`NoClassDefFoundError: CameraMode`). Present-Studio clients reached the real
Wardrobe, but the new helper incorrectly required 400 unique visibility paths;
the unchanged model has 571 native parts but only 280 unique paths because names
repeat. These are fixture failures, not passing camera acceptance evidence.

The corrected fixture registers exactly one selected driver, counts native
nodes directly, and compares an indexed visibility map that preserves all
repeated names. Native fatal crash reports now stop a scenario promptly instead
of waiting for the launcher's error screen. Individual passing cases can be
reused with original run/commit and PNG hashes. A completed known collision
failure can be retained separately as diagnostic evidence, with its FAIL status
and incomplete server completion unchanged; it is never eligible as a pass.

Run [46843136427](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46843136427)
confirmed those two fixes: all seven clients loaded the unchanged 571-part
avatar and retained 31 original frames. No complete scenario passed. The first
active F5 transition retained the same attack animation, but the driver's
`xdotool key --clearmodifiers` also released the held mouse button. Zume polls
held-key state during rendering, so a tap pressed and released inside one
blocked tick was not observed. These input-driver issues are corrected without
changing production code, dependency files, or camera settings.

The SSR control and Studio-present client both stopped at the wall assertion.
The next fixture retains the actual wall framebuffer, camera coordinates,
native SSR distance/offset, line-hit details and camera-volume result before
asserting safety. That assertion remains required; matching an unsafe control
would not establish safe collision. Other native-owner controls and attack
captures run before this diagnostic, so a wall failure does not erase their
separate observations.

Visual review of the 31 retained frames identified a further fixture problem:
assigning SSR's swap to `L` also opened vanilla Advancements. The subsequent
wall assertion used an obscured/frozen gameplay view, so it does not establish
native-owner wall clipping. The corrected driver uses `F6` for that native
action and `F7`/`F8` for Zume distance adjustment, asserts that its assigned
registered bindings are unique, and rejects unexpected menus in gameplay
captures. Reused passing cases must also contain no unexpected menu frames.

Run [46845481311](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46845481311)
passed the standalone active-combat case, with 17 original frames. Every F5
transition retained the same active native animation instance and held attack
binding. Front and both shoulder views have early/middle/late captures; the
first-person filter count did not increase in third-person combat. This case is
reused without another launch.

The same run completed the Zume control/present comparisons through native F5,
0.5-to-15-block distance zoom, 18.25-degree rendered FOV zoom, native attacks,
paused Studio input and all 571 visibility entries. The nine static comparisons
match. Both clients then failed the strict wall test: the actual gameplay camera
center is at z=-1.006651878 with the solid wall's near face at z=-1.0, and the
0.075-block radius volume overlaps the wall. These are retained as diagnostic
failures, not safe-collision passes. Their servers were terminated after the
client failure, so server completion is not claimed. Repeating their completed
controls would add no useful evidence.

Only the four SSR/combined cases are relaunched with the corrected unique
bindings, because the earlier opposite-shoulder frames contained Advancements
and later side signs differed. The comparison now reports camera-behavior
matching separately from collision safety. A matching unsafe native control
keeps the overall acceptance gate failed. Production camera code and all
retained original camera behavior remain unchanged.

Run [46848215911](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46848215911)
completed the corrected SSR and combined absent-Studio controls, including
unobscured opposite-shoulder captures and the original strict wall failures.
The unique-binding guard stopped the Studio-present clients before player
entry because the fixture's `O` setting key also belonged to SSR Camera Fixes'
native shoulder cycle. Studio's production settings key is unbound by default;
this was a fixture assignment conflict. Only those two unfinished clients are
relaunched, with `F9` for the fixture settings action. All completed evidence is
retained with its original source run/commit, including across consolidated
artifacts, and diagnostic failures remain failed.

Until a hosted run and visual inspection complete, these are pending checks.
Success would establish coexistence/deferral for the named cases, not permission
to remove any existing camera JAR. SSR and its required addon remain paired.
Figura, Better Combat, their animation bridge and shared dependencies remain.

The original camera owners run on the client. SSR Camera Fixes' shared server
crossbow helper and optional integrations are outside this follow-up. The
dedicated server has no Studio companion so that a cooperative cap cannot alter
the camera-owner control comparison. Cap/clearing/reconnect behavior is reused
from the same production JAR's prior green run.

Full pack parity, current physical-client settings, shaders, controller hardware,
all weapon animation types and a second real player/avatar-backend observer are
not covered. The earlier unavailable exact companion pin `1766517/9807756`
still returned HTTP 403 on a read-only request on December 2, 2026 and remains
a pack-parity blocker. No alternate version or access route was used. No installation or existing profile change is
performed by these fixtures.
