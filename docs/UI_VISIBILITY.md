# Viewpoint settings: visible world follow-up

## Scope and status

The December 2 UI requirement applies to Viewpoint's own in-game menus. The
existing original normal/compact settings captures show a full-frame blur and
near-edge-to-edge compact controls. This is a scoped presentation change for
the main settings, perspective-cycle editor and Viewpoint's Figura-part editor.
**The scoped UI check passed** in free hosted
[run 46941183918](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46941183918)
at tested commit
[`88218c9ef527a87c6263a789da7e4130d3f34930`](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/commit/88218c9ef527a87c6263a789da7e4130d3f34930).
The packaged client and separate dedicated server both report PASS. This does
not change the failed native-owner collision acceptance recorded below.

Candidate version: **0.1.0-beta.2**, Minecraft **1.21.1**, NeoForge **21.1.249**,
Java **21**. The prior candidate remains beta.1, SHA-256
`fb5c9ab93f78582969bbdf6e2004bbde078b8500ca8f8609e8f7f8abc467dd46`.

The owned screens draw a bounded, translucent backing and keep a clear
world margin on both sides. They bypass the inherited in-world full-frame
blur/dim background. The no-world menu fallback keeps its ordinary background.
Controls retain their native widgets, labels, save actions and parent navigation;
long settings warnings wrap inside the panel. No vanilla or other mod screen is
changed. Camera, targeting, reach, body, integration and server code are outside
this production change.

## Exact candidate and original evidence

- JAR: `Viewpoint-Figura-Support-Studio-1.21.1-neoforge-0.1.0-beta.2.jar`
- Size: **84,146 bytes**
- SHA-256: `c66ac44f1209ea4041a9f36c906fad16807d94673f91984098644b63f9bbd4f5`
- Tested game JVM: **Eclipse Adoptium 21.0.13.1+2-LTS**
- [Named evidence artifact 15638463005](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46941183918/artifacts/15638463005)
- Artifact ZIP: **3,608,263 bytes**, SHA-256
  `2acabdd8e3bac6783a889de9b613fa7ffac159203b384410c6e310d49755e590`

The downloaded JAR, artifact archive and all **23 original PNGs** were checked
against their recorded hashes. The artifact contains ten menu captures, ten
paired original world frames from immediately before the same overlay draws,
and three ordinary gameplay references. All ten menu captures were visually
reviewed at their original dimensions. The game remains visible outside the
panel and through its translucent backing at both sizes.

Original captures are under
`scenarios/ui-world-visible-exact-retained-cameras/client/evidence/screenshots/`:

| Screen | Normal: 1280x800, GUI scale 2 | Compact: 1280x720, GUI scale 3 |
| --- | --- | --- |
| Main settings | `normal-01-settings.png` | `compact-01-settings.png` |
| Scrolled settings | `normal-02-settings-scrolled.png` | `compact-02-settings-scrolled.png` |
| Perspective cycle | `normal-03-cycle.png` | `compact-03-cycle.png` |
| Own Figura editor / native search | `normal-04-figura-search.png` | `compact-04-figura-search.png` |
| Scrolled Figura list | `normal-05-figura-scrolled.png` | `compact-05-figura-scrolled.png` |

The normal captures retain ordinary vanilla chat-security/recipe toasts; one
also includes a native tooltip. These originals were not cleaned up. Those
temporary overlays can cover some header text. Compact captures have clear
headers and controls. Long avatar paths retain the existing shortened labels
and full-path tooltips; this change does not redesign the part browser.

## Exact hosted verification

`ci/ui-visibility.json` selects one UI-only client/server case. Standard free
GitHub-hosted Actions packages the new JAR; no local compilation or game launch
is used. The source gate allows only the four owned screen files and the beta
version label. The packaged gate compares every non-UI class byte with the
previous green JAR and checks unchanged dependency/resource inputs.

The gate passed: all **32 non-UI production classes are byte-identical** to the
prior beta.1 JAR. The only production-source changes are the three owned screen
classes and their shared bounded-background class, plus the beta version label.
Exact dependency pins, retained camera settings and original avatar inputs are
unchanged. The workflow skipped the old unit/baseline matrices and the entire
active-combat/paired-camera follow-up step; no native-wall case ran.

The client retains exact Figura 0.1.6+1.21.1, Better Combat 2.4.0+1.21.1,
Player Animator 2.0.4+1.21.1, the Figura/Better Combat bridge 1.0.0, Cloth Config
15.0.140 and Architectury 13.0.11. Exact Shoulder Surfing 5.2.0, required SSR
Camera Fixes 2.1.1 and Zume 1.2.2, plus their approved camera settings, stay
unchanged. The original authorized Jackalope archive loads through its native
Wardrobe. No third-party JAR is bundled or patched.

The new case uses the player connection entry point and physical XTEST inputs:

- Open Viewpoint with its fixture-assigned F9 key; click, scroll and close its
  native settings, cycle and Figura editor.
- Verify at **1280x800 / GUI scale 2**, then native window resize to
  **1280x720 / GUI scale 3**.
- Check control bounds, readable label widths and no overlapping widgets.
- Preserve original framebuffer captures both before the owned overlay and
  after the same rendered frame. Outside-margin pixels must remain unchanged
  and retain visible world contrast on both sides.
- Observe native setting changes, restore those preferences through native
  inputs, and return to the same retained camera pose and connected world.

All 13 named checks passed. Across ten same-frame menu/reference pairs, both
world bands retained contrast with **zero changed pixels in 108,800 sampled
pixels**. Widget bounds and label widths passed, without overlapping controls.
Native body/cycle/filter changes were observed and restored, native search and
wheel events took effect, and Done/Escape returned to the connected player.
The actual world advanced during both menu sequences. Camera position,
orientation, original preferences and the retained owners were unchanged.

The original Jackalope model remained loaded with **nine Lua files, 36
animations and 571 indexed native parts**, with no script error. These new
captures use a stationary first-person view in the generated open scene; they
are UI evidence, not new combat/third-person visibility evidence. The fixture
server contains no Studio companion, records one actual join and only the
`open` scene, and supplies logs rather than screenshots.

Fixture setup includes the generated scene, GUI scale and assigned settings
key. Production keys remain unbound by default. Original images are not edited,
composited or generated. Server results are logs/reports, not screenshots.

## Prior evidence and separate blockers

The original [green baseline](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46541752203)
and the individually passing [Better Combat/F5 case](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46845481311)
retain their original beta.1 candidate identity. They are not rerun or described
as new beta.2 runtime passes. The [paired-camera report](FOLLOWUP.md) remains
unchanged: camera behavior matches, but strict native-owner wall safety fails
with and without Viewpoint. That failed overall workflow remains separate from
the passing combat case and this new UI check.

Native-owner collision cases are explicitly excluded. Exact companion
`1766517/9807756` remains a separate unavailable-input/full-pack parity blocker.
No retained camera is changed or cleared for removal. No TEST/live/PC profile,
installation, merge or release is part of this work.

## Run accounting

Run **46941183918** and commit **88218c9** are the acceptance source for every
new JAR/image/result above. GitHub's run-list endpoints continued returning no
new run while the commit-specific checks later exposed the completed job.
A label-only trigger attempt at `dd55d461b1185ff5f89711c078cbac7a32af07c1`
caused an unnecessary second UI run,
[46942626058](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46942626058).
It had already completed successfully when the cancellation page opened. It is
not counted as additional required coverage. No further test trigger was made
after the primary success was known; both workflows skipped the old
baseline/combat/native-collision steps. Final reporting changes are limited to
the workflow-ignored README and docs paths.

## Remaining scope limits

Complete Unyielding runtime parity, other resolutions/languages, a shader stack,
physical controllers, full keyboard-only navigation and a second remote avatar
observer remain outside this UI result. This result grants no installation or
camera-removal clearance. Any later authorized Studio-only rollback retains the
exact beta.1 JAR and its original hash above; upstream mods remain untouched.
