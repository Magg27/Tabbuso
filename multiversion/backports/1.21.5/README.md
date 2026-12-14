# Minecraft 1.21.5 immediate-mode renderer

This port uses a separate namespace and the same universal bootstrap approach as the 1.21.6–1.21.10 ports. It retains the full-width backdrop and cropped GPU framebuffer cache. Prepared glyph objects from later Minecraft versions are unavailable here; row text data is retained instead.

Build the production port with `python build.py WORK REPO PRISM --tabbuso-only` (WORK must be an existing empty directory). Then run `python extend.py BASE OUTPUT WORK PRISM` with the exact Stage 15 universal JAR (`1.3.0-test.11`). Both scripts require a Java 21 JDK. The output is `1.3.0-test.13`. The intermediate base is not committed as a binary. The previous assembly chain remains unchanged.

The test-only benchmark sources and reports are not included in this port directory. OpenGL regression and command registration must pass before integrating. VulkanMod and pixel-level visual verification are separate checks.
