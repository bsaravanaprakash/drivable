package com.client.core.models;

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.resource.ValueMap;
import java.util.Optional;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.models.annotations.Default;
import org.apache.sling.models.annotations.Model;
import org.apache.sling.models.annotations.injectorspecific.ScriptVariable;
import org.apache.sling.models.annotations.injectorspecific.ValueMapValue;

import static org.apache.sling.models.annotations.DefaultInjectionStrategy.OPTIONAL;

/**
 * Sling Model for the Vehicle Feature Tile component.
 *
 * Brand is derived from the current page's template path, which follows the
 * convention /conf/drivable/settings/wcm/templates/{brand}-*. This avoids
 * requiring a separate page property and keeps brand identity in the template.
 */
@Model(
    adaptables = SlingHttpServletRequest.class,
    adapters = VehicleFeatureTile.class,
    defaultInjectionStrategy = OPTIONAL,
    resourceType = VehicleFeatureTile.RESOURCE_TYPE
)
public class VehicleFeatureTile {

    static final String RESOURCE_TYPE = "drivable/components/content/vehicle-feature-tile";

    private static final String TEMPLATE_PATH_PREFIX = "/conf/drivable/settings/wcm/templates/";
    private static final String TEMPLATE_SUFFIX = "-feature-page";
    private static final String BRAND_THEME_PREFIX = "feature-tile--";
    private static final String DEFAULT_BRAND = "brand-a";
    private static final String CLIENTLIB_CATEGORY_PREFIX = "drivable.";
    private static final String CLIENTLIB_CATEGORY_SUFFIX = ".components";

    @ValueMapValue
    private String title;

    @ValueMapValue
    private String description;

    @ValueMapValue
    private String iconPath;

    @ValueMapValue
    private String ctaLabel;

    @ValueMapValue
    private String ctaUrl;

    @ValueMapValue
    @Default(booleanValues = false)
    private boolean ctaNewWindow;

    @ValueMapValue
    private String iconAltOverride;

    @ScriptVariable
    private ValueMap pageProperties;

    /**
     * Returns the CSS theme modifier class for the current brand.
     * Derived from the page template path, never from authored content,
     * so brand identity cannot be spoofed by an author.
     */
    public String getThemeClass() {
        String brand = resolveBrand();
        return BRAND_THEME_PREFIX + brand;
    }

    /**
     * Returns true only when both CTA fields (label and URL) are non-blank.
     * The HTL template gates the link element on this method so an empty
     * ctaLabel or ctaUrl produces no DOM anchor at all.
     */
    public boolean isCTAValid() {
        return StringUtils.isNotBlank(ctaLabel) && StringUtils.isNotBlank(ctaUrl);
    }

    public String getTitle() {
        return StringUtils.trimToEmpty(title);
    }

    public String getDescription() {
        return StringUtils.trimToEmpty(description);
    }

    public String getIconPath() {
        return StringUtils.trimToNull(iconPath);
    }

    public String getCtaLabel() {
        return StringUtils.trimToEmpty(ctaLabel);
    }

    public String getCtaUrl() {
        return StringUtils.trimToEmpty(ctaUrl);
    }

    public boolean isCtaNewWindow() {
        return ctaNewWindow;
    }

    /**
     * Returns the author-supplied alt text for the icon, or an empty string
     * if the field is blank. Empty string = decorative (aria-hidden on SVG).
     * Non-empty = informational; HTL renders an aria-label instead.
     */
    public String getIconAltOverride() {
        return StringUtils.trimToEmpty(iconAltOverride);
    }

    /**
     * Reads the template path from the current page's jcr:content and extracts
     * the brand segment. Template paths follow the convention:
     *   /conf/drivable/settings/wcm/templates/brand-a-feature-page
     * so the segment immediately after the templates/ prefix is the brand key.
     */
    private String resolveBrand() {
        return Optional.ofNullable(pageProperties)
                .map(props -> props.get("cq:template", String.class))
                .map(VehicleFeatureTile::resolveBrandFromTemplatePath)
                .orElse(DEFAULT_BRAND);
    }

    public static String resolveBrandFromTemplatePath(String templatePath) {
        return Optional.ofNullable(templatePath)
                .filter(StringUtils::isNotBlank)
                .filter(t -> t.startsWith(TEMPLATE_PATH_PREFIX))
                .map(t -> t.substring(TEMPLATE_PATH_PREFIX.length()))
                .filter(t -> t.endsWith(TEMPLATE_SUFFIX))
                .map(t -> t.substring(0, t.length() - TEMPLATE_SUFFIX.length()))
                .filter(t -> t.matches("brand-[a-z0-9]+"))
                .orElse(DEFAULT_BRAND);
    }

    public static String resolveClientlibCategoryFromTemplatePath(String templatePath) {
        String brand = resolveBrandFromTemplatePath(templatePath);
        return CLIENTLIB_CATEGORY_PREFIX + brand + CLIENTLIB_CATEGORY_SUFFIX;
    }
}
