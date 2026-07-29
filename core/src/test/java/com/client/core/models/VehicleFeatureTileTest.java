/*
 *  Copyright 2026 Adobe Systems Incorporated
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package com.client.core.models;

import com.client.core.testcontext.AppAemContext;
import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(AemContextExtension.class)
class VehicleFeatureTileTest {

    private final AemContext context = AppAemContext.newAemContext();

    @BeforeEach
    void setUp() {
        context.addModelsForClasses(VehicleFeatureTile.class);
        context.load().json("/com/client/core/models/VehicleFeatureTileTest.json", "/content");
    }

    @Test
    void testFullyPopulatedTile() {
        context.currentResource("/content/full-tile");
        VehicleFeatureTile model = context.request().adaptTo(VehicleFeatureTile.class);

        assertNotNull(model);
        assertEquals("All-Wheel Drive", model.getTitle());
        assertEquals("Dynamic torque control across all four wheels.", model.getDescription());
        assertEquals("/content/dam/brand-a/icons/awd.svg", model.getIconPath());
        assertEquals("Learn More", model.getCtaLabel());
        assertEquals("/content/brand-a/en/technology/awd.html", model.getCtaUrl());
        assertFalse(model.isCtaNewWindow());
        assertTrue(model.isCTAValid());
        assertEquals("", model.getIconAltOverride());
    }

    @Test
    void testEmptyCtaProducesInvalidCta() {
        context.currentResource("/content/no-cta-tile");
        VehicleFeatureTile model = context.request().adaptTo(VehicleFeatureTile.class);

        assertNotNull(model);
        assertFalse(model.isCTAValid());
    }

    @Test
    void testCtaNewWindowFlag() {
        context.currentResource("/content/new-window-tile");
        VehicleFeatureTile model = context.request().adaptTo(VehicleFeatureTile.class);

        assertNotNull(model);
        assertTrue(model.isCtaNewWindow());
        assertTrue(model.isCTAValid());
    }

    @Test
    void testInformationalIconAlt() {
        context.currentResource("/content/informational-icon-tile");
        VehicleFeatureTile model = context.request().adaptTo(VehicleFeatureTile.class);

        assertNotNull(model);
        assertEquals("AWD icon indicating all-wheel drive capability", model.getIconAltOverride());
    }

    @Test
    void testThemeClassFallbackValue() {
        context.currentResource("/content/full-tile");
        VehicleFeatureTile model = context.request().adaptTo(VehicleFeatureTile.class);

        assertNotNull(model);
        assertEquals("feature-tile--brand-a", model.getThemeClass());
    }

    @Test
    void testBrandClientlibCategoryMapping() {
        assertEquals("brand-a", VehicleFeatureTile.resolveBrandFromTemplatePath("/conf/drivable/settings/wcm/templates/brand-a-feature-page"));
        assertEquals("brand-b", VehicleFeatureTile.resolveBrandFromTemplatePath("/conf/drivable/settings/wcm/templates/brand-b-feature-page"));
        assertEquals("brand-c", VehicleFeatureTile.resolveBrandFromTemplatePath("/conf/drivable/settings/wcm/templates/brand-c-feature-page"));
        assertEquals("brand-d", VehicleFeatureTile.resolveBrandFromTemplatePath("/conf/drivable/settings/wcm/templates/brand-d-feature-page"));
        assertEquals("brand-a", VehicleFeatureTile.resolveBrandFromTemplatePath("/conf/drivable/settings/wcm/templates/unknown-feature-page"));
        assertEquals("drivable.brand-a.components", VehicleFeatureTile.resolveClientlibCategoryFromTemplatePath("/conf/drivable/settings/wcm/templates/brand-a-feature-page"));
        assertEquals("drivable.brand-d.components", VehicleFeatureTile.resolveClientlibCategoryFromTemplatePath("/conf/drivable/settings/wcm/templates/brand-d-feature-page"));
    }

    @Test
    void testNullIconPathIsNull() {
        context.currentResource("/content/no-icon-tile");
        VehicleFeatureTile model = context.request().adaptTo(VehicleFeatureTile.class);

        assertNotNull(model);
        assertNull(model.getIconPath());
    }
}
