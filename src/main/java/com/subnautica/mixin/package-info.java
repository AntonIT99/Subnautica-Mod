/**
 * Mixin classes, listed in {@code subnautica.mixins.json}.
 *
 * <p>
 * Every mixin that touches water, fog, the camera or the HUD must be checked against Sodium,
 * Iris and Distant Horizons before it is added: those mods replace large parts of the same
 * rendering paths. Prefer a NeoForge event or an existing API over a mixin wherever one exists.
 */
package com.subnautica.mixin;
