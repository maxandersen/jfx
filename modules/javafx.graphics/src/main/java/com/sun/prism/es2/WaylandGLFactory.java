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

package com.sun.prism.es2;

import java.util.HashMap;

/**
 * Render into Prism's framebuffer objects. Glass owns the Wayland surfaces
 * and presents the resulting pixels through the existing GTK upload path.
 */
final class WaylandGLFactory extends LinuxGLFactory {
    private static native long nInitialize();
    private static native boolean nMakeCurrent(long info);
    private static native long nGetNativeHandle(long info);
    private static native void nDispose(long info);

    @Override
    boolean initialize(Class psClass, GLPixelFormat.Attributes attrs) {
        nativeCtxInfo = nInitialize();
        gl2 = true;
        return nativeCtxInfo != 0;
    }

    @Override
    boolean requiresUpload() {
        return true;
    }

    @Override
    GLContext createGLContext(long info) {
        return new GLContext() {
            {
                nativeCtxInfo = info;
            }

            @Override
            long getNativeHandle() {
                return nGetNativeHandle(nativeCtxInfo);
            }

            @Override
            void makeCurrent(GLDrawable drawable) {
                if (!nMakeCurrent(nativeCtxInfo)) {
                    throw new IllegalStateException("Cannot make the Wayland EGL context current");
                }
            }
        };
    }

    @Override
    GLContext createGLContext(GLDrawable drawable, GLPixelFormat format,
            GLContext shareCtx, boolean vSyncRequest) {
        // A single adapter and a single offscreen context on the render thread.
        return shareCtx;
    }

    @Override
    GLPixelFormat createGLPixelFormat(long screen, GLPixelFormat.Attributes attrs) {
        return new GLPixelFormat(screen, attrs);
    }

    @Override
    GLDrawable createDummyGLDrawable(GLPixelFormat format) {
        return new GLDrawable(0, format) {
            @Override
            boolean swapBuffers(GLContext context) {
                throw new UnsupportedOperationException("No EGL window surface");
            }

            @Override
            public void dispose() {
            }
        };
    }

    @Override
    GLDrawable createGLDrawable(long window, GLPixelFormat format) {
        throw new UnsupportedOperationException("Only offscreen EGL rendering is supported");
    }

    @Override
    int getAdapterOrdinal(long screen) {
        return 0;
    }

    @Override
    int getAdapterCount() {
        return 1;
    }

    @Override
    void updateDeviceDetails(HashMap details) {
        // GTK opens its own Wayland display.
    }

    @Override
    void dispose() {
        if (nativeCtxInfo != 0) {
            nDispose(nativeCtxInfo);
            nativeCtxInfo = 0;
        }
    }
}
