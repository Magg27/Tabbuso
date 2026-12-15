# Minecraft 1.7.9 compatibility

Tabbuso selects the Minecraft 1.7.3–1.7.8 renderer family for 1.7.9 as well. No game or loader classes are bundled.

The official Legacy Fabric intermediary archive tested with Fabric Loader 0.20.1 has SHA-256 `5ae1f60277a855db5cf901db7128c60c67abcff47c5aa652997d24954dd6db73`. Its remapper fails even without mods. The verified instance-local workaround changes the Tiny v1 row `METHOD bcr (ZI)V a method_21923` to `METHOD bcr (ZI)V a confirmResult` (tab-separated columns). The corrected Tiny data has SHA-256 `8e392361decb15891e1404c3971253d936e8fbbf5c200c62121913f139a688cd`. Stage 73 passed 48/48 regression cases after applying the correction. Uncorrected installations using the affected mapping may fail before Tabbuso loads. Prefer an upstream-corrected mapping when available.
