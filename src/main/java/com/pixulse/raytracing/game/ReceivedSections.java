// SPDX-License-Identifier: GPL-3.0-only
package com.pixulse.raytracing.game;

/** Distinguishes a newly allocated client chunk from an explicitly empty section. */
public interface ReceivedSections {
    boolean fish$received(int section);
}
