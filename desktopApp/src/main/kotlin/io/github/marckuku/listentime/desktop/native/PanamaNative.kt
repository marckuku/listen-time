package io.github.marckuku.listentime.desktop.native

import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.MemoryLayout
import java.lang.foreign.MemorySegment
import java.lang.foreign.SegmentAllocator
import java.lang.foreign.SymbolLookup
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandle
import java.net.URI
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
 *
 * IMPORTANT: All invocations use [MethodHandle.invoke] (via typed helpers below) rather than Kotlin safe-call
 * `?.invokeExact(...)`, because Kotlin compiles nullable or trailing `runCatching` expressions with an `Object`
 * return descriptor, which causes `invokeExact` to throw `WrongMethodTypeException` at runtime.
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

    private val objcGetClassHandle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_getClass",
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    private val selRegisterNameHandle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "sel_registerName",
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    private val msgSendPtr0Handle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    private val msgSendPtr1Handle: MethodHandle? by lazy {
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

    private val msgSendPtr2Handle: MethodHandle? by lazy {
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

    private val msgSendPtrLongHandle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_LONG,
                ),
            )
        }
    }

    private val msgSendPtrDoubleHandle: MethodHandle? by lazy {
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

    private val msgSendVoid0Handle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    private val msgSendVoid1Handle: MethodHandle? by lazy {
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

    private val msgSendVoid2Handle: MethodHandle? by lazy {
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

    private val msgSendVoidFloatHandle: MethodHandle? by lazy {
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

    private val msgSendVoidBoolHandle: MethodHandle? by lazy {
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

    private val msgSendVoidLongHandle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_LONG,
                ),
            )
        }
    }

    private val msgSendDouble0Handle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(ValueLayout.JAVA_DOUBLE, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    private val allocateClassPairHandle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_allocateClassPair",
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG),
            )
        }
    }

    private val addMethodHandle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "class_addMethod",
                FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    private val registerClassPairHandle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_registerClassPair",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS),
            )
        }
    }

    private val msgSendFloat0Handle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(ValueLayout.JAVA_FLOAT, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    private val msgSendLong0Handle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    private val msgSendBool0Handle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    private val msgSendBool1Handle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(
                    ValueLayout.JAVA_BYTE,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                ),
            )
        }
    }

    private val msgSendVoidPtrPtrBoolHandle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_BYTE,
                ),
            )
        }
    }

    private val msgSendCmTime0Handle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.of(cmTimeLayout, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    private val msgSendVoidCmTimeHandle: MethodHandle? by lazy {
        objcLookup?.let {
            PanamaNative.downcall(
                it,
                "objc_msgSend",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, cmTimeLayout),
            )
        }
    }

    private val cmTimeMakeWithSecondsHandle: MethodHandle? by lazy {
        coreMediaLookup?.let {
            PanamaNative.downcall(
                it,
                "CMTimeMakeWithSeconds",
                FunctionDescriptor.of(cmTimeLayout, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_INT),
            )
        }
    }

    private val cmTimeGetSecondsHandle: MethodHandle? by lazy {
        coreMediaLookup?.let {
            PanamaNative.downcall(
                it,
                "CMTimeGetSeconds",
                FunctionDescriptor.of(ValueLayout.JAVA_DOUBLE, cmTimeLayout),
            )
        }
    }

    val isAvailable: Boolean
        get() = DesktopOs.current == DesktopOs.Mac && objcGetClassHandle != null && selRegisterNameHandle != null

    fun loadFramework(frameworkPath: String): Boolean {
        val handle = dlopenHandle ?: return false
        return runCatching {
            Arena.ofConfined().use { local ->
                val pathSeg = local.allocateFrom(frameworkPath)
                val ptr = handle.invoke(pathSeg, 0x2) as MemorySegment // RTLD_NOW
                ptr != MemorySegment.NULL
            }
        }.getOrDefault(false)
    }

    fun getClass(name: String): MemorySegment {
        val handle = objcGetClassHandle ?: return MemorySegment.NULL
        return runCatching {
            Arena.ofConfined().use { local ->
                handle.invoke(local.allocateFrom(name)) as MemorySegment
            }
        }.getOrDefault(MemorySegment.NULL)
    }

    fun sel(name: String): MemorySegment {
        val handle = selRegisterNameHandle ?: return MemorySegment.NULL
        return runCatching {
            Arena.ofConfined().use { local ->
                handle.invoke(local.allocateFrom(name)) as MemorySegment
            }
        }.getOrDefault(MemorySegment.NULL)
    }

    fun sendPtr(target: MemorySegment, selector: String): MemorySegment {
        if (target == MemorySegment.NULL) return MemorySegment.NULL
        val handle = msgSendPtr0Handle ?: return MemorySegment.NULL
        return handle.invoke(target, sel(selector)) as MemorySegment
    }

    fun sendPtr(target: MemorySegment, selector: String, arg1: MemorySegment): MemorySegment {
        if (target == MemorySegment.NULL) return MemorySegment.NULL
        val handle = msgSendPtr1Handle ?: return MemorySegment.NULL
        return handle.invoke(target, sel(selector), arg1) as MemorySegment
    }

    fun sendPtr(target: MemorySegment, selector: String, arg1: MemorySegment, arg2: MemorySegment): MemorySegment {
        if (target == MemorySegment.NULL) return MemorySegment.NULL
        val handle = msgSendPtr2Handle ?: return MemorySegment.NULL
        return handle.invoke(target, sel(selector), arg1, arg2) as MemorySegment
    }

    fun sendPtrLong(target: MemorySegment, selector: String, arg1: Long): MemorySegment {
        if (target == MemorySegment.NULL) return MemorySegment.NULL
        val handle = msgSendPtrLongHandle ?: return MemorySegment.NULL
        return handle.invoke(target, sel(selector), arg1) as MemorySegment
    }

    fun sendPtrDouble(target: MemorySegment, selector: String, arg1: Double): MemorySegment {
        if (target == MemorySegment.NULL) return MemorySegment.NULL
        val handle = msgSendPtrDoubleHandle ?: return MemorySegment.NULL
        return handle.invoke(target, sel(selector), arg1) as MemorySegment
    }

    fun sendVoid(target: MemorySegment, selector: String) {
        if (target == MemorySegment.NULL) return
        msgSendVoid0Handle?.invoke(target, sel(selector))
    }

    fun sendVoid(target: MemorySegment, selector: String, arg1: MemorySegment) {
        if (target == MemorySegment.NULL) return
        msgSendVoid1Handle?.invoke(target, sel(selector), arg1)
    }

    fun sendVoid(target: MemorySegment, selector: String, arg1: MemorySegment, arg2: MemorySegment) {
        if (target == MemorySegment.NULL) return
        msgSendVoid2Handle?.invoke(target, sel(selector), arg1, arg2)
    }

    fun sendVoidFloat(target: MemorySegment, selector: String, value: Float) {
        if (target == MemorySegment.NULL) return
        msgSendVoidFloatHandle?.invoke(target, sel(selector), value)
    }

    fun sendVoidBool(target: MemorySegment, selector: String, value: Boolean) {
        if (target == MemorySegment.NULL) return
        val flag: Byte = if (value) 1 else 0
        msgSendVoidBoolHandle?.invoke(target, sel(selector), flag)
    }

    fun sendVoidLong(target: MemorySegment, selector: String, value: Long) {
        if (target == MemorySegment.NULL) return
        msgSendVoidLongHandle?.invoke(target, sel(selector), value)
    }

    fun sendDouble(target: MemorySegment, selector: String): Double {
        if (target == MemorySegment.NULL) return 0.0
        val handle = msgSendDouble0Handle ?: return 0.0
        return handle.invoke(target, sel(selector)) as Double
    }

    fun allocateClassPair(superCls: MemorySegment, name: String): MemorySegment {
        val handle = allocateClassPairHandle ?: return MemorySegment.NULL
        if (superCls == MemorySegment.NULL) return MemorySegment.NULL
        return runCatching {
            Arena.ofConfined().use { local ->
                handle.invoke(superCls, local.allocateFrom(name), 0L) as MemorySegment
            }
        }.getOrDefault(MemorySegment.NULL)
    }

    fun addMethod(cls: MemorySegment, selector: MemorySegment, imp: MemorySegment, types: String): Boolean {
        val handle = addMethodHandle ?: return false
        if (cls == MemorySegment.NULL || selector == MemorySegment.NULL || imp == MemorySegment.NULL) return false
        return runCatching {
            Arena.ofConfined().use { local ->
                (handle.invoke(cls, selector, imp, local.allocateFrom(types)) as Byte).toInt() != 0
            }
        }.getOrDefault(false)
    }

    fun registerClassPair(cls: MemorySegment) {
        if (cls == MemorySegment.NULL) return
        runCatching { registerClassPairHandle?.invoke(cls) }
    }

    fun sendFloat(target: MemorySegment, selector: String): Float {
        if (target == MemorySegment.NULL) return 0f
        val handle = msgSendFloat0Handle ?: return 0f
        return handle.invoke(target, sel(selector)) as Float
    }

    fun sendLong(target: MemorySegment, selector: String): Long {
        if (target == MemorySegment.NULL) return 0L
        val handle = msgSendLong0Handle ?: return 0L
        return handle.invoke(target, sel(selector)) as Long
    }

    fun sendBool(target: MemorySegment, selector: String): Boolean {
        if (target == MemorySegment.NULL) return false
        val handle = msgSendBool0Handle ?: return false
        return (handle.invoke(target, sel(selector)) as Byte).toInt() != 0
    }

    fun sendBool(target: MemorySegment, selector: String, arg1: MemorySegment): Boolean {
        if (target == MemorySegment.NULL) return false
        val handle = msgSendBool1Handle ?: return false
        return (handle.invoke(target, sel(selector), arg1) as Byte).toInt() != 0
    }

    fun performOnMainThread(
        target: MemorySegment,
        selector: String,
        arg: MemorySegment = MemorySegment.NULL,
        waitUntilDone: Boolean = false,
    ): Boolean {
        if (target == MemorySegment.NULL) return false
        val handle = msgSendVoidPtrPtrBoolHandle ?: return false
        val actionSel = sel(selector)
        if (actionSel == MemorySegment.NULL) return false
        val performSel = sel("performSelectorOnMainThread:withObject:waitUntilDone:")
        if (performSel == MemorySegment.NULL) return false
        val waitByte: Byte = if (waitUntilDone) 1 else 0
        handle.invoke(target, performSel, actionSel, arg, waitByte)
        return true
    }

    fun sendCmTimeSeconds(target: MemorySegment, selector: String): Double? {
        if (target == MemorySegment.NULL) return null
        val getTime = msgSendCmTime0Handle ?: return null
        val toSec = cmTimeGetSecondsHandle ?: return null
        return Arena.ofConfined().use { local ->
            val cmTime = getTime.invoke(local as SegmentAllocator, target, sel(selector)) as MemorySegment
            toSec.invoke(cmTime) as Double
        }
    }

    fun seekCmTimeSeconds(target: MemorySegment, selector: String, seconds: Double) {
        if (target == MemorySegment.NULL) return
        val makeTime = cmTimeMakeWithSecondsHandle ?: return
        val seekHandle = msgSendVoidCmTimeHandle ?: return
        Arena.ofConfined().use { local ->
            val cmTime = makeTime.invoke(local as SegmentAllocator, seconds, 1000) as MemorySegment
            seekHandle.invoke(target, sel(selector), cmTime)
        }
    }

    fun nsString(value: String): MemorySegment {
        val nsStringCls = getClass("NSString")
        val handle = msgSendPtr1Handle ?: return MemorySegment.NULL
        if (nsStringCls == MemorySegment.NULL) return MemorySegment.NULL
        return Arena.ofConfined().use { local ->
            handle.invoke(nsStringCls, sel("stringWithUTF8String:"), local.allocateFrom(value)) as MemorySegment
        }
    }

    fun nsStringToKotlin(nsString: MemorySegment): String? {
        if (nsString == MemorySegment.NULL) return null
        return runCatching {
            val cstr = sendPtr(nsString, "UTF8String")
            if (cstr == MemorySegment.NULL) null else cstr.reinterpret(4096L).getString(0L)
        }.getOrNull()
    }

    fun nsUrl(uri: String, isLocalFile: Boolean): MemorySegment {
        val nsUrlCls = getClass("NSURL")
        if (nsUrlCls == MemorySegment.NULL) return MemorySegment.NULL
        if (isLocalFile) {
            return sendPtr(nsUrlCls, "fileURLWithPath:", nsString(uri))
        }
        val direct = sendPtr(nsUrlCls, "URLWithString:", nsString(uri))
        if (direct != MemorySegment.NULL) return direct
        val ascii = runCatching { URI(uri).toASCIIString() }.getOrNull()
            ?: uri.replace(" ", "%20")
        return sendPtr(nsUrlCls, "URLWithString:", nsString(ascii))
    }

    fun nsNumber(value: Double): MemorySegment {
        val cls = getClass("NSNumber")
        if (cls == MemorySegment.NULL) return MemorySegment.NULL
        return sendPtrDouble(cls, "numberWithDouble:", value)
    }

    fun retain(obj: MemorySegment) {
        if (obj == MemorySegment.NULL) return
        runCatching { sendPtr(obj, "retain") }
    }

    fun release(obj: MemorySegment) {
        if (obj == MemorySegment.NULL) return
        runCatching { sendVoid(obj, "release") }
    }
}
