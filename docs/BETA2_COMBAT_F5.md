# Exact beta.2 Better Combat/F5 check

## Scope and status

**PASS: the exact beta.2 standalone Better Combat/F5 case** completed once in
[run 47031440934](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/47031440934),
test commit `fb9db6aaa94da95c845ffc0b5ee7e487e9768e53`. Both the actual game
client and separate dedicated server passed. This closes the direct beta.2
combat evidence gap for the approved standalone fixture; it does not turn the
earlier camera-owner workflow failure into a pass.

The previously passing active-combat/F5 evidence identifies beta.1. The two
beta.2 runs identify only the UI check, and both skipped active combat. Before
this work, the approved branch was at `d03d5d7c166ab445e8db5aeb37ca49cc4a32003c`,
all twelve listed Actions runs were completed, and no equivalent check was
active or assigned in this chat. Only this uncovered case was run; no duplicate
or retry was submitted.

The candidate is reused from
[run 46941183918](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/46941183918),
tested product commit `88218c9ef527a87c6263a789da7e4130d3f34930`:

- `Viewpoint-Figura-Support-Studio-1.21.1-neoforge-0.1.0-beta.2.jar`
- **84,146 bytes**
- SHA-256 `c66ac44f1209ea4041a9f36c906fad16807d94673f91984098644b63f9bbd4f5`

No replacement product JAR was built. The existing approved gameplay driver,
production source, runtime pins, avatar and Better Combat settings remained
unchanged, checked against `d03d5d7`. Only the separate test fixture was compiled
on standard free hosted Ubuntu Actions. NeoForge's selected physical JAR path,
size and SHA-256 were verified, with no loose production output directory in
the runtime.

## Exact result and original evidence

The [named artifact](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/47031440934/artifacts/15683353329)
is `Viewpoint-Studio-evidence-47031440934-fb9db6aaa94da95c845ffc0b5ee7e487e9768e53`.
Its downloaded ZIP is **2,878,339 bytes**, SHA-256
`8cba30bf19888d00a8428ab814794fea3e31fa339d929eafc0c365b2918bcb55`.
It contains the unchanged candidate, **17 original 1280x800 client framebuffer
PNGs**, client/server reports, logs, scope guards and provenance. The JAR and
all 17 original PNG hashes were independently checked after download.

All eight client assertions passed. Native attack remained held and active
through all four F5 inputs. Each input retained the same native Better Combat
animation object from before the press to its captured result:

| Transition | Original capture | Animation identity before and after | Progress before -> after |
| --- | --- | --- | --- |
| First -> rear | `02-f5-first-to-rear.png` | `1792893551` | 0.166667 -> 0.416667 |
| Rear -> front | `03-f5-rear-to-front.png` | `609510675` | 0.083333 -> 0.333333 |
| Front -> shoulder | `05-f5-front-to-shoulder.png` | `594935370` | 0.166667 -> 0.333333 |
| Shoulder -> first | `08-f5-shoulder-to-first.png` | `1160287658` | 0.083333 -> 0.250000 |

The early/middle/late front and both-shoulder sequences also captured active
native attacks. The cumulative first-person filtering count stayed at **9,212**
throughout rear, front and both shoulders: no additional part was filtered by
Studio in those third-person frames. All **571** indexed native visibility
entries were recorded. The unchanged authorized Jackalope retained **nine Lua
scripts and 36 animations**, with no Figura script error.

Visual review confirms the first-person swing and returned-first-person world
view are clear of the avatar's head/hair, and rear/front/both-shoulder views
retain the authored geometry. The front transition includes the dying target
in the foreground; damage particles partly obscure the front-phase captures.
These are original gameplay images, not clean promotional views or evidence
that every combat frame is unobstructed. Later held attacks continue as air
swings after the target dies. The original images are under
`scenarios/beta2-jackalope-active-f5/client/evidence/screenshots/` in the artifact.

The server recorded **one actual join** and only `open` and `combat` scenes,
with Studio absent by design. `beta2-combat-result.json` records no excluded
cases run. The unchanged server driver's generic text mentioning prior
reconnect evidence is historical beta.1 context; this run does not establish
beta.2 cap or reconnect behavior.

## Single existing gameplay path

The unchanged active-combat case connects through the player entry point to a
separate disposable dedicated server with no Studio companion. It selects the
original authorized Jackalope through native Figura Wardrobe input, applies the
existing local first-person head rule as disclosed fixture setup, holds the
native attack button and uses physical F5 through rear, front, shoulder and
first person. Each F5 capture must preserve the same active Better Combat
animation object across that particular transition. Front and both-shoulder
phase captures, a native shoulder swap, returned first person and original Lua
health are part of this already approved case.

The observed runtime was Minecraft **1.21.1**, NeoForge **21.1.249** and Java
**21.0.13.1+2-LTS**.
The six original integration JARs retain their exact approved SHA-256 pins:
Figura **0.1.6+1.21.1**, Better Combat **2.4.0+1.21.1**, Player Animator
**2.0.4+1.21.1**, Figura Better Combat compatibility **1.0.0**, Cloth Config
**15.0.140** and Architectury **13.0.11**.

This is the existing standalone Studio-owned camera fixture. It does not change
or remove retained camera mods from any pack/profile, and it does not run their
coexistence controls or native-owner collision cases. The only generated scenes
are `open` and `combat`. No UI, baseline, cap or reconnect matrix is repeated.

## Evidence boundaries

All new PNGs are original client framebuffer captures tied to the new test
commit/run and unchanged beta.2 hash. Server completion is a report/log, not an
image. Separate phase captures and successive F5 transitions can occur during
different attacks; the same-animation assertion applies across each individual
F5 transition. Held inputs can continue as air swings after the target dies.

The prior strict native-owner wall-clearance failure stays separate from the
unavailable exact companion **1766517/9807756**. Neither is retried or resolved
by this combat check. Complete pack parity, all weapons/poses, shaders,
controllers and a second remote avatar observer remain outside its scope.
No camera-removal clearance, TEST/live/PC change, installation, merge or release
is authorized by this result.
