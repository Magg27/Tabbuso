Tabbuso 1.3.0 experimental stage 2

The existing Gradle project builds the remapped 1.3.0-test.2 single-version renderer (identical rendering code to 1.2.4). The assembler combines it with the Java 8 bootstrap and version-specific startup probes. Only 1.21.11 selects the original renderer. Legacy 1.14 and 1.15 title-screen render hooks are determined from locally remapped game classes by inspect-legacy.py; later versions retain the original startup probes. All probes are experimental diagnostics, not player-list rendering tests. Mod Menu is not included in this experimental universal artifact.

Build with JDK 21, then invoke assemble.py with the remapped single-version JAR, output path and --prism pointing to the launcher root. The parallel runner accepts --jobs 1 to 10 (default 5), --versions and --timeout. It limits test profiles to 60 FPS and disables first-launch accessibility onboarding from 1.19.4. Settings are backed up. No dependencies are bundled.
