# Minecraft 1.21–1.21.4 OpenGL ports

Exact Stage 20 production sources with version-specific namespaces, cropped framebuffer caching and the unified backdrop. Benchmark sources and build outputs are not included.

Build with `python build.py WORK REPO PRISM` using JDK 21 and an empty existing WORK directory. Extend the 1.3.0-test.14 universal base using `python extend.py BASE OUTPUT WORK PRISM`. This creates 1.3.0-test.17. Set `TABBUSO_REQUIRE_STAGE19_HASH=1` to require the exact previously tested base binary. The older assembly steps still produce that base; a single clean-checkout release build is outstanding.

Stage 20 isolated regression: 48/48 per version. Universal integration and pixel-level visual verification are separate checks.
