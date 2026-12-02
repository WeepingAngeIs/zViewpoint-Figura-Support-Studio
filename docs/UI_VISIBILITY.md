# Viewpoint settings: visible world follow-up

## Scope and status

The December 2 UI requirement applies to Viewpoint's own in-game menus. The
existing original normal/compact settings captures show a full-frame blur and
near-edge-to-edge compact controls. This is a scoped presentation change for
the main settings, perspective-cycle editor and Viewpoint's Figura-part editor.
Hosted verification is pending until an exact candidate/run is recorded here.

Candidate version: **0.1.0-beta.2**, Minecraft **1.21.1**, NeoForge **21.1.249**,
Java **21**. The prior candidate remains beta.1, SHA-256
`fb5c9ab93f78582969bbdf6e2004bbde078b8500ca8f8609e8f7f8abc467dd46`.

The owned screens draw a bounded, lightly translucent backing and keep a clear
world margin on both sides. They bypass the inherited in-world full-frame
blur/dim background. The no-world menu fallback keeps its ordinary background.
Controls retain their native widgets, labels, save actions and parent navigation;
long settings warnings wrap inside the panel. No vanilla or other mod screen is
changed. Camera, targeting, reach, body, integration and server code are outside
this production change.

## Exact hosted verification

`ci/ui-visibility.json` selects one UI-only client/server case. Standard free
GitHub-hosted Actions packages the new JAR; no local compilation or game launch
is used. The source gate allows only the four owned screen files and the beta
version label. The packaged gate compares every non-UI class byte with the
previous green JAR and checks unchanged dependency/resource inputs.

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
