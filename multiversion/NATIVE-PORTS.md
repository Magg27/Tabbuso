# Native renderer checkpoints

26.1, 26.1.1, 26.1.2, 26.2 and 26.3: 48/48 OpenGL and 48/48 Vulkan regression passes (stage 7). 26.4: 48/48 OpenGL and 48/48 Vulkan regression passes (stage 8). The 26.1 family uses VulkanMod. These are standalone source snapshots, not yet verified as one universal artifact. The benchmark sources are standalone test adapters and are never included in the shipped Tabbuso JAR. Older releases still select bootstrap-only except 1.21.11. Regression checks cover settings, geometry and cache state, not pixel comparison; 26.4 autocomplete remains pending.
