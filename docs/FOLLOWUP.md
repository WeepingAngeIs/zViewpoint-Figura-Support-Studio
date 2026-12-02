# Targeted follow-up: active F5 and exact camera coexistence

This fixture-only continuation reuses the production JAR from green hosted run
[46541752203](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46541752203).
Its SHA-256 is `fb5c9ab93f78582969bbdf6e2004bbde078b8500ca8f8609e8f7f8abc467dd46`.
The original 30 unit tests, no-integration fallback, cap/reconnect, collision,
native settings and prior Jackalope results remain that run's evidence. They are
not repeated or relabeled as new tests.

## Result: December 2, 2026

**Active Better Combat/F5 passed. All 26 static camera comparisons matched.
Strict native-owner wall safety remains blocked. No removal clearance.**

The final targeted [run 46849548919](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46849548919)
tested commit `c9165e4188141fb5bb32f36a05b5a02b9a82f6dd` on the existing
`codex/viewpoint-studio-1.21.1` branch. It launched only the two unfinished
Studio-present SSR/combined cases. The preceding completed cases were reused
with their original status, source run, commit and image hashes.

| Case | Original source run(s) | Original frames | Result |
| --- | --- | ---: | --- |
| Jackalope active-combat F5 | [46845481311](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46845481311), commit `7e09a22bba7b694743f287581cd331ab4a0e3ce3` | 17 | Client and server PASS; all four physical F5 transitions retain the same active attack instance across each individual transition |
| Shoulder Surfing 5.2.0 + required SSR Camera Fixes 2.1.1 | Control: [46848215911](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46848215911), commit `a75718ac92f92a308473adc7866caf761d3950bb`; Studio: final run above | 23 | 7/7 static comparisons MATCH; both clients fail strict wall safety |
| Zume 1.2.2 | Both clients: run 46845481311 above | 27 | 9/9 static comparisons MATCH; both clients fail strict wall safety |
| All three exact camera JARs together | Control: run 46848215911 above; Studio: final run above | 29 | 10/10 static comparisons MATCH; both clients fail strict wall safety |

The [consolidated evidence artifact](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46849548919/artifacts/15589665069)
contains the unchanged 82,710-byte candidate, 96 original PNGs, source reports,
logs and `coexistence-comparison.json`. There are **27 new captures and 69
retained captures**, with original provenance preserved. The downloaded JAR and
all 96 PNG hashes were checked. The artifact ZIP is 13,694,007 bytes, SHA-256
`cf9f1c36479696722aaa6ec9a228e589f29622fdc4b06022b646be2e1fff7d2d`.
The earlier green run's 70 captures remain separate baseline evidence.

### What the comparisons establish

The exact client JARs and camera settings retained their native F5 cycle,
shoulder swap and camera ownership with Studio present. Studio's assigned
zoom/shoulder inputs did not alter them; its settings screen visibly reports
the paused camera owners. Native target selection, interaction reach, FOV
option and all 571 indexed avatar visibility entries match exactly in the
compared frames. Camera/eye positions use a 0.03-block comparison tolerance;
camera/player angles and rendered FOV use 0.05 degrees. Active attack frames
and GUI frames are excluded from the static paired comparison; their pixels
are not claimed identical across separate clients or animation times.

Zume alone retains its actual 0.5-to-15-block distance range and 18.25-degree
rendered FOV zoom. In the combined stack, SSR already owns the third-person
position: Zume's distance controls leave its roughly 4.15993-block radial
distance unchanged in both clients. Zume's first-person FOV zoom still works.
Studio preserves this existing precedence; the combined case does not prove
that Zume changes third-person distance while SSR owns it.

Original opposite-shoulder control/Studio frames and the paused-settings frame
were visually reviewed. The passing standalone combat case supplies the
reviewed front and both-shoulder early/middle/late attack views, plus clear
first-person frames before and after the cycle. Combat particles partly obscure
the standalone front-late frame. Some native-owner front attack frames place
the target zombie in front of the avatar; those frames alone do not establish
its full appearance. Native attack state is recorded separately.
Successive F5 transitions can occur during different attacks, and later held
attacks can be air swings after the target dies. No animation was disabled.

### Remaining strict collision blocker

All six native-owner clients complete their controls and then fail the final
solid-wall assertion, including every Studio-absent control. The near wall
face is at `z=-1.0`:

| Retained owner | Camera-center z, absent and present Studio | Independent collision result |
| --- | ---: | --- |
| SSR + required Camera Fixes | `-1.0086970329284668` | Eye-to-camera ray hits purple concrete; 0.075-block-radius camera volume overlaps it |
| Zume | `-1.0066518783569336` | Same two strict checks fail |
| Combined stack | `-1.0086970329284668` | Same two strict checks fail |

The actual captured gameplay state is not a menu or spectator view. These
measurements establish a strict camera-clearance failure in the retained
owners; the original wall images alone do not establish visibly seeing through
the wall. Matching the control does not clear that safety requirement.
The comparison status is `BLOCKED_COLLISION` and the overall workflow remains
**FAIL**. Their servers were terminated after the client failures and remain
`RUNNING` in the original reports, not passing server completions. No production
camera behavior, upstream JAR, settings file or collision assertion was changed
to turn this result green.

Figura, Better Combat, Player Animator, their compatibility bridge and shared
libraries remain retained. SSR and its required addon remain paired; Zume and
other existing camera helpers have no removal clearance. The full-pack,
current-client and remote-observer gaps below remain open.

## Evidence reuse

The hosted workflow downloads the original green candidate artifact, checks its
bytes and hash, and compiles the excluded follow-up fixture against unchanged
production APIs.
It does not rebuild the production JAR. It checks production source
identity before using the reuse route. Any production-source change returns the
workflow to a fresh build and its original baseline tests. An unavailable prior
artifact is a blocker, not permission to substitute a new candidate.

## Scope of the continuation

- Physical F5 through first person, rear, front and shoulder views and back,
  retaining the same active Better Combat animation across each individual input.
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

## Fixture correction history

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

Only the four SSR/combined cases were relaunched with the corrected unique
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
this was a fixture assignment conflict. Only those two unfinished clients were
relaunched, with `F9` for the fixture settings action. All completed evidence is
retained with its original source run/commit, including across consolidated
artifacts, and diagnostic failures remain failed.

The final run above completed the corrected control comparisons and visual
review. Its matching observations and failed collision status are reported
separately. No already completed case needs another launch for this comparison.

## Retained scope limits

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
