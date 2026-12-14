# Minecraft 1.18–1.20.6 OpenGL ports

Exact Stage 22 and 23 renderer sources. Java 17 for 1.18–1.20.4; Java 21 for 1.20.5–1.20.6. Benchmark sources and build outputs are not part of production.

With JDK 21 and JDK 17 installed, run `python build.py WORK REPO PRISM` using an empty WORK directory. Run `python extend.py BASE OUTPUT WORK PRISM` against the Stage 21 universal base (1.3.0-test.17). The combined output is 1.3.0-test.20. Single clean-checkout release assembly and final size optimisation remain outstanding.
