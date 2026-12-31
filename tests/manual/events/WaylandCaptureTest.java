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

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.robot.Robot;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

/**
 * Run on a single Wayland output at scale 1, then scale 2, using GTK and
 * software Prism. Select that output if the ScreenCast portal prompts.
 * The green square is centered at (100, 100). A capture accidentally
 * scaled twice samples the blue square instead.
 */
public class WaylandCaptureTest extends Application {
    private static boolean passed;

    @Override
    public void start(Stage stage) {
        Rectangle green = new Rectangle(80, 80, 40, 40);
        green.setFill(Color.LIME);
        Rectangle blue = new Rectangle(180, 180, 60, 60);
        blue.setFill(Color.BLUE);
        stage.initStyle(StageStyle.UNDECORATED);
        stage.setScene(new Scene(new Pane(green, blue), 640, 480, Color.RED));
        stage.setFullScreenExitHint("");
        stage.setFullScreen(true);
        stage.show();

        PauseTransition delay = new PauseTransition(Duration.seconds(1));
        delay.setOnFinished(event -> {
            try {
                checkCapture(stage);
                passed = true;
            } finally {
                Platform.exit();
            }
        });
        delay.play();
    }

    private void checkCapture(Stage stage) {
        if (!stage.isFullScreen()) {
            throw new AssertionError("The test requires a full-screen window");
        }
        Robot robot = new Robot();
        checkColor(robot.getPixelColor(100, 100), Color.LIME);
        checkColor(robot.getPixelColor(200, 200), Color.BLUE);
        for (boolean fit : new boolean[] { true, false }) {
            WritableImage image = robot.getScreenCapture(null, 95, 95, 10, 10, fit);
            double size = fit ? 10 : 10 * stage.getOutputScaleX();
            if (image.getWidth() != size || image.getHeight() != size) {
                throw new AssertionError("Expected " + size + "x" + size
                        + ", got " + image.getWidth() + "x" + image.getHeight());
            }
            checkColor(image.getPixelReader().getColor(0, 0), Color.LIME);
            checkColor(image.getPixelReader().getColor((int) size - 1, (int) size - 1), Color.LIME);
        }
    }

    private void checkColor(Color actual, Color expected) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    public static void main(String[] args) {
        launch(args);
        if (!passed) {
            throw new AssertionError("Capture test did not complete");
        }
        System.out.println("PASS");
    }
}
