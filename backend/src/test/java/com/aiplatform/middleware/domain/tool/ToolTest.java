package com.aiplatform.middleware.domain.tool;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ToolTest {

    private ToolConfiguration toolConfiguration;
    private Instant now;
    private Instant later;

    @BeforeEach
    void setUp() {
        this.toolConfiguration =
            ToolConfiguration.fromJson("{\"limit\":10}");
        this.now = Instant.parse("2026-01-01T10:00:00Z");
        this.later = this.now.plusSeconds(60);
    }

    private Tool createTool() {
        return Tool.create(
            "search_products",
            "Recherche produits",
            "Recherche des produits dans le catalogue.",
            ToolCategory.CATALOG,
            ToolAccessMode.READ,
            this.toolConfiguration,
            this.now
        );
    }

    private Tool createToolWithCode(String code) {
        return Tool.create(
            code,
            "Recherche produits",
            "Recherche des produits dans le catalogue.",
            ToolCategory.CATALOG,
            ToolAccessMode.READ,
            this.toolConfiguration,
            this.now
        );
    }

    private Tool createToolWithName(String name) {
        return Tool.create(
            "search_products",
            name,
            "Recherche des produits dans le catalogue.",
            ToolCategory.CATALOG,
            ToolAccessMode.READ,
            this.toolConfiguration,
            this.now
        );
    }

    private Tool createToolWithDescription(String description) {
        return Tool.create(
            "search_products",
            "Recherche produits",
            description,
            ToolCategory.CATALOG,
            ToolAccessMode.READ,
            this.toolConfiguration,
            this.now
        );
    }

    @Test
    void shouldCreateActiveTool() {
        Tool tool = createTool();

        assertThat(tool.getId()).isNotNull();
        assertThat(tool.getCode()).isEqualTo("search_products");
        assertThat(tool.getName()).isEqualTo("Recherche produits");
        assertThat(tool.getDescription())
            .isEqualTo("Recherche des produits dans le catalogue.");
        assertThat(tool.getCategory()).isEqualTo(ToolCategory.CATALOG);
        assertThat(tool.getAccessMode()).isEqualTo(ToolAccessMode.READ);
        assertThat(tool.getToolConfiguration())
            .isSameAs(this.toolConfiguration);
        assertThat(tool.getStatus()).isEqualTo(ToolStatus.ACTIVE);
        assertThat(tool.isActive()).isTrue();
        assertThat(tool.getCreatedAt()).isEqualTo(this.now);
        assertThat(tool.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldTrimTextsWhenCreatingTool() {
        Tool tool = Tool.create(
            " search_products ",
            " Recherche produits ",
            " Recherche des produits. ",
            ToolCategory.CATALOG,
            ToolAccessMode.READ,
            this.toolConfiguration,
            this.now
        );

        assertThat(tool.getCode()).isEqualTo("search_products");
        assertThat(tool.getName()).isEqualTo("Recherche produits");
        assertThat(tool.getDescription()).isEqualTo("Recherche des produits.");
    }

    @Test
    void shouldRejectNullCode() {
        assertThatNullPointerException()
            .isThrownBy(() -> createToolWithCode(null))
            .withMessageContaining("code");
    }

    @Test
    void shouldRejectNullName() {
        assertThatNullPointerException()
            .isThrownBy(() -> createToolWithName(null))
            .withMessageContaining("name");
    }

    @Test
    void shouldRejectNullDescription() {
        assertThatNullPointerException()
            .isThrownBy(() -> createToolWithDescription(null))
            .withMessageContaining("description");
    }

    @Test
    void shouldRejectNullCategory() {
        assertThatNullPointerException()
            .isThrownBy(() -> Tool.create(
                "search_products",
                "Recherche produits",
                "Recherche des produits dans le catalogue.",
                null,
                ToolAccessMode.READ,
                this.toolConfiguration,
                this.now
            ))
            .withMessageContaining("category");
    }

    @Test
    void shouldRejectNullAccessMode() {
        assertThatNullPointerException()
            .isThrownBy(() -> Tool.create(
                "search_products",
                "Recherche produits",
                "Recherche des produits dans le catalogue.",
                ToolCategory.CATALOG,
                null,
                this.toolConfiguration,
                this.now
            ))
            .withMessageContaining("access mode");
    }

    @Test
    void shouldRejectNullToolConfiguration() {
        assertThatNullPointerException()
            .isThrownBy(() -> Tool.create(
                "search_products",
                "Recherche produits",
                "Recherche des produits dans le catalogue.",
                ToolCategory.CATALOG,
                ToolAccessMode.READ,
                null,
                this.now
            ))
            .withMessageContaining("configuration");
    }

    @Test
    void shouldAcceptEmptyToolConfiguration() {
        Tool tool = Tool.create(
            "search_products",
            "Recherche produits",
            "Recherche des produits dans le catalogue.",
            ToolCategory.CATALOG,
            ToolAccessMode.READ,
            ToolConfiguration.empty(),
            this.now
        );

        assertThat(tool.getToolConfiguration().isEmpty()).isTrue();
    }

    @Test
    void shouldRejectNullNowWhenCreatingTool() {
        assertThatNullPointerException()
            .isThrownBy(() -> Tool.create(
                "search_products",
                "Recherche produits",
                "Recherche des produits dans le catalogue.",
                ToolCategory.CATALOG,
                ToolAccessMode.READ,
                this.toolConfiguration,
                null
            ));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void shouldRejectBlankCode(String blankCode) {
        assertThatThrownBy(() -> createToolWithCode(blankCode))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("code");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void shouldRejectBlankName(String blankName) {
        assertThatThrownBy(() -> createToolWithName(blankName))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("name");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void shouldRejectBlankDescription(String blankDescription) {
        assertThatThrownBy(() -> createToolWithDescription(blankDescription))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("description");
    }

    @ParameterizedTest
    @ValueSource(strings = {"search", "search_products", "get_order_2", "_", "123"})
    void shouldAcceptValidTechnicalNames(String value) {
        Tool tool = Tool.create(
            value,
            "Recherche produits",
            "Recherche des produits dans le catalogue.",
            ToolCategory.CATALOG,
            ToolAccessMode.READ,
            this.toolConfiguration,
            this.now
        );

        assertThat(tool.getCode()).isEqualTo(value);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Search_products",
        "search-products",
        "search products",
        "search.products",
        "recherche_é"
    })
    void shouldRejectCodeWithInvalidFormat(String invalidCode) {
        assertThatThrownBy(() -> createToolWithCode(invalidCode))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("code")
            .hasMessageContaining("lowercase");
    }

    @Test
    void shouldAcceptTextsOf255Characters() {
        String technicalName = "a".repeat(255);
        String name = "A".repeat(255);

        Tool tool = Tool.create(
            technicalName,
            name,
            "Recherche des produits dans le catalogue.",
            ToolCategory.CATALOG,
            ToolAccessMode.READ,
            this.toolConfiguration,
            this.now
        );

        assertThat(tool.getCode()).hasSize(255);
        assertThat(tool.getName()).hasSize(255);
    }

    @Test
    void shouldRejectCodeLongerThan255Characters() {
        assertThatThrownBy(() -> createToolWithCode("a".repeat(256)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("code")
            .hasMessageContaining("255");
    }

    @Test
    void shouldRejectNameLongerThan255Characters() {
        assertThatThrownBy(() -> createToolWithName("a".repeat(256)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("name")
            .hasMessageContaining("255");
    }

    @Test
    void shouldAcceptLongDescription() {
        String description = "a".repeat(5000);

        Tool tool = createToolWithDescription(description);

        assertThat(tool.getDescription()).hasSize(5000);
    }

    @Test
    void shouldRenameTool() {
        Tool tool = createTool();

        tool.rename(" Recherche catalogue ", this.later);

        assertThat(tool.getName()).isEqualTo("Recherche catalogue");
        assertThat(tool.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenNewNameIsIdentical() {
        Tool tool = createTool();

        tool.rename("  Recherche produits  ", this.later);

        assertThat(tool.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectInvalidNameWhenRenaming() {
        Tool tool = createTool();

        assertThatThrownBy(() -> tool.rename("   ", this.later))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(tool.getName()).isEqualTo("Recherche produits");
    }

    @Test
    void shouldChangeDescription() {
        Tool tool = createTool();

        tool.changeDescription(" Nouvelle description. ", this.later);

        assertThat(tool.getDescription()).isEqualTo("Nouvelle description.");
        assertThat(tool.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenNewDescriptionIsIdentical() {
        Tool tool = createTool();

        tool.changeDescription(
            "  Recherche des produits dans le catalogue.  ",
            this.later
        );

        assertThat(tool.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectInvalidDescriptionWhenChangingDescription() {
        Tool tool = createTool();

        assertThatNullPointerException()
            .isThrownBy(() -> tool.changeDescription(null, this.later));
        assertThatThrownBy(() -> tool.changeDescription("   ", this.later))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(tool.getDescription())
            .isEqualTo("Recherche des produits dans le catalogue.");
    }

    @Test
    void shouldChangeCategory() {
        Tool tool = createTool();

        tool.changeCategory(ToolCategory.ECOMMERCE, this.later);

        assertThat(tool.getCategory()).isEqualTo(ToolCategory.ECOMMERCE);
        assertThat(tool.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenNewCategoryIsIdentical() {
        Tool tool = createTool();

        tool.changeCategory(ToolCategory.CATALOG, this.later);

        assertThat(tool.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullCategoryWhenChangingCategory() {
        Tool tool = createTool();

        assertThatNullPointerException()
            .isThrownBy(() -> tool.changeCategory(null, this.later))
            .withMessageContaining("category");
    }

    @Test
    void shouldChangeAccessMode() {
        Tool tool = createTool();

        tool.changeAccessMode(ToolAccessMode.WRITE, this.later);

        assertThat(tool.getAccessMode()).isEqualTo(ToolAccessMode.WRITE);
        assertThat(tool.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenNewAccessModeIsIdentical() {
        Tool tool = createTool();

        tool.changeAccessMode(ToolAccessMode.READ, this.later);

        assertThat(tool.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullAccessModeWhenChangingAccessMode() {
        Tool tool = createTool();

        assertThatNullPointerException()
            .isThrownBy(() -> tool.changeAccessMode(null, this.later))
            .withMessageContaining("access mode");
    }

    @Test
    void shouldChangeToolConfiguration() {
        Tool tool = createTool();
        ToolConfiguration newToolConfiguration =
            ToolConfiguration.fromJson("{\"limit\":20}");

        tool.changeToolConfiguration(newToolConfiguration, this.later);

        assertThat(tool.getToolConfiguration())
            .isSameAs(newToolConfiguration);
        assertThat(tool.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenNewToolConfigurationIsIdentical() {
        Tool tool = createTool();

        tool.changeToolConfiguration(
            ToolConfiguration.fromJson("{\"limit\":10}"),
            this.later
        );

        assertThat(tool.getToolConfiguration().getJson())
            .isEqualTo("{\"limit\":10}");
        assertThat(tool.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullToolConfigurationWhenChangingToolConfiguration() {
        Tool tool = createTool();

        assertThatNullPointerException()
            .isThrownBy(() -> tool.changeToolConfiguration(null, this.later))
            .withMessageContaining("configuration");
        assertThat(tool.getToolConfiguration())
            .isSameAs(this.toolConfiguration);
    }

    @Test
    void shouldDeactivateTool() {
        Tool tool = createTool();

        tool.deactivate(this.later);

        assertThat(tool.getStatus()).isEqualTo(ToolStatus.INACTIVE);
        assertThat(tool.isActive()).isFalse();
        assertThat(tool.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenDeactivatingInactiveTool() {
        Tool tool = createTool();
        tool.deactivate(this.later);

        tool.deactivate(this.later.plusSeconds(60));

        assertThat(tool.getStatus()).isEqualTo(ToolStatus.INACTIVE);
        assertThat(tool.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldActivateTool() {
        Tool tool = createTool();
        tool.deactivate(this.later);
        Instant activationDate = this.later.plusSeconds(60);

        tool.activate(activationDate);

        assertThat(tool.getStatus()).isEqualTo(ToolStatus.ACTIVE);
        assertThat(tool.isActive()).isTrue();
        assertThat(tool.getUpdatedAt()).isEqualTo(activationDate);
    }

    @Test
    void shouldNotUpdateWhenActivatingActiveTool() {
        Tool tool = createTool();

        tool.activate(this.later);

        assertThat(tool.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullNowWhenModifyingTool() {
        Tool tool = createTool();

        assertThatNullPointerException()
            .isThrownBy(() -> tool.rename("Recherche catalogue", null));
        assertThatNullPointerException()
            .isThrownBy(() -> tool.changeDescription("Nouvelle description.", null));
        assertThatNullPointerException()
            .isThrownBy(() -> tool.changeCategory(ToolCategory.ECOMMERCE, null));
        assertThatNullPointerException()
            .isThrownBy(() -> tool.changeAccessMode(ToolAccessMode.WRITE, null));
        assertThatNullPointerException()
            .isThrownBy(() -> tool.changeToolConfiguration(
                ToolConfiguration.empty(),
                null
            ));
        assertThatNullPointerException()
            .isThrownBy(() -> tool.activate(null));
        assertThatNullPointerException()
            .isThrownBy(() -> tool.deactivate(null));
    }
}
