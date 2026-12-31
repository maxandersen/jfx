/*
 * Copyright (c) 2026, Max Rydahl Andersen. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License version 2 only, as
 * published by the Free Software Foundation.  Oracle designates this
 * particular file as subject to the "Classpath" exception as provided
 * by Oracle in the LICENSE file that accompanied this code.
 *
 * This code is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License
 * version 2 for more details (a copy is included in the LICENSE file that
 * accompanied this code).
 *
 * You should have received a copy of the GNU General Public License version
 * 2 along with this work; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 *
 * Please contact Oracle, 500 Oracle Parkway, Redwood Shores, CA 94065 USA
 * or visit www.oracle.com if you need additional information or have any
 * questions.
 */

#include <jni.h>
#include "com_sun_prism_es2_WaylandGLFactory.h"

#ifdef PRISM_WAYLAND_EGL

#include <stdlib.h>
#include <stdio.h>
#include <string.h>
#include "../PrismES2Defs.h"
#include <EGL/egl.h>
#include <EGL/eglext.h>

typedef struct {
    // All common Prism entry points expect a ContextInfo at offset zero.
    ContextInfo prism;
    EGLDisplay display;
    EGLContext context;
} WaylandContext;

static void destroyContext(WaylandContext *ctx) {
    if (ctx->context != EGL_NO_CONTEXT) {
        if (eglGetCurrentContext() == ctx->context) {
            eglMakeCurrent(ctx->display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
        }
        eglDestroyContext(ctx->display, ctx->context);
    }
    if (ctx->display != EGL_NO_DISPLAY) {
        eglTerminate(ctx->display);
    }
    // Leave the GLX context field null: EGL owns the native handle above.
    deleteCtxInfo(&ctx->prism);
    free(ctx);
}

static int initGL(ContextInfo *info) {
    const char *version = (const char *)glGetString(GL_VERSION);
    const char *vendor = (const char *)glGetString(GL_VENDOR);
    const char *renderer = (const char *)glGetString(GL_RENDERER);
    const char *extensions = (const char *)glGetString(GL_EXTENSIONS);
    if (!version || !vendor || !renderer || !extensions ||
        sscanf(version, "%d.%d", &info->versionNumbers[0], &info->versionNumbers[1]) != 2 ||
        info->versionNumbers[0] < 2) {
        return 0;
    }

    info->versionStr = strdup(version);
    info->vendorStr = strdup(vendor);
    info->rendererStr = strdup(renderer);
    info->glExtensionStr = strdup(extensions);
    if (!info->versionStr || !info->vendorStr || !info->rendererStr || !info->glExtensionStr) {
        return 0;
    }

    info->gl2 = JNI_TRUE;
    loadLinuxGLFunctions(info);
    if (!info->glBindFramebuffer || !info->glCreateShader || !info->glCreateProgram) {
        return 0;
    }
    initState(info);
    return 1;
}

JNIEXPORT jboolean JNICALL Java_com_sun_prism_es2_WaylandGLFactory_nMakeCurrent
  (JNIEnv *env, jclass cls, jlong ptr) {
    WaylandContext *ctx = jlong_to_ptr(ptr);
    return eglBindAPI(EGL_OPENGL_API) &&
           eglMakeCurrent(ctx->display, EGL_NO_SURFACE, EGL_NO_SURFACE, ctx->context);
}

JNIEXPORT jlong JNICALL Java_com_sun_prism_es2_WaylandGLFactory_nGetNativeHandle
  (JNIEnv *env, jclass cls, jlong ptr) {
    WaylandContext *ctx = jlong_to_ptr(ptr);
    return ptr_to_jlong(ctx->context);
}

JNIEXPORT void JNICALL Java_com_sun_prism_es2_WaylandGLFactory_nDispose
  (JNIEnv *env, jclass cls, jlong ptr) {
    destroyContext(jlong_to_ptr(ptr));
}

#endif // PRISM_WAYLAND_EGL

JNIEXPORT jlong JNICALL Java_com_sun_prism_es2_WaylandGLFactory_nInitialize
  (JNIEnv *env, jclass cls) {
#ifdef PRISM_WAYLAND_EGL
    const EGLint attrs[] = {
        EGL_SURFACE_TYPE, EGL_WINDOW_BIT,
        EGL_RENDERABLE_TYPE, EGL_OPENGL_BIT,
        EGL_NONE
    };
    EGLConfig config;
    EGLint count;
    WaylandContext *ctx = calloc(1, sizeof(WaylandContext));
    if (!ctx) {
        return 0;
    }

    // Use EGL's own Wayland connection, not a Glass window handle or XID.
    ctx->display = eglGetPlatformDisplay(EGL_PLATFORM_WAYLAND_KHR, EGL_DEFAULT_DISPLAY, NULL);
    if (ctx->display == EGL_NO_DISPLAY || !eglInitialize(ctx->display, NULL, NULL) ||
        !eglBindAPI(EGL_OPENGL_API) ||
        !eglChooseConfig(ctx->display, attrs, &config, 1, &count) || count == 0) {
        destroyContext(ctx);
        return 0;
    }

    ctx->context = eglCreateContext(ctx->display, config, EGL_NO_CONTEXT, NULL);
    if (ctx->context == EGL_NO_CONTEXT ||
        !eglMakeCurrent(ctx->display, EGL_NO_SURFACE, EGL_NO_SURFACE, ctx->context) ||
        !initGL(&ctx->prism)) {
        destroyContext(ctx);
        return 0;
    }
    return ptr_to_jlong(ctx);
#else
    return 0;
#endif
}
