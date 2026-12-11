package com.magg27.tabbuso;

import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

public final class PanamaBackend implements Backend {
    private final MethodHandle abi;
    private final MethodHandle layout;

    public PanamaBackend() {
        var lookup = SymbolLookup.loaderLookup();
        var linker = Linker.nativeLinker();
        abi = linker.downcallHandle(lookup.find("tabbuso_abi_version").orElseThrow(), FunctionDescriptor.of(ValueLayout.JAVA_INT));
        layout = linker.downcallHandle(lookup.find("tabbuso_layout").orElseThrow(), FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
    }

    public int abiVersion() {
        try {
            return (int) abi.invokeExact();
        } catch (Throwable error) {
            throw new IllegalStateException(error);
        }
    }

    public long layout(int available, int maximum, int rows, int adaptive, int divisor) {
        try {
            return (long) layout.invokeExact(available, maximum, rows, adaptive, divisor);
        } catch (Throwable error) {
            throw new IllegalStateException(error);
        }
    }

    public String name() {
        return "Panama";
    }
}
