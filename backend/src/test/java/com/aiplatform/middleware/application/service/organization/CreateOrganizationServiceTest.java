package com.aiplatform.middleware.application.service.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.in.user.EmailNotVerifiedException;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
public class CreateOrganizationServiceTest {

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private OrganizationMembershipRepository organizationMembershipRepository;

    @Mock
    private EmailVerificationPolicy emailVerificationPolicy;

    private CreateOrganizationCommand command;
    private UserId creatorId;
    private Instant instant;
    private Clock fixed;

    @BeforeEach 
    void setup() {
        this.creatorId = UserId.generate();
        this.command = new CreateOrganizationCommand("Acme", creatorId);
        this.instant = Instant.parse("2026-01-01T10:00:00Z");
        ZoneId zoneId = ZoneId.of("Europe/Paris");
        this.fixed = Clock.fixed(instant, zoneId);
    }

    @Test 
    void shouldSaveOrganizationInRepository() {
        CreateOrganizationService service = new CreateOrganizationService(
            this.organizationRepository,
            this.organizationMembershipRepository,
            this.emailVerificationPolicy,
            fixed
        );

        ArgumentCaptor<Organization> captor =
            ArgumentCaptor.forClass(Organization.class);

        OrganizationView result = service.execute(command);
        

        verify(organizationRepository).save(captor.capture());

        Organization savedOrganization = captor.getValue();

        assertThat(savedOrganization.getId()).isNotNull();
        assertThat(savedOrganization.getName()).isEqualTo("Acme");
        assertThat(savedOrganization.getStatus()).isEqualTo(OrganizationStatus.INACTIVE);
        assertThat(savedOrganization.getCreatedAt()).isEqualTo(fixed.instant());
        assertThat(savedOrganization.getUpdatedAt()).isEqualTo(fixed.instant());

        assertThat(result.name()).isEqualTo("Acme");
        assertThat(result.status()).isEqualTo((OrganizationStatus.INACTIVE));
        assertThat(result.createdAt()).isEqualTo(fixed.instant());
        assertThat(result.id()).isEqualTo(savedOrganization.getId().value());
    }

    @Test
    void shouldPropagateExceptionWhenSaveFails() {
        CreateOrganizationService service = new CreateOrganizationService(
            this.organizationRepository,
            this.organizationMembershipRepository,
            this.emailVerificationPolicy,
            fixed
        );

        doThrow(new RuntimeException("Database error"))
            .when(organizationRepository)
            .save(any(Organization.class));
        
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("error");
    }

    @Test
    void shouldAddCreatorAsActiveAdministrator() {
        CreateOrganizationService service = new CreateOrganizationService(
            this.organizationRepository,
            this.organizationMembershipRepository,
            this.emailVerificationPolicy,
            fixed
        );

        ArgumentCaptor<OrganizationMembership> captor =
            ArgumentCaptor.forClass(OrganizationMembership.class);

        OrganizationView result = service.execute(command);

        verify(organizationMembershipRepository).save(captor.capture());

        OrganizationMembership membership = captor.getValue();

        assertThat(membership.getOrganizationId().value()).isEqualTo(result.id());
        assertThat(membership.getUserId()).isEqualTo(creatorId);
        assertThat(membership.getRole()).isEqualTo(OrganizationRole.ADMIN);
        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
        assertThat(membership.getCreatedAt()).isEqualTo(fixed.instant());
    }

    @Test
    void shouldNotCreateMembershipWhenOrganizationSaveFails() {
        CreateOrganizationService service = new CreateOrganizationService(
            this.organizationRepository,
            this.organizationMembershipRepository,
            this.emailVerificationPolicy,
            fixed
        );

        doThrow(new RuntimeException("Database error"))
            .when(organizationRepository)
            .save(any(Organization.class));

        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(RuntimeException.class);

        verify(organizationMembershipRepository, never()).save(any());
    }

    @Test
    void shouldRejectCreatorWithUnverifiedEmail() {
        CreateOrganizationService service = new CreateOrganizationService(
            this.organizationRepository,
            this.organizationMembershipRepository,
            this.emailVerificationPolicy,
            fixed
        );
        doThrow(new EmailNotVerifiedException(creatorId))
            .when(emailVerificationPolicy).requireVerified(creatorId);

        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(EmailNotVerifiedException.class);

        verify(organizationRepository, never()).save(any());
        verify(organizationMembershipRepository, never()).save(any());
    }

    @Test
    void shouldRejectMissingCreator() {
        CreateOrganizationService service = new CreateOrganizationService(
            this.organizationRepository,
            this.organizationMembershipRepository,
            this.emailVerificationPolicy,
            fixed
        );

        assertThatThrownBy(() -> service.execute(new CreateOrganizationCommand("Acme", null)))
            .isInstanceOf(NullPointerException.class);

        verify(organizationRepository, never()).save(any());
    }
}
