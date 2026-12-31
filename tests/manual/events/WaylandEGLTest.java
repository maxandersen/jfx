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

import javafx.animation.Animation;
import javafx.animation.RotateTransition;
import javafx.application.Application;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.transform.Rotate;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Build the Linux SDK with -PWAYLAND_EGL=true. Unset DISPLAY and run on
 * Wayland with GDK_BACKEND=wayland, -Dprism.waylandEGL=true and
 * -Dprism.order=es2. A green box should rotate on a dark background.
 * Resize the window and move it between outputs with different scales.
 * The box should stay centered and keep rotating.
 */
public class WaylandEGLTest extends Application {
    @Override
    public void start(Stage stage) {
        if (!Platform.isSupported(ConditionalFeature.SCENE3D)) {
            throw new AssertionError("Expected a 3D pipeline");
        }

        Box box = new Box(160, 160, 160);
        box.setMaterial(new PhongMaterial(Color.LIME));
        box.setRotationAxis(Rotate.Y_AXIS);
        Scene scene = new Scene(new Group(box, new AmbientLight(Color.WHITE)), 800, 600, true);
        scene.setFill(Color.rgb(16, 24, 32));
        scene.setCamera(new PerspectiveCamera(false));
        box.translateXProperty().bind(scene.widthProperty().divide(2));
        box.translateYProperty().bind(scene.heightProperty().divide(2));
        stage.setTitle("Wayland EGL");
        stage.setScene(scene);
        stage.show();

        RotateTransition rotation = new RotateTransition(Duration.seconds(4), box);
        rotation.setByAngle(360);
        rotation.setCycleCount(Animation.INDEFINITE);
        rotation.play();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
