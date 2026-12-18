package com.aiplatform.middleware.domain.tool;

import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

public final class Tool {

    private static final int MAX_LENGTH = 255;
    private static final Pattern TECHNICAL_NAME_PATTERN =
        Pattern.compile("^[a-z0-9_]+$");

    private final ToolId id;
    private final String code;
    private String name;
    private String description;
    private ToolCategory category;
    private ToolAccessMode accessMode;
    private ToolStatus status;
    private ToolConfiguration toolConfiguration;
    private final Instant createdAt;
    private Instant updatedAt;

    private Tool(
        ToolId id,
        String code,
        String name,
        String description,
        ToolCategory category,
        ToolAccessMode accessMode,
        ToolConfiguration toolConfiguration,
        ToolStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.code = validateCode(code);
        this.name = validateName(name);
        this.description = validateDescription(description);
        this.category = validateCategory(category);
        this.accessMode = validateAccessMode(accessMode);
        this.toolConfiguration = validateToolConfiguration(toolConfiguration);
        this.status = Objects.requireNonNull(status);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static Tool create(
        String code,
        String name,
        String description,
        ToolCategory category,
        ToolAccessMode accessMode,
        ToolConfiguration toolConfiguration,
        Instant now
    ) {
        return new Tool(
            ToolId.generate(),
            code,
            name,
            description,
            category,
            accessMode,
            toolConfiguration,
            ToolStatus.ACTIVE,
            now,
            now
        );
    }

    public void rename(String newName, Instant now) {
        Objects.requireNonNull(now);

        String validatedName = validateName(newName);

        if (this.name.equals(validatedName)) {
            return;
        }

        this.name = validatedName;
        this.updatedAt = now;
    }

    public void changeDescription(String newDescription, Instant now) {
        Objects.requireNonNull(now);

        String validatedDescription = validateDescription(newDescription);

        if (this.description.equals(validatedDescription)) {
            return;
        }

        this.description = validatedDescription;
        this.updatedAt = now;
    }

    public void changeCategory(ToolCategory newCategory, Instant now) {
        Objects.requireNonNull(now);

        ToolCategory validatedCategory = validateCategory(newCategory);

        if (this.category == validatedCategory) {
            return;
        }

        this.category = validatedCategory;
        this.updatedAt = now;
    }

    public void changeAccessMode(ToolAccessMode newAccessMode, Instant now) {
        Objects.requireNonNull(now);

        ToolAccessMode validatedAccessMode = validateAccessMode(newAccessMode);

        if (this.accessMode == validatedAccessMode) {
            return;
        }

        this.accessMode = validatedAccessMode;
        this.updatedAt = now;
    }

    public void changeToolConfiguration(
        ToolConfiguration newToolConfiguration,
        Instant now
    ) {
        Objects.requireNonNull(now);

        ToolConfiguration validatedToolConfiguration =
            validateToolConfiguration(newToolConfiguration);

        if (this.toolConfiguration.getJson()
                .equals(validatedToolConfiguration.getJson())) {
            return;
        }

        this.toolConfiguration = validatedToolConfiguration;
        this.updatedAt = now;
    }

    public void activate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == ToolStatus.ACTIVE) {
            return;
        }

        this.status = ToolStatus.ACTIVE;
        this.updatedAt = now;
    }

    public void deactivate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == ToolStatus.INACTIVE) {
            return;
        }

        this.status = ToolStatus.INACTIVE;
        this.updatedAt = now;
    }

    public ToolId getId() {
        return this.id;
    }

    public String getCode() {
        return this.code;
    }

    public String getName() {
        return this.name;
    }

    public String getDescription() {
        return this.description;
    }

    public ToolCategory getCategory() {
        return this.category;
    }

    public ToolAccessMode getAccessMode() {
        return this.accessMode;
    }

    public ToolConfiguration getToolConfiguration() {
        return this.toolConfiguration;
    }

    public ToolStatus getStatus() {
        return this.status;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Instant getUpdatedAt() {
        return this.updatedAt;
    }

    public boolean isActive() {
        return this.status == ToolStatus.ACTIVE;
    }

    private static ToolCategory validateCategory(ToolCategory category) {
        return Objects.requireNonNull(
            category,
            "Tool category is required"
        );
    }

    private static ToolAccessMode validateAccessMode(
        ToolAccessMode accessMode
    ) {
        return Objects.requireNonNull(
            accessMode,
            "Tool access mode is required"
        );
    }

    private static ToolConfiguration validateToolConfiguration(
        ToolConfiguration toolConfiguration
    ) {
        return Objects.requireNonNull(
            toolConfiguration,
            "Tool configuration is required"
        );
    }

    private static String validateCode(String code) {
        return validateTechnicalName(code, "Tool code");
    }

    private static String validateName(String name) {
        return validateText(name, "Tool name");
    }

    private static String validateDescription(String description) {
        Objects.requireNonNull(
            description,
            "Tool description is required"
        );

        String normalizedDescription = description.trim();

        if (normalizedDescription.isEmpty()) {
            throw new IllegalArgumentException(
                "Tool description cannot be blank"
            );
        }

        return normalizedDescription;
    }

    private static String validateTechnicalName(String value, String label) {
        String normalizedValue = validateText(value, label);

        if (!TECHNICAL_NAME_PATTERN.matcher(normalizedValue).matches()) {
            throw new IllegalArgumentException(
                label + " can only contain lowercase letters,"
                    + " digits and underscores"
            );
        }

        return normalizedValue;
    }

    private static String validateText(String value, String label) {
        Objects.requireNonNull(value, label + " is required");

        String normalizedValue = value.trim();

        if (normalizedValue.isEmpty()) {
            throw new IllegalArgumentException(
                label + " cannot be blank"
            );
        }

        if (normalizedValue.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                label + " cannot exceed " + MAX_LENGTH + " characters"
            );
        }

        return normalizedValue;
    }
}
