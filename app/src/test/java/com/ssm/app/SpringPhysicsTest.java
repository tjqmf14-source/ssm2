package com.ssm.app;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SpringPhysicsTest {
    @Test public void springConvergesConsistentlyAcross60HzAnd120Hz() {
        SpringPhysics.State hz60 = new SpringPhysics.State(320f, -1200f);
        SpringPhysics.State hz120 = new SpringPhysics.State(320f, -1200f);

        for (int i = 0; i < 15; i++) {
            SpringPhysics.step(hz60, 0f, SpringPhysics.PAGE_TRANSITION, 1f / 60f);
        }
        for (int i = 0; i < 30; i++) {
            SpringPhysics.step(hz120, 0f, SpringPhysics.PAGE_TRANSITION, 1f / 120f);
        }
        assertEquals(hz60.value, hz120.value, 1.5f);

        boolean settled = false;
        for (int i = 0; i < 180 && !settled; i++) {
            settled = SpringPhysics.step(hz120, 0f, SpringPhysics.PAGE_TRANSITION, 1f / 120f);
        }
        assertTrue(settled);
        assertEquals(0f, hz120.value, 0.001f);
        assertEquals(0f, hz120.velocity, 0.001f);
    }

    @Test public void snappySpringAvoidsExcessiveOvershoot() {
        SpringPhysics.State state = new SpringPhysics.State(400f, 0f);
        float minVal = 400f;
        for (int i = 0; i < 180; i++) {
            SpringPhysics.step(state, 0f, SpringPhysics.SNAPPY_SNAP, 1f / 120f);
            minVal = Math.min(minVal, state.value);
        }
        assertTrue("Overshoot must stay subtle (< 3% of initial displacement)", minVal > -12f);
        assertEquals(0f, state.value, 0.001f);
    }

    @Test public void scaleSpaceSpringMovesSmoothlyWithoutPrematureSnap() {
        SpringPhysics.State press = new SpringPhysics.State(0.95f, 0.4f);
        boolean settledAfterOneFrame = SpringPhysics.step(press, 1.0f, SpringPhysics.TACTILE_PRESS, 1f / 120f);
        assertFalse("Unit-space spring must animate smoothly rather than snapping in 1 frame", settledAfterOneFrame);
        assertTrue(press.value > 0.95f && press.value < 1.0f);

        boolean settled = false;
        for (int i = 0; i < 180 && !settled; i++) {
            settled = SpringPhysics.step(press, 1.0f, SpringPhysics.TACTILE_PRESS, 1f / 120f);
        }
        assertTrue(settled);
        assertEquals(1.0f, press.value, 0.0001f);
    }

    @Test public void rubberBandIsSymmetricMonotonicAndBounded() {
        float dim = 400f;
        float small = SpringPhysics.rubberBand(20f, dim);
        float medium = SpringPhysics.rubberBand(200f, dim);
        float huge = SpringPhysics.rubberBand(10_000f, dim);

        assertTrue(small > 0f && small < 20f);
        assertTrue(medium > small && medium < 200f);
        assertTrue(huge > medium && huge < dim);
        assertEquals(-medium, SpringPhysics.rubberBand(-200f, dim), 0.001f);
        assertEquals(0f, SpringPhysics.rubberBand(0f, dim), 0.001f);
    }

    @Test public void swipeResolutionRespectsVelocityProjectionDirectionReversalAndEdges() {
        float width = 1080f;
        // Fast short flick left commits to next page
        assertEquals(1, SpringPhysics.resolveSwipeDirection(-120f, -1800f, width, true, true));
        // Fast short flick right commits to previous page
        assertEquals(-1, SpringPhysics.resolveSwipeDirection(120f, 1800f, width, true, true));
        // Slow short drag snaps back
        assertEquals(0, SpringPhysics.resolveSwipeDirection(-180f, -120f, width, true, true));
        // Dragged past threshold then reversed quickly cancels commit
        assertEquals(0, SpringPhysics.resolveSwipeDirection(-420f, 950f, width, true, true));
        // Blocked outer edges never commit
        assertEquals(0, SpringPhysics.resolveSwipeDirection(500f, 2000f, width, false, true));
        assertEquals(0, SpringPhysics.resolveSwipeDirection(-500f, -2000f, width, true, false));
    }
}
