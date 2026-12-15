# Universal Fabric build checkpoint

Run the Gradle wrapper using JDK 25:

```bash
export JAVA_HOME=/usr/lib/jvm/java-25-openjdk
export PATH="$JAVA_HOME/bin:$PATH"
TABBUSO_USE_UV=1 bash ./gradlew --no-daemon clean build
```

Output: `build/libs/Tabbuso-1.3.0-test.37.jar`. The build manifest is `build/universal-build-manifest.json`. Without `TABBUSO_USE_UV=1`, the build invokes `python3`.

This is an interim reproducible build, not a full Minecraft renderer source rebuild. It starts from the exact Stage 38 universal artifact (test.31, SHA-256 `5b570adc3936398fd2d76a629ea02f83aeb0ae75ab2f66635d26364c28dbebc3`) stored as a pinned build input. That is the only intentionally tracked JAR in the dedupe build inputs. No generated output belongs in Git. The original renderer and bootstrap classes are not recompiled by this build. Changes to the historical renderer sources are rejected rather than silently ignored.

The build compiles the 17 shared Java sources with JDK 25 and `--release 8`, compiles the six build-time transformation tools with `--release 25`, replays Stages 40–45, verifies each stage against its recorded entry hashes, and validates the resulting linkage and configuration/command tests. ASM and Brigadier are resolved as pinned build dependencies and are not bundled into the mod. Prism instances and prior temporary build artifacts are not required. Minecraft runtime tests remain separate.

For deliberate edits to the existing shared core, `-PtabbusoAllowCoreChanges=true` permits changed entry hashes, while keeping the expected class inventory and other checks. It does not permit editing historical renderer source snapshots without rebuilding the pinned input. Update the checkpoint and version only after the new candidate is validated.

The existing single-version `build.gradle` is retained for historical port-building scripts. The root settings select `build-universal.gradle` when that file is present, and isolated historical builds that copy only the original Gradle files retain the original path.

The final source-only JDK 25 build must replace the binary input with clean, reproducible per-family compilation and remove the frozen source snapshots. Current JAR size at the checkpoint: 1,553,460 bytes. ZIP compression versions may affect archive SHA-256; individual entry hashes verify the actual classes and resources.

Stage 46 adds the shared offline configuration preview and adaptive benchmark preparation. The universal build verifies every Stage 46 class/resource fingerprint and emits test.38. The renderer seed remains pinned; this is not a complete source-only build.

Stage 47 shares renderer layout calculations and visual-state carriers while preserving legacy and modern hash semantics. The universal build validates Stage 47 entry fingerprints and emits test.39. The pinned renderer seed remains required.

Stage 50 replaces the historical compiled renderer seed in the default build with fresh JDK 25 compilation of all 49 renderer sources and the Java 8 bootstrap, then replays the verified deduplication pipeline. The independent dependency cache is TABBUSO_SOURCE_DEP_CACHE (default ~/.cache/tabbuso/source-dependencies); missing dependencies are retrieved from the pinned Minecraft/Fabric/Maven coordinates. TABBUSO_SOURCE_JOBS controls parallel compilation (1–4). Subsequent builds may reuse independently verified compiler outputs in the source-compiled cache; TABBUSO_SOURCE_FORCE=1 forces fresh compilation. This checkpoint requires exact Stage 48 compiled archives and Stage 49 final class/resource fingerprints. Historical source hashes remain pinned; update the checkpoint when intentionally changing renderer sources. The original seed is retained for recovery but not consumed by the default build. No Prism installation is required by the build itself.

Stage 53 integrates the Stage 52 Quilt metadata candidate. Quilt Loader 0.30.2 passed 576 functional OpenGL regression cases on 12 representative releases using Fabric compatibility version 0.19.5. The remaining Quilt releases and standalone Fabric Loader 0.19.5 require validation. The build output is 1.3.0-test.41; no renderer class changes.
