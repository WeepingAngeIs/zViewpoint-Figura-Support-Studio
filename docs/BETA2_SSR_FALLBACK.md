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
their original evidence; no unrelated check is repeated. Result pending the
single authorized hosted run.
