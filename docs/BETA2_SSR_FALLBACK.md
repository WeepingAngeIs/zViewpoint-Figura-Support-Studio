# Exact beta.2 SSR constrained-space fallback comparison

## Authorized scope

The branch was idle at `415cbe9dd7f8b2fa8b2b027e1293d91ba09cec9e`; all 13
listed hosted runs were completed and this comparison had no existing result.
The user authorized one off/on comparison in the existing approved SSR fixture.
No product change, new dependency, camera removal or wider matrix is authorized.

The unchanged candidate is
`Viewpoint-Figura-Support-Studio-1.21.1-neoforge-0.1.0-beta.2.jar`, **84,146 bytes**,
SHA-256 `c66ac44f1209ea4041a9f36c906fad16807d94673f91984098644b63f9bbd4f5`,
reused from run `46941183918`, product test commit
`88218c9ef527a87c6263a789da7e4130d3f34930`.

The existing exact client fixture retains Shoulder Surfing **5.2.0** and required
SSR Camera Fixes **2.1.1**, plus Figura **0.1.6+1.21.1**, Better Combat
**2.4.0+1.21.1**, Player Animator **2.0.4+1.21.1**, the compatibility bridge
**1.0.0**, Cloth Config **15.0.140**, Architectury **13.0.11**, and the unchanged
authorized Jackalope. All original JAR hashes stay pinned. Minecraft **1.21.1**,
NeoForge **21.1.249**, Java **21**, and standard free hosted Ubuntu are required.

## Comparison

Two new disposable copies start from the approved source settings. The only
launch configuration difference is
`perspective.temporary_first_person_in_constrained_spaces.enabled`: false versus
true. The original repository settings are not edited. Native setting getters
verify what SSR actually loaded. Strict collision probes remain unchanged.

Both copies connect through the existing player entry point, select the
original model in native Figura Wardrobe, and prepare the same existing wall
while still in first person. Native F5 selects the owner view at the wall. The
fixture records the settled view and every observed transition frame, including
an original screenshot of the first unsafe frame and first temporary-first-
person frame if either occurs. Native sidestep and forward movement then leave
the space; no F5, direct camera setter or teleport returns the selected view.

Client/server completion is distinct from clearance acceptance. The off view
retains its measured FAIL if unsafe. Enabled fallback acceptance requires a
clear settled first-person view, automatic return to the selected shoulder
view in open space, and no unsafe observed enabled transition frame. A settled
success with an unsafe transition is reported PARTIAL, preserving that blocker.

This comparison does not repair native third-person collision, clear the
combined/Zume cases, establish complete pack parity, or resolve the independent
unavailable exact companion `1766517/9807756`. Earlier UI and combat passes keep
their original evidence; no unrelated check is repeated.

## Completed result: PARTIAL, strict clearance remains failed

[Hosted run 47089742394](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/47089742394)
tested verification commit `f1d0c6e2742b89e89c6c3f88faa789a1c6b14be5` once, using
the unchanged beta.2 JAR identified above. Both disposable clients and both
dedicated servers completed their observations successfully. The workflow
correctly **failed acceptance** because the enabled case still recorded ten
unsafe entry-transition frames; this was not a fixture crash or missing input.

| Observation | Fallback OFF | Fallback ON |
| --- | --- | --- |
| Loaded native fallback flag | false | true |
| Settled wall view | SHOULDER_SURFING / THIRD_PERSON_BACK | Temporary FIRST_PERSON |
| Settled eye-to-camera line / 0.075-block camera-volume clearance | FAIL / FAIL | PASS / PASS |
| Settled camera Z; wall near face is Z = -1 | -1.0086970329284668 | 0.5, at the player eye |
| Unsafe observed transition frames | 220 of 475 observations | 10 of 483 observations |
| Selected view after native movement out | SHOULDER_SURFING / THIRD_PERSON_BACK | Automatically restored SHOULDER_SURFING / THIRD_PERSON_BACK |
| Settled exit distance and clearance | 4.1599280669625385 blocks; line and volume clear | 4.1599280669625385 blocks; line and volume clear |
| Original framebuffer captures | 5 | 6 |

The enabled case's ten unsafe observations are frames 250 through 259, all in
the `select-view-at-wall` phase. All ten fail the unchanged camera-volume
probe, and six also fail the eye-to-camera line probe. The native temporary
first-person flag becomes true at frame 259 while that observation's actual
camera position still fails both probes. A native mode flag alone therefore
does not establish clearance. The settled first-person view passes both probes;
no unsafe enabled exit observation was recorded.

Native D sidestep avoids the fixture's pre-existing target block, then native W
movement leaves the constrained space. No F5 input, camera setter or teleport
was used to restore the selected view. Studio stayed paused for the retained
SSR owner throughout. Both servers recorded one real join and the existing
`open` and `wall` scenes, with Studio absent on the server as intended. The
original settings stayed unchanged; the generated ON copy differs only in the
fallback-enabled flag. Zume and combined-stack cases were not run.

## Original evidence and interpretation

The [evidence artifact](https://github.com/WeepingAngeIs/zViewpoint-Figura-Support-Studio/actions/runs/47089742394/artifacts/15708669704)
is named
`Viewpoint-Studio-evidence-47089742394-f1d0c6e2742b89e89c6c3f88faa789a1c6b14be5`.
It contains the exact JAR, both client/server reports and logs, configuration
proofs, the off/on result, provenance and **11 original PNGs**. The downloaded
ZIP is **1,880,153 bytes**, SHA-256
`cef2d19a20c6abe9f1d8c20f71631763d5cefa74910fcc99d901e41d75fbdffd`.
All eleven image hashes and the packaged JAR hash were independently checked.

Representative originals were visually reviewed: the OFF settled wall view,
the ON first unsafe and first temporary frames, the ON settled first-person
view, and the ON restored shoulder view. The settled ON image shows a clear
first-person world view; the exit image shows the selected shoulder view and
the original Jackalope. The camera probes establish the strict-clearance
failure. These forward-facing screenshots alone do not establish a visible
view through the wall, and should not be described as doing so.

Under `scenarios/beta2-ssr-fallback-on/client/evidence/screenshots/`, the principal
originals and their SHA-256 hashes are:

| Original | SHA-256 |
| --- | --- |
| `transition-first-unsafe.png` | `64cc0d4c0edc063cd2981f64ea1e5a31ac5d2b4063c52c2c77969fc711656351` |
| `transition-first-temporary.png` | `f5c5be4f052432d6f0c579e8d32320215d551cfed509ba934e7c9f5a48cc8f0c` |
| `02-wall-settled.png` | `97676903554356cc7e9e460bd520476e15f7e9c5f2df799cad4c43173c726865` |
| `03-after-native-exit.png` | `7e1178169c64d4f76a698efbea4a401c17e6d6d33c089741a4af787f597a089a` |

This is a scoped rendered hosted-game fixture, not a live-pack capture or a
headless-log substitute. The comparison is complete and should not be repeated
unchanged. Enabling the existing fallback avoids the failed settled view and
returns automatically, but does **not** close strict transition clearance.
Further collision work requires an approved material change addressing the
native-owner transition. No camera-removal clearance, full-pack acceptance or
resolution of the separate unavailable exact companion is granted.
