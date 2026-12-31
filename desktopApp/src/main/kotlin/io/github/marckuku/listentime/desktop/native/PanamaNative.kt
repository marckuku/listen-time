package io.github.marckuku.listentime.desktop.native

import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.MemoryLayout
import java.lang.foreign.MemorySegment
import java.lang.foreign.SymbolLookup
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandle
import java.nio.file.Path

/**
 * Shared JDK 22+ Panama FFM (`java.lang.foreign`) utility for zero-JNI dynamic native bindings:
 * - macOS Objective-C Runtime (`AVFoundation`, `CoreMedia`, `MediaPlayer`, `AppKit`)
 * - Windows Win32 (`User32.dll`, `libmpv-2.dll`)
 * - Linux (`libmpv.so.2`, `libmpv.so`)
 */
internal object PanamaNative {
    val linker: Linker = Linker.nativeLinker()

    fun loadLibrary(arena: Arena, candidates: List<String>): SymbolLookup? {
        for (candidate in candidates) {
            // String overload invokes dlopen/LoadLibrary directly, which resolves macOS dyld shared cache paths.
            val byName = runCatching { SymbolLookup.libraryLookup(candidate, arena) }.getOrNull()
            if (byName != null) return byName
            if (candidate.contains("/") || candidate.contains("\\")) {
                val byPath = runCatching { SymbolLookup.libraryLookup(Path.of(candidate), arena) }.getOrNull()
                if (byPath != null) return byPath
            }
        }
        return null
    }

    fun downcall(
        lookup: SymbolLookup,
        symbol: String,
        descriptor: FunctionDescriptor,
    ): MethodHandle? = lookup.find(symbol).map { addr ->
        linker.downcallHandle(addr, descriptor)
    }.orElse(null)
}

/**
 * Thin macOS Objective-C Runtime bridge built strictly on Panama FFM (`libobjc.A.dylib`).
 * Avoids JNI C++ glue and loads system frameworks lazily on demand.
 */
internal object MacObjC {
    val cmTimeLayout: MemoryLayout = MemoryLayout.structLayout(
        ValueLayout.JAVA_LONG.withName("value"),
        ValueLayout.JAVA_INT.withName("timescale"),
        ValueLayout.JAVA_INT.withName("flags"),
        ValueLayout.JAVA_LONG.withName("epoch"),
    )

    private val arena: Arena = Arena.ofShared()
    private val objcLookup: SymbolLookup? by lazy {
        if (DesktopOs.current != DesktopOs.Mac) null
        else PanamaNative.loadLibrary(arena, listOf("/usr/lib/libobjc.A.dylib", "objc"))
    }
    private val coreMediaLookup: SymbolLookup? by lazy {
        if (DesktopOs.current != DesktopOs.Mac) null
        else PanamaNative.loadLibrary(
            arena,
            listOf("/System/Library/Frameworks/CoreMedia.framework/CoreMedia"),
        )
    }

    private val dlopenHandle: MethodHandle? by lazy {
        val descriptor = FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT)
        PanamaNative.downcall(PanamaNative.linker.defaultLookup(), "dlopen", descriptor)
            ?: PanamaNative.loadLibrary(arena, listOf("/usr/lib/libSystem.B.dylib"))?.let {
                PanamaNative.downcall(it, "dlopen", descriptor)
            }
    }

    val objcGetClass: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_getClass",
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    val selRegisterName: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "sel_registerName",
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    val msgSendPtr0: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    val msgSendPtr1: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                ),
            )
        }
    }

    val msgSendPtr2: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                ),
            )
        }
    }

    val msgSendPtrDouble: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_DOUBLE,
                ),
            )
        }
    }

    val msgSendVoid0: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    val msgSendVoid1: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                ),
            )
        }
    }

    val msgSendVoid2: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                ),
            )
        }
    }

    val msgSendVoidFloat: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_FLOAT,
                ),
            )
        }
    }

    val msgSendVoidBool: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_BYTE,
                ),
            )
        }
    }

    val msgSendFloat0: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(ValueLayout.JAVA_FLOAT, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    val msgSendLong0: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    val msgSendCmTime0: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(cmTimeLayout, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    val msgSendVoidCmTime: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, cmTimeLayout),
            )
        }
    }

    val cmTimeMakeWithSeconds: MethodHandle? by lazy {
        coreMediaLookup?.let {
            PanamaNative.downcall(
                it,
                "CMTimeMakeWithSeconds",
                FunctionDescriptor.of(cmTimeLayout, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_INT),
            )
        }
    }

    val cmTimeGetSeconds: MethodHandle? by lazy {
        coreMediaLookup?.let {
            PanamaNative.downcall(
                it,
                "CMTimeGetSeconds",
                FunctionDescriptor.of(ValueLayout.JAVA_DOUBLE, cmTimeLayout),
            )
        }
    }

    val isAvailable: Boolean
        get() = DesktopOs.current == DesktopOs.Mac && objcGetClass != null && selRegisterName != null

    fun loadFramework(frameworkPath: String): Boolean {
        val handle = dlopenHandle ?: return false
        return Arena.ofConfined().use { local ->
            val pathSeg = local.allocateFrom(frameworkPath)
            val ptr = handle.invokeExact(pathSeg, 0x2) as MemorySegment // RTLD_NOW
            ptr != MemorySegment.NULL
        }
    }

    fun getClass(name: String): MemorySegment {
        val handle = objcGetClass ?: return MemorySegment.NULL
        return Arena.ofConfined().use { local ->
            handle.invokeExact(local.allocateFrom(name)) as MemorySegment
        }
    }

    fun sel(name: String): MemorySegment {
        val handle = selRegisterName ?: return MemorySegment.NULL
        return Arena.ofConfined().use { local ->
            handle.invokeExact(local.allocateFrom(name)) as MemorySegment
        }
    }

    fun nsString(value: String): MemorySegment {
        val nsStringCls = getClass("NSString")
        val selUtf8 = sel("stringWithUTF8String:")
        val send = msgSendPtr1 ?: return MemorySegment.NULL
        if (nsStringCls == MemorySegment.NULL || selUtf8 == MemorySegment.NULL) return MemorySegment.NULL
        return Arena.ofConfined().use { local ->
            send.invokeExact(nsStringCls, selUtf8, local.allocateFrom(value)) as MemorySegment
        }
    }

    fun nsNumber(value: Double): MemorySegment {
        val cls = getClass("NSNumber")
        val selNum = sel("numberWithDouble:")
        val send = msgSendPtrDouble ?: return MemorySegment.NULL
        if (cls == MemorySegment.NULL || selNum == MemorySegment.NULL) return MemorySegment.NULL
        return send.invokeExact(cls, selNum, value) as MemorySegment
    }

    fun retain(obj: MemorySegment) {
        if (obj == MemorySegment.NULL) return
        val send = msgSendPtr0 ?: return
        runCatching { send.invokeExact(obj, sel("retain")) as MemorySegment }
    }

    fun release(obj: MemorySegment) {
        if (obj == MemorySegment.NULL) return
        val send = msgSendVoid0 ?: return
        runCatching { send.invokeExact(obj, sel("release")) }
    }
}
